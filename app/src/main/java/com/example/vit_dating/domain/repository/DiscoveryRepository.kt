package com.example.vit_dating.domain.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.domain.model.DiscoveryCandidate
import com.example.vit_dating.domain.model.DiscoveryFilters
import com.example.vit_dating.domain.model.MatchSummary
import com.example.vit_dating.domain.model.QuotaState
import com.example.vit_dating.domain.model.ReportReason
import com.example.vit_dating.domain.model.SwipeDirection
import com.example.vit_dating.domain.model.SwipeOutcome
import kotlinx.coroutines.flow.StateFlow

interface DiscoveryRepository {
    val matches: StateFlow<List<MatchSummary>>

    suspend fun loadQuota(): AppResult<QuotaState>

    suspend fun loadCandidates(
        filters: DiscoveryFilters,
        limit: Int = 20
    ): AppResult<List<DiscoveryCandidate>>

    suspend fun recordSwipe(
        candidate: DiscoveryCandidate,
        direction: SwipeDirection
    ): AppResult<SwipeOutcome>

    suspend fun rewindLastSwipe(): AppResult<DiscoveryCandidate?>

    suspend fun blockUser(targetUserId: String): AppResult<Unit>

    suspend fun reportUser(
        targetUserId: String,
        reason: ReportReason,
        details: String = ""
    ): AppResult<Unit>

    suspend fun unmatch(matchId: String): AppResult<Unit>

    suspend fun loadMatches(): AppResult<List<MatchSummary>>

    fun clearMatches()

    fun startRealtimeSync() = Unit

    fun stopRealtimeSync() = Unit

    fun markMatchReadLocally(matchId: String) = Unit
}
