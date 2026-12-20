package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.core.security.SafeLogger
import com.example.vit_dating.data.dto.BlockInsertDto
import com.example.vit_dating.data.dto.DiscoveryCandidateDto
import com.example.vit_dating.data.dto.MatchPhotoDto
import com.example.vit_dating.data.dto.MatchProfileDto
import com.example.vit_dating.data.dto.MatchRowDto
import com.example.vit_dating.data.dto.RecordSwipeResultDto
import com.example.vit_dating.data.dto.ReportInsertDto
import com.example.vit_dating.data.dto.UnreadMessageMatchDto
import com.example.vit_dating.data.dto.mapActiveMatches
import com.example.vit_dating.data.dto.parseIsoTimestampMillis
import com.example.vit_dating.data.dto.toDomain
import com.example.vit_dating.data.realtime.MatchesRealtimeSessionManager
import com.example.vit_dating.data.realtime.observeSupabaseMatchesRealtime
import com.example.vit_dating.domain.model.AuthState
import com.example.vit_dating.domain.model.DiscoveryCandidate
import com.example.vit_dating.domain.model.DiscoveryFilters
import com.example.vit_dating.domain.model.MatchSummary
import com.example.vit_dating.domain.model.QuotaState
import com.example.vit_dating.domain.model.ReportReason
import com.example.vit_dating.domain.model.SwipeDirection
import com.example.vit_dating.domain.model.SwipeOutcome
import com.example.vit_dating.domain.repository.DiscoveryRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseDiscoveryRepository(
    private val client: SupabaseClient,
    authState: StateFlow<AuthState>? = null,
    scope: CoroutineScope? = null
) : DiscoveryRepository {

    private val _matches = MutableStateFlow<List<MatchSummary>>(emptyList())
    override val matches: StateFlow<List<MatchSummary>> = _matches.asStateFlow()

    private var matchesEpoch: Long = 0L

    private val realtimeManager: MatchesRealtimeSessionManager? =
        if (authState != null && scope != null) {
            MatchesRealtimeSessionManager(
                authState = authState,
                scope = scope,
                eventSource = { userId -> observeSupabaseMatchesRealtime(client, userId) },
                onRefreshMatches = { loadMatches() },
                onMatchUnmatched = { matchId -> removeMatchLocally(matchId) },
                onMatchPreviewUpdated = { matchId, preview, createdAtIso, incrementUnread ->
                    applyMatchPreviewUpdate(matchId, preview, createdAtIso, incrementUnread)
                },
                onRefreshUnreadForMatch = { matchId -> refreshUnreadCountForMatch(matchId) },
                onClearMatches = { clearMatches() },
                isMatchKnown = { matchId ->
                    synchronized(this) { _matches.value.any { it.matchId == matchId } }
                }
            )
        } else {
            null
        }

    init {
        realtimeManager?.start()
    }

    override fun startRealtimeSync() {
        realtimeManager?.start()
    }

    override fun stopRealtimeSync() {
        realtimeManager?.stop()
    }

    override fun markMatchReadLocally(matchId: String) {
        synchronized(this) {
            _matches.value = _matches.value.map { match ->
                if (match.matchId == matchId && match.unreadCount != 0) {
                    match.copy(unreadCount = 0)
                } else {
                    match
                }
            }
        }
    }

    override suspend fun loadQuota(): AppResult<QuotaState> {
        // Authoritative quota updates are returned by record_swipe() and hydrated from server RPCs.
        return AppResult.Success(QuotaState())
    }

    override suspend fun loadCandidates(
        filters: DiscoveryFilters,
        limit: Int
    ): AppResult<List<DiscoveryCandidate>> = runCatching {
        val result = client.postgrest.rpc(
            function = "get_discovery_candidates",
            parameters = buildJsonObject { put("p_limit", limit) }
        ).decodeList<DiscoveryCandidateDto>()

        val filtered = result
            .mapIndexed { index, dto -> dto.toDomain(index) }
            .filter { candidate ->
                candidate.campus in filters.campuses &&
                    candidate.age in filters.minAge..filters.maxAge &&
                    candidate.graduationYear in filters.minYear..filters.maxYear
            }
        AppResult.Success(filtered)
    }.getOrElse { error ->
        SafeLogger.w(TAG, "loadCandidates failed: ${error::class.simpleName}")
        AppResult.Failure(UiError.Network("Could not load profiles right now."))
    }

    override suspend fun loadMatches(): AppResult<List<MatchSummary>> = runCatching {
        val requestEpoch = synchronized(this) { matchesEpoch }
        val me = client.auth.currentUserOrNull()?.id ?: run {
            clearMatches()
            return@runCatching AppResult.Failure(UiError.Unauthorized())
        }

        val matchRows = client.postgrest["matches"]
            .select(
                columns = Columns.list(
                    "id",
                    "user_a_id",
                    "user_b_id",
                    "matched_at",
                    "last_message_at",
                    "last_message_preview",
                    "unmatched_at"
                )
            ) {
                filter {
                    exact("unmatched_at", null)
                    or {
                        eq("user_a_id", me)
                        eq("user_b_id", me)
                    }
                }
            }
            .decodeList<MatchRowDto>()
            .filter { it.unmatchedAt == null && (it.userAId == me || it.userBId == me) }

        if (matchRows.isEmpty()) {
            val applied = applyMatchesIfCurrent(requestEpoch, emptyList())
            return@runCatching if (applied) {
                AppResult.Success(emptyList())
            } else {
                AppResult.Failure(UiError.Unauthorized("Session changed. Please try again."))
            }
        }

        val otherUserIds = matchRows
            .map { if (it.userAId == me) it.userBId else it.userAId }
            .filter { it != me }
            .distinct()

        // Fetch ONLY permitted display fields for matched users (no birth_date or private preferences).
        val profilesById = client.postgrest["profiles"]
            .select(
                columns = Columns.list(
                    "id",
                    "display_name",
                    "campus",
                    "branch",
                    "graduation_year"
                )
            ) {
                filter { isIn("id", otherUserIds) }
            }
            .decodeList<MatchProfileDto>()
            .associateBy { it.id }

        // Fetch bucket-relative photo paths only (resolved through ProfilePhotoUrlResolver in UI).
        val photosByUserId = runCatching {
            client.postgrest["profile_photos"]
                .select(columns = Columns.list("user_id", "storage_path", "sort_order")) {
                    filter { isIn("user_id", otherUserIds) }
                }
                .decodeList<MatchPhotoDto>()
                .groupBy { it.userId }
        }.onFailure { error ->
            SafeLogger.w(TAG, "loadMatches photos query failed: ${error::class.simpleName}")
        }.getOrDefault(emptyMap())

        val matchIds = matchRows.map { it.id }.distinct()
        val unreadCounts = runCatching {
            client.postgrest["messages"]
                .select(columns = Columns.list("match_id")) {
                    filter {
                        isIn("match_id", matchIds)
                        neq("sender_id", me)
                        exact("read_at", null)
                    }
                }
                .decodeList<UnreadMessageMatchDto>()
                .groupingBy { it.matchId }
                .eachCount()
        }.onFailure { error ->
            SafeLogger.w(TAG, "loadMatches unread query failed: ${error::class.simpleName}")
        }.getOrDefault(emptyMap())

        val mapped = mapActiveMatches(
            currentUserId = me,
            matchRows = matchRows,
            profilesById = profilesById,
            photosByUserId = photosByUserId,
            unreadCountsByMatchId = unreadCounts
        )

        val applied = applyMatchesIfCurrent(requestEpoch, mapped)
        if (applied) {
            AppResult.Success(mapped)
        } else {
            AppResult.Failure(UiError.Unauthorized("Session changed. Please try again."))
        }
    }.getOrElse { error ->
        SafeLogger.w(TAG, "loadMatches failed: ${error::class.simpleName}")
        val msg = error.message.orEmpty()
        if (msg.contains("42501") || msg.contains("permission", ignoreCase = true)) {
            AppResult.Failure(UiError.Forbidden("You don't have permission to view matches."))
        } else {
            AppResult.Failure(UiError.Network("Could not load matches. Check your connection."))
        }
    }

    private suspend fun refreshUnreadCountForMatch(matchId: String) {
        val requestEpoch = synchronized(this) { matchesEpoch }
        val me = client.auth.currentUserOrNull()?.id ?: return

        val count = runCatching {
            client.postgrest["messages"]
                .select(columns = Columns.list("match_id")) {
                    filter {
                        eq("match_id", matchId)
                        neq("sender_id", me)
                        exact("read_at", null)
                    }
                }
                .decodeList<UnreadMessageMatchDto>()
                .size
        }.onFailure { error ->
            SafeLogger.w(TAG, "refreshUnreadCount failed: ${error::class.simpleName}")
        }.getOrNull() ?: return

        synchronized(this) {
            if (matchesEpoch != requestEpoch) return
            _matches.value = _matches.value.map { match ->
                if (match.matchId == matchId) match.copy(unreadCount = count.coerceAtLeast(0)) else match
            }
        }
    }

    override fun clearMatches() {
        synchronized(this) {
            matchesEpoch += 1L
            _matches.value = emptyList()
        }
    }

    private fun removeMatchLocally(matchId: String) {
        synchronized(this) {
            _matches.value = _matches.value.filterNot { it.matchId == matchId }
        }
    }

    private fun applyMatchPreviewUpdate(
        matchId: String,
        preview: String,
        createdAtIso: String,
        incrementUnread: Boolean
    ) {
        val eventTimeMs = parseIsoTimestampMillis(createdAtIso)
        synchronized(this) {
            var changed = false
            val updated = _matches.value.map { match ->
                if (match.matchId != matchId) return@map match
                changed = true
                val existingTime = match.lastMessageAtEpochMs ?: 0L
                val isNewerOrEqual = eventTimeMs >= existingTime
                match.copy(
                    lastMessagePreview = if (isNewerOrEqual) preview else match.lastMessagePreview,
                    lastMessageAtEpochMs = if (isNewerOrEqual) eventTimeMs else match.lastMessageAtEpochMs,
                    unreadCount = if (incrementUnread) match.unreadCount + 1 else match.unreadCount
                )
            }
            if (changed) {
                _matches.value = updated.sortedByDescending { it.lastMessageAtEpochMs ?: it.matchedAtEpochMs }
            }
        }
    }

    private fun applyMatchesIfCurrent(requestEpoch: Long, list: List<MatchSummary>): Boolean {
        return synchronized(this) {
            if (matchesEpoch == requestEpoch) {
                _matches.value = list
                true
            } else {
                false
            }
        }
    }

    override suspend fun recordSwipe(
        candidate: DiscoveryCandidate,
        direction: SwipeDirection
    ): AppResult<SwipeOutcome> = runCatching {
        val result = client.postgrest.rpc(
            function = "record_swipe",
            parameters = buildJsonObject {
                put("p_target_id", candidate.id)
                put("p_direction", direction.dbValue)
            }
        ).decodeSingle<RecordSwipeResultDto>()

        val quota = QuotaState(
            likesRemaining = result.likesRemaining.coerceAtLeast(0),
            likeLimit = QuotaState.FREE_DAILY_LIKE_LIMIT,
            superLikesRemaining = result.superLikesRemaining.coerceAtLeast(0),
            superLikeLimit = if (result.isUnlimited) {
                QuotaState.PLUS_DAILY_SUPER_LIKE_LIMIT
            } else {
                QuotaState.FREE_DAILY_SUPER_LIKE_LIMIT
            },
            isUnlimited = result.isUnlimited
        )

        val matchId = result.matchId
        if (result.isMatch && matchId != null) {
            val newMatch = MatchSummary(
                matchId = matchId,
                otherUserId = candidate.id,
                otherName = candidate.displayName,
                otherCampus = candidate.campus,
                otherBranch = candidate.branch,
                otherYear = candidate.graduationYear,
                matchedAtEpochMs = System.currentTimeMillis(),
                accentPaletteIndex = (candidate.id.hashCode() and Int.MAX_VALUE) % 6,
                otherPhotoPath = candidate.photoUrls.firstOrNull()
            )
            synchronized(this) {
                val existing = _matches.value.filterNot { it.matchId == matchId }
                _matches.value = listOf(newMatch) + existing
            }
        }

        AppResult.Success(
            SwipeOutcome(
                isMatch = result.isMatch,
                matchId = matchId,
                matchedCandidate = if (result.isMatch) candidate else null,
                quotaState = quota
            )
        )
    }.getOrElse { error ->
        val message = error.message.orEmpty()
        SafeLogger.w(TAG, "recordSwipe failed: ${error::class.simpleName}")
        when {
            message.contains("DAILY_LIKE_LIMIT_REACHED") ->
                AppResult.Failure(UiError.RateLimited("You've used all 25 daily likes. Upgrade to VIT+ for unlimited likes."))
            message.contains("DAILY_SUPER_LIKE_LIMIT_REACHED") ->
                AppResult.Failure(UiError.RateLimited("You've used your daily Super Likes. Try again tomorrow."))
            else ->
                AppResult.Failure(UiError.Server("Could not save swipe. Please try again."))
        }
    }

    override suspend fun rewindLastSwipe(): AppResult<DiscoveryCandidate?> = runCatching {
        client.postgrest.rpc("rewind_last_swipe")
        AppResult.Success(null)
    }.getOrElse { error ->
        val message = error.message.orEmpty()
        if (message.contains("VIT_PLUS_REQUIRED")) {
            AppResult.Failure(UiError.Forbidden("Rewind is included with VIT+."))
        } else {
            SafeLogger.w(TAG, "rewindLastSwipe failed: ${error::class.simpleName}")
            AppResult.Failure(UiError.Server("Could not rewind last swipe."))
        }
    }

    override suspend fun blockUser(targetUserId: String): AppResult<Unit> = runCatching {
        val me = client.auth.currentUserOrNull()?.id
            ?: return@runCatching AppResult.Failure(UiError.Unauthorized())
        client.postgrest["blocks"].insert(BlockInsertDto(blockerId = me, blockedId = targetUserId))
        synchronized(this) {
            _matches.value = _matches.value.filterNot { it.otherUserId == targetUserId }
        }
        AppResult.Success(Unit)
    }.getOrElse { error ->
        SafeLogger.w(TAG, "blockUser failed: ${error::class.simpleName}")
        AppResult.Failure(UiError.Server("Could not block user."))
    }

    override suspend fun reportUser(
        targetUserId: String,
        reason: ReportReason,
        details: String
    ): AppResult<Unit> = runCatching {
        val me = client.auth.currentUserOrNull()?.id
            ?: return@runCatching AppResult.Failure(UiError.Unauthorized())
        client.postgrest["reports"].insert(
            ReportInsertDto(
                reporterId = me,
                reportedId = targetUserId,
                reason = reason.dbValue,
                details = details.trim().take(1000)
            )
        )
        AppResult.Success(Unit)
    }.getOrElse { error ->
        SafeLogger.w(TAG, "reportUser failed: ${error::class.simpleName}")
        AppResult.Failure(UiError.Server("Could not submit report."))
    }

    override suspend fun unmatch(matchId: String): AppResult<Unit> = runCatching {
        client.postgrest.rpc(
            function = "unmatch_user",
            parameters = buildJsonObject { put("p_match_id", matchId) }
        )
        removeMatchLocally(matchId)
        AppResult.Success(Unit)
    }.getOrElse { error ->
        SafeLogger.w(TAG, "unmatch failed: ${error::class.simpleName}")
        AppResult.Failure(UiError.Server("Could not unmatch right now."))
    }

    private companion object {
        const val TAG = "SupabaseDiscoveryRepo"
    }
}
