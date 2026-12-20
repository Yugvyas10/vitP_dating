package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.DiscoveryCandidate
import com.example.vit_dating.domain.model.DiscoveryFilters
import com.example.vit_dating.domain.model.MatchSummary
import com.example.vit_dating.domain.model.QuotaState
import com.example.vit_dating.domain.model.ReportReason
import com.example.vit_dating.domain.model.SwipeDirection
import com.example.vit_dating.domain.model.SwipeOutcome
import com.example.vit_dating.domain.repository.DiscoveryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UnconfiguredDiscoveryRepository : DiscoveryRepository {
    override val matches: StateFlow<List<MatchSummary>> =
        MutableStateFlow<List<MatchSummary>>(emptyList()).asStateFlow()

    override suspend fun loadQuota(): AppResult<QuotaState> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun loadCandidates(
        filters: DiscoveryFilters,
        limit: Int
    ): AppResult<List<DiscoveryCandidate>> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun recordSwipe(
        candidate: DiscoveryCandidate,
        direction: SwipeDirection
    ): AppResult<SwipeOutcome> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun rewindLastSwipe(): AppResult<DiscoveryCandidate?> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun blockUser(targetUserId: String): AppResult<Unit> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun reportUser(
        targetUserId: String,
        reason: ReportReason,
        details: String
    ): AppResult<Unit> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun unmatch(matchId: String): AppResult<Unit> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun loadMatches(): AppResult<List<MatchSummary>> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override fun clearMatches() = Unit
}
