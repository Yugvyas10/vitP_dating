package com.example.vit_dating.data.realtime

import com.example.vit_dating.core.security.SafeLogger
import com.example.vit_dating.data.dto.MatchRowDto
import com.example.vit_dating.data.dto.MessageDto
import com.example.vit_dating.domain.model.AuthState
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

/**
 * Sanitized Realtime events driving matches inbox synchronization.
 * Message bodies/previews must never be logged.
 */
sealed interface MatchesRealtimeEvent {
    data object Connected : MatchesRealtimeEvent
    data class MatchChanged(val row: MatchRowDto) : MatchesRealtimeEvent
    data class MatchDeleted(val matchId: String) : MatchesRealtimeEvent
    data class MessageInserted(
        val matchId: String,
        val senderId: String,
        val preview: String,
        val createdAtIso: String
    ) : MatchesRealtimeEvent
    data class MessageReadUpdated(
        val matchId: String,
        val senderId: String,
        val readAtIso: String?
    ) : MatchesRealtimeEvent
}

/**
 * Coordinates a single authenticated Realtime subscription for matches & inbox unread counts:
 * - Prevents duplicate subscriptions for the same user
 * - Deduplicates repeated Realtime events
 * - Debounces burst refreshes so concurrent events coalesce into one loadMatches() call
 * - Removes unmatched rows immediately
 * - Updates previews and unread counts locally on incoming messages
 * - Triggers targeted single-match unread refresh on read-receipt updates
 * - Reconnects safely with bounded exponential backoff on transient failures
 * - Tears down subscriptions and clears matches on sign-out or account switching
 */
class MatchesRealtimeSessionManager(
    private val authState: StateFlow<AuthState>,
    private val scope: CoroutineScope,
    private val eventSource: (userId: String) -> Flow<MatchesRealtimeEvent>,
    private val onRefreshMatches: suspend () -> Unit,
    private val onMatchUnmatched: (matchId: String) -> Unit,
    private val onMatchPreviewUpdated: (
        matchId: String,
        preview: String,
        createdAtIso: String,
        incrementUnread: Boolean
    ) -> Unit,
    private val onRefreshUnreadForMatch: suspend (matchId: String) -> Unit,
    private val onClearMatches: () -> Unit,
    private val isMatchKnown: (matchId: String) -> Boolean,
    private val refreshDebounceMs: Long = DEFAULT_DEBOUNCE_MS,
    private val initialRetryBackoffMs: Long = DEFAULT_RETRY_BACKOFF_MS,
    private val maxRetryBackoffMs: Long = MAX_RETRY_BACKOFF_MS
) {
    private val lock = Any()
    private var authCollectorJob: Job? = null
    private var subscriptionJob: Job? = null
    private var refreshJob: Job? = null
    private var activeUserId: String? = null
    private var hasConnectedOnceForUser: Boolean = false
    private val recentEventKeys = ArrayDeque<String>(MAX_DEDUP_KEYS)
    private val recentEventKeySet = HashSet<String>(MAX_DEDUP_KEYS)

    fun start() {
        synchronized(lock) {
            if (authCollectorJob?.isActive == true) return
            authCollectorJob = scope.launch {
                authState.collect { state ->
                    val userId = (state as? AuthState.Authenticated)?.session?.userId
                    handleAuthUserChange(userId)
                }
            }
        }
    }

    fun stop() {
        val jobToCancel: Job?
        val subToCancel: Job?
        val refreshToCancel: Job?
        synchronized(lock) {
            jobToCancel = authCollectorJob
            subToCancel = subscriptionJob
            refreshToCancel = refreshJob
            authCollectorJob = null
            subscriptionJob = null
            refreshJob = null
            activeUserId = null
            hasConnectedOnceForUser = false
            clearDedupLocked()
        }
        refreshToCancel?.cancel()
        subToCancel?.cancel()
        jobToCancel?.cancel()
    }

    private fun handleAuthUserChange(newUserId: String?) {
        val shouldClear: Boolean
        val oldSub: Job?
        val oldRefresh: Job?
        val startForUser: String?

        synchronized(lock) {
            if (newUserId == null) {
                shouldClear = activeUserId != null
                oldSub = subscriptionJob
                oldRefresh = refreshJob
                subscriptionJob = null
                refreshJob = null
                activeUserId = null
                hasConnectedOnceForUser = false
                clearDedupLocked()
                startForUser = null
            } else if (newUserId == activeUserId && subscriptionJob?.isActive == true) {
                // Already subscribed for this exact authenticated user — never duplicate.
                shouldClear = false
                oldSub = null
                oldRefresh = null
                startForUser = null
            } else {
                shouldClear = activeUserId != null && activeUserId != newUserId
                oldSub = subscriptionJob
                oldRefresh = refreshJob
                activeUserId = newUserId
                hasConnectedOnceForUser = false
                clearDedupLocked()
                startForUser = newUserId
            }
        }

        oldRefresh?.cancel()
        oldSub?.cancel()
        if (shouldClear) {
            onClearMatches()
        }
        if (startForUser != null) {
            val newSub = scope.launch {
                runSubscriptionLoop(startForUser)
            }
            synchronized(lock) {
                if (activeUserId == startForUser) {
                    subscriptionJob = newSub
                } else {
                    newSub.cancel()
                }
            }
        }
    }

    private suspend fun runSubscriptionLoop(userId: String) {
        var backoffMs = initialRetryBackoffMs
        while (isStillActiveUser(userId)) {
            try {
                eventSource(userId).collect { event ->
                    if (!isStillActiveUser(userId)) return@collect
                    backoffMs = initialRetryBackoffMs
                    handleEvent(userId, event)
                }
                // Flow ended cleanly; only retry if still active.
                if (!isStillActiveUser(userId)) break
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                SafeLogger.w(TAG, "Matches realtime loop failed: ${error::class.simpleName}")
                if (!isStillActiveUser(userId)) break
            }
            if (isStillActiveUser(userId)) {
                delay(backoffMs)
                backoffMs = (backoffMs * 2L).coerceAtMost(maxRetryBackoffMs)
            }
        }
    }

    private suspend fun handleEvent(userId: String, event: MatchesRealtimeEvent) {
        when (event) {
            MatchesRealtimeEvent.Connected -> {
                val isReconnect = synchronized(lock) {
                    if (activeUserId != userId) return
                    val reconnect = hasConnectedOnceForUser
                    hasConnectedOnceForUser = true
                    reconnect
                }
                if (isReconnect) {
                    scheduleDebouncedRefresh(userId)
                }
            }
            is MatchesRealtimeEvent.MatchChanged -> {
                val row = event.row
                // Defense-in-depth participant check alongside server RLS.
                if (row.userAId != userId && row.userBId != userId) return
                val fingerprint = "match:${row.id}:${row.matchedAt}:${row.lastMessageAt.orEmpty()}:${row.unmatchedAt.orEmpty()}"
                if (!recordIfNew(fingerprint)) return

                if (row.unmatchedAt != null) {
                    onMatchUnmatched(row.id)
                } else if (!isMatchKnown(row.id)) {
                    scheduleDebouncedRefresh(userId)
                } else {
                    val preview = row.lastMessagePreview
                    val lastAt = row.lastMessageAt
                    if (preview != null && lastAt != null) {
                        onMatchPreviewUpdated(row.id, preview.take(120), lastAt, false)
                    } else {
                        scheduleDebouncedRefresh(userId)
                    }
                }
            }
            is MatchesRealtimeEvent.MatchDeleted -> {
                val fingerprint = "match_del:${event.matchId}"
                if (!recordIfNew(fingerprint)) return
                onMatchUnmatched(event.matchId)
            }
            is MatchesRealtimeEvent.MessageInserted -> {
                val fingerprint = "msg_in:${event.matchId}:${event.senderId}:${event.createdAtIso}"
                if (!recordIfNew(fingerprint)) return

                if (!isMatchKnown(event.matchId)) {
                    scheduleDebouncedRefresh(userId)
                } else {
                    onMatchPreviewUpdated(
                        event.matchId,
                        event.preview.trim().take(120),
                        event.createdAtIso,
                        event.senderId != userId
                    )
                }
            }
            is MatchesRealtimeEvent.MessageReadUpdated -> {
                if (event.readAtIso == null || event.senderId == userId) return
                val fingerprint = "msg_read:${event.matchId}:${event.senderId}:${event.readAtIso}"
                if (!recordIfNew(fingerprint)) return
                if (isMatchKnown(event.matchId)) {
                    onRefreshUnreadForMatch(event.matchId)
                }
            }
        }
    }

    private fun scheduleDebouncedRefresh(userId: String) {
        synchronized(lock) {
            if (activeUserId != userId) return
            refreshJob?.cancel()
            refreshJob = scope.launch {
                if (refreshDebounceMs > 0L) {
                    delay(refreshDebounceMs)
                }
                if (isStillActiveUser(userId)) {
                    onRefreshMatches()
                }
            }
        }
    }

    private fun isStillActiveUser(userId: String): Boolean = synchronized(lock) {
        activeUserId == userId
    }

    private fun recordIfNew(key: String): Boolean = synchronized(lock) {
        if (!recentEventKeySet.add(key)) return false
        recentEventKeys.addLast(key)
        while (recentEventKeys.size > MAX_DEDUP_KEYS) {
            val evicted = recentEventKeys.removeFirst()
            recentEventKeySet.remove(evicted)
        }
        true
    }

    private fun clearDedupLocked() {
        recentEventKeys.clear()
        recentEventKeySet.clear()
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MS = 250L
        const val DEFAULT_RETRY_BACKOFF_MS = 2_000L
        const val MAX_RETRY_BACKOFF_MS = 30_000L
        private const val MAX_DEDUP_KEYS = 256
        private const val TAG = "MatchesRealtimeSync"
    }
}

/**
 * Opens a single authenticated Supabase Realtime channel scoped to [userId].
 * Server RLS (`matches_select_participant`, `messages_select_participant`) enforces authorization.
 */
fun observeSupabaseMatchesRealtime(
    client: SupabaseClient,
    userId: String
): Flow<MatchesRealtimeEvent> = channelFlow {
    val channel = client.realtime.channel("matches-inbox-$userId")

    val matchesInsertAsA = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
        table = "matches"
        filter("user_a_id", FilterOperator.EQ, userId)
    }
    val matchesInsertAsB = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
        table = "matches"
        filter("user_b_id", FilterOperator.EQ, userId)
    }
    val matchesUpdateAsA = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
        table = "matches"
        filter("user_a_id", FilterOperator.EQ, userId)
    }
    val matchesUpdateAsB = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
        table = "matches"
        filter("user_b_id", FilterOperator.EQ, userId)
    }
    val messagesInsert = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
        table = "messages"
    }
    val messagesUpdate = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
        table = "messages"
    }

    val jobs = listOf(
        launch {
            channel.status.collect { status ->
                if (status == RealtimeChannel.Status.SUBSCRIBED) {
                    send(MatchesRealtimeEvent.Connected)
                }
            }
        },
        launch {
            matchesInsertAsA.collect { action ->
                runCatching { action.decodeRecord<MatchRowDto>() }
                    .onSuccess { send(MatchesRealtimeEvent.MatchChanged(it)) }
            }
        },
        launch {
            matchesInsertAsB.collect { action ->
                runCatching { action.decodeRecord<MatchRowDto>() }
                    .onSuccess { send(MatchesRealtimeEvent.MatchChanged(it)) }
            }
        },
        launch {
            matchesUpdateAsA.collect { action ->
                runCatching { action.decodeRecord<MatchRowDto>() }
                    .onSuccess { send(MatchesRealtimeEvent.MatchChanged(it)) }
            }
        },
        launch {
            matchesUpdateAsB.collect { action ->
                runCatching { action.decodeRecord<MatchRowDto>() }
                    .onSuccess { send(MatchesRealtimeEvent.MatchChanged(it)) }
            }
        },
        launch {
            messagesInsert.collect { action ->
                runCatching { action.decodeRecord<MessageDto>() }
                    .onSuccess { msg ->
                        send(
                            MatchesRealtimeEvent.MessageInserted(
                                matchId = msg.matchId,
                                senderId = msg.senderId,
                                preview = msg.body.take(120),
                                createdAtIso = msg.createdAt
                            )
                        )
                    }
            }
        },
        launch {
            messagesUpdate.collect { action ->
                runCatching { action.decodeRecord<MessageDto>() }
                    .onSuccess { msg ->
                        send(
                            MatchesRealtimeEvent.MessageReadUpdated(
                                matchId = msg.matchId,
                                senderId = msg.senderId,
                                readAtIso = msg.readAt
                            )
                        )
                    }
            }
        }
    )

    try {
        channel.subscribe()
        awaitCancellation()
    } finally {
        jobs.forEach { it.cancel() }
        runCatching { client.realtime.removeChannel(channel) }
    }
}
