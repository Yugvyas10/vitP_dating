package com.example.vit_dating.data.realtime

import com.example.vit_dating.data.dto.MatchRowDto
import com.example.vit_dating.domain.model.AuthSession
import com.example.vit_dating.domain.model.AuthState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MatchesRealtimeSessionManagerTest {

    @Test
    fun newMatchEventTriggersDebouncedRefreshAndIgnoresUnrelatedAndDuplicateEvents() = runTest(StandardTestDispatcher()) {
        val authFlow = MutableStateFlow<AuthState>(
            AuthState.Authenticated(AuthSession("user-a", "a@vit.edu"))
        )
        val events = MutableSharedFlow<MatchesRealtimeEvent>(extraBufferCapacity = 16)
        var refreshCalls = 0
        val manager = MatchesRealtimeSessionManager(
            authState = authFlow,
            scope = backgroundScope,
            eventSource = { events },
            onRefreshMatches = { refreshCalls += 1 },
            onMatchUnmatched = {},
            onMatchPreviewUpdated = { _, _, _, _ -> },
            onRefreshUnreadForMatch = {},
            onClearMatches = {},
            isMatchKnown = { false },
            refreshDebounceMs = 250L
        )
        manager.start()
        runCurrent()

        // Unrelated match must be ignored.
        events.tryEmit(
            MatchesRealtimeEvent.MatchChanged(
                MatchRowDto("m-other", "x", "y", "2026-12-20T10:00:00Z")
            )
        )
        advanceTimeBy(300L)
        runCurrent()
        assertEquals(0, refreshCalls)

        // Burst of duplicate + two participant positions coalesces to one refresh.
        val rowAsA = MatchRowDto("m-1", "user-a", "user-b", "2026-12-20T10:01:00Z")
        val rowAsB = MatchRowDto("m-2", "user-c", "user-a", "2026-12-20T10:02:00Z")
        events.tryEmit(MatchesRealtimeEvent.MatchChanged(rowAsA))
        events.tryEmit(MatchesRealtimeEvent.MatchChanged(rowAsA))
        events.tryEmit(MatchesRealtimeEvent.MatchChanged(rowAsB))
        advanceTimeBy(250L)
        runCurrent()

        assertEquals(1, refreshCalls)
        manager.stop()
    }

    @Test
    fun unmatchAndDeleteRemoveMatchLocallyWithoutFullRefresh() = runTest(StandardTestDispatcher()) {
        val authFlow = MutableStateFlow<AuthState>(
            AuthState.Authenticated(AuthSession("user-a", "a@vit.edu"))
        )
        val events = MutableSharedFlow<MatchesRealtimeEvent>(extraBufferCapacity = 8)
        val removed = mutableListOf<String>()
        var refreshCalls = 0
        val manager = MatchesRealtimeSessionManager(
            authState = authFlow,
            scope = backgroundScope,
            eventSource = { events },
            onRefreshMatches = { refreshCalls += 1 },
            onMatchUnmatched = { removed += it },
            onMatchPreviewUpdated = { _, _, _, _ -> },
            onRefreshUnreadForMatch = {},
            onClearMatches = {},
            isMatchKnown = { true },
            refreshDebounceMs = 100L
        )
        manager.start()
        runCurrent()

        events.tryEmit(
            MatchesRealtimeEvent.MatchChanged(
                MatchRowDto(
                    id = "m-unmatch",
                    userAId = "user-a",
                    userBId = "user-b",
                    matchedAt = "2026-12-10T10:00:00Z",
                    unmatchedAt = "2026-12-20T11:00:00Z"
                )
            )
        )
        events.tryEmit(MatchesRealtimeEvent.MatchDeleted("m-deleted"))
        // Duplicate delete ignored.
        events.tryEmit(MatchesRealtimeEvent.MatchDeleted("m-deleted"))
        advanceTimeBy(200L)
        runCurrent()

        assertEquals(listOf("m-unmatch", "m-deleted"), removed)
        assertEquals(0, refreshCalls)
        manager.stop()
    }

    @Test
    fun messageInsertAndReadReceiptUpdatePreviewAndUnreadTargetedly() = runTest(StandardTestDispatcher()) {
        val authFlow = MutableStateFlow<AuthState>(
            AuthState.Authenticated(AuthSession("me", "me@vit.edu"))
        )
        val events = MutableSharedFlow<MatchesRealtimeEvent>(extraBufferCapacity = 16)
        val previewUpdates = mutableListOf<Triple<String, String, Boolean>>()
        val unreadRefreshes = mutableListOf<String>()
        var refreshCalls = 0
        val knownIds = mutableSetOf("m-known")

        val manager = MatchesRealtimeSessionManager(
            authState = authFlow,
            scope = backgroundScope,
            eventSource = { events },
            onRefreshMatches = { refreshCalls += 1 },
            onMatchUnmatched = {},
            onMatchPreviewUpdated = { matchId, preview, _, incrementUnread ->
                previewUpdates += Triple(matchId, preview, incrementUnread)
            },
            onRefreshUnreadForMatch = { unreadRefreshes += it },
            onClearMatches = {},
            isMatchKnown = { it in knownIds },
            refreshDebounceMs = 100L
        )
        manager.start()
        runCurrent()

        // Incoming message increments unread count.
        events.tryEmit(
            MatchesRealtimeEvent.MessageInserted("m-known", "other", "Chai later?", "2026-12-20T10:05:00Z")
        )
        // Duplicate message event is ignored.
        events.tryEmit(
            MatchesRealtimeEvent.MessageInserted("m-known", "other", "Chai later?", "2026-12-20T10:05:00Z")
        )
        // Own outgoing message updates preview without incrementing unread.
        events.tryEmit(
            MatchesRealtimeEvent.MessageInserted("m-known", "me", "Sure!", "2026-12-20T10:06:00Z")
        )
        // Read receipt for incoming message triggers targeted single-match unread refresh.
        events.tryEmit(
            MatchesRealtimeEvent.MessageReadUpdated("m-known", "other", "2026-12-20T10:07:00Z")
        )
        // Unknown match message triggers debounced full refresh.
        events.tryEmit(
            MatchesRealtimeEvent.MessageInserted("m-new", "other", "Hi!", "2026-12-20T10:08:00Z")
        )
        advanceTimeBy(150L)
        runCurrent()

        assertEquals(
            listOf(
                Triple("m-known", "Chai later?", true),
                Triple("m-known", "Sure!", false)
            ),
            previewUpdates
        )
        assertEquals(listOf("m-known"), unreadRefreshes)
        assertEquals(1, refreshCalls)
        manager.stop()
    }

    @Test
    fun reconnectTriggersRefreshAndTransientErrorRetriesWithBackoff() = runTest(StandardTestDispatcher()) {
        val authFlow = MutableStateFlow<AuthState>(
            AuthState.Authenticated(AuthSession("me", "me@vit.edu"))
        )
        var subscriptions = 0
        var refreshes = 0
        val secondFlow = MutableSharedFlow<MatchesRealtimeEvent>(extraBufferCapacity = 8)

        val manager = MatchesRealtimeSessionManager(
            authState = authFlow,
            scope = backgroundScope,
            eventSource = {
                subscriptions += 1
                if (subscriptions == 1) {
                    flow { throw RuntimeException("network dropped") }
                } else {
                    secondFlow
                }
            },
            onRefreshMatches = { refreshes += 1 },
            onMatchUnmatched = {},
            onMatchPreviewUpdated = { _, _, _, _ -> },
            onRefreshUnreadForMatch = {},
            onClearMatches = {},
            isMatchKnown = { true },
            refreshDebounceMs = 50L,
            initialRetryBackoffMs = 500L
        )
        manager.start()
        runCurrent()
        assertEquals(1, subscriptions)

        // Backoff elapsed -> reconnects.
        advanceTimeBy(500L)
        runCurrent()
        assertEquals(2, subscriptions)

        // Initial connect does not refresh; subsequent reconnect DOES refresh.
        secondFlow.tryEmit(MatchesRealtimeEvent.Connected)
        advanceTimeBy(100L)
        runCurrent()
        assertEquals(0, refreshes)

        secondFlow.tryEmit(MatchesRealtimeEvent.Connected)
        advanceTimeBy(100L)
        runCurrent()
        assertEquals(1, refreshes)
        manager.stop()
    }

    @Test
    fun startIsIdempotentAndSignOutAndAccountSwitchClearAndTearDownSubscriptions() = runTest(StandardTestDispatcher()) {
        val authFlow = MutableStateFlow<AuthState>(
            AuthState.Authenticated(AuthSession("user-1", "u1@vit.edu"))
        )
        val createdForUsers = mutableListOf<String>()
        val activeEvents = mutableMapOf<String, MutableSharedFlow<MatchesRealtimeEvent>>()
        var clearedCount = 0
        var refreshCalls = 0
        var pendingCancelled = false

        val manager = MatchesRealtimeSessionManager(
            authState = authFlow,
            scope = backgroundScope,
            eventSource = { userId ->
                createdForUsers += userId
                activeEvents.getOrPut(userId) { MutableSharedFlow(extraBufferCapacity = 8) }
            },
            onRefreshMatches = { refreshCalls += 1 },
            onMatchUnmatched = {},
            onMatchPreviewUpdated = { _, _, _, _ -> },
            onRefreshUnreadForMatch = {},
            onClearMatches = { clearedCount += 1 },
            isMatchKnown = { false },
            refreshDebounceMs = 200L
        )

        // Repeated start() must NOT open duplicate subscriptions.
        manager.start()
        manager.start()
        runCurrent()
        assertEquals(listOf("user-1"), createdForUsers)

        // Schedule a pending debounced refresh, then sign out BEFORE debounce expires.
        activeEvents["user-1"]?.tryEmit(
            MatchesRealtimeEvent.MatchChanged(
                MatchRowDto("m-stale", "user-1", "user-x", "2026-12-20T10:00:00Z")
            )
        )
        runCurrent()

        authFlow.value = AuthState.Unauthenticated
        runCurrent()
        advanceTimeBy(500L)
        runCurrent()
        pendingCancelled = (refreshCalls == 0)

        assertTrue(pendingCancelled)
        assertEquals(1, clearedCount)

        // Sign in as user-2 -> new subscription; switching to user-3 clears again.
        authFlow.value = AuthState.Authenticated(AuthSession("user-2", "u2@vit.edu"))
        runCurrent()
        authFlow.value = AuthState.Authenticated(AuthSession("user-3", "u3@vit.edu"))
        runCurrent()

        assertEquals(listOf("user-1", "user-2", "user-3"), createdForUsers)
        assertEquals(2, clearedCount)

        // Verify explicit stop() halts future auth transitions.
        val gate = CompletableDeferred<Unit>()
        manager.stop()
        authFlow.value = AuthState.Authenticated(AuthSession("user-4", "u4@vit.edu"))
        runCurrent()
        gate.complete(Unit)
        assertEquals(listOf("user-1", "user-2", "user-3"), createdForUsers)
    }
}
