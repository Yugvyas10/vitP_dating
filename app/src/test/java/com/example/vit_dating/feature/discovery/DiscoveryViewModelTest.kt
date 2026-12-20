package com.example.vit_dating.feature.discovery

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.DiscoveryCandidate
import com.example.vit_dating.domain.model.DiscoveryFilters
import com.example.vit_dating.domain.model.Gender
import com.example.vit_dating.domain.model.MatchSummary
import com.example.vit_dating.domain.model.QuotaState
import com.example.vit_dating.domain.model.ReportReason
import com.example.vit_dating.domain.model.SwipeDirection
import com.example.vit_dating.domain.model.SwipeOutcome
import com.example.vit_dating.domain.model.VitCampus
import com.example.vit_dating.domain.repository.DiscoveryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoveryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val sampleA = DiscoveryCandidate(
        id = "u1",
        displayName = "Ananya",
        age = 21,
        gender = Gender.WOMAN,
        campus = VitCampus.BIBWEWADI,
        branch = "Computer Engineering",
        graduationYear = 2027
    )
    private val sampleB = DiscoveryCandidate(
        id = "u2",
        displayName = "Kabir",
        age = 22,
        gender = Gender.MAN,
        campus = VitCampus.KONDHWA,
        branch = "AI & Data Science",
        graduationYear = 2026
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsCandidatesOnInit() = runTest {
        val vm = DiscoveryViewModel(FakeDiscoveryRepository(listOf(sampleA, sampleB)))
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.candidates.size)
        assertEquals(false, vm.uiState.value.isLoading)
    }

    @Test
    fun mutualLikeOpensMatchCelebrationAndAdvancesDeck() = runTest {
        val repo = FakeDiscoveryRepository(
            candidates = listOf(sampleA, sampleB),
            swipeResult = AppResult.Success(
                SwipeOutcome(
                    isMatch = true,
                    matchId = "m1",
                    matchedCandidate = sampleA,
                    quotaState = QuotaState(likesRemaining = 24)
                )
            )
        )
        val vm = DiscoveryViewModel(repo)
        advanceUntilIdle()

        vm.swipeTopCard(SwipeDirection.LIKE)
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.candidates.size)
        assertEquals("u2", vm.uiState.value.candidates.first().id)
        assertEquals(24, vm.uiState.value.quota.likesRemaining)
        assertNotNull(vm.uiState.value.matchCelebration)
        assertEquals("m1", vm.uiState.value.matchCelebration?.matchId)
    }

    @Test
    fun dailyLimitErrorKeepsCandidateAndShowsLimitBanner() = runTest {
        val repo = FakeDiscoveryRepository(
            candidates = listOf(sampleA),
            swipeResult = AppResult.Failure(UiError.RateLimited("Daily limit reached"))
        )
        val vm = DiscoveryViewModel(repo)
        advanceUntilIdle()

        vm.swipeTopCard(SwipeDirection.LIKE)
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.candidates.size)
        assertEquals("Daily limit reached", vm.uiState.value.limitReachedMessage)
        assertNull(vm.uiState.value.matchCelebration)
    }

    @Test
    fun rewindForbiddenRequestsPaywall() = runTest {
        val repo = FakeDiscoveryRepository(
            candidates = listOf(sampleA),
            rewindResult = AppResult.Failure(UiError.Forbidden("VIT+ required"))
        )
        val vm = DiscoveryViewModel(repo)
        advanceUntilIdle()

        vm.rewind()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.openPaywallRequested)
    }

    @Test
    fun blockRemovesCandidateFromDeck() = runTest {
        val vm = DiscoveryViewModel(FakeDiscoveryRepository(listOf(sampleA, sampleB)))
        advanceUntilIdle()

        vm.blockCandidate(sampleA)
        advanceUntilIdle()

        assertEquals(listOf("u2"), vm.uiState.value.candidates.map { it.id })
    }

    private class FakeDiscoveryRepository(
        private val candidates: List<DiscoveryCandidate>,
        private val swipeResult: AppResult<SwipeOutcome> = AppResult.Success(
            SwipeOutcome(false, null, null, QuotaState())
        ),
        private val rewindResult: AppResult<DiscoveryCandidate?> = AppResult.Success(null)
    ) : DiscoveryRepository {
        override val matches: StateFlow<List<MatchSummary>> = MutableStateFlow(emptyList())
        override suspend fun loadQuota(): AppResult<QuotaState> = AppResult.Success(QuotaState())
        override suspend fun loadCandidates(filters: DiscoveryFilters, limit: Int): AppResult<List<DiscoveryCandidate>> =
            AppResult.Success(candidates)
        override suspend fun recordSwipe(candidate: DiscoveryCandidate, direction: SwipeDirection): AppResult<SwipeOutcome> =
            swipeResult
        override suspend fun rewindLastSwipe(): AppResult<DiscoveryCandidate?> = rewindResult
        override suspend fun blockUser(targetUserId: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun reportUser(targetUserId: String, reason: ReportReason, details: String): AppResult<Unit> =
            AppResult.Success(Unit)
        override suspend fun unmatch(matchId: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun loadMatches(): AppResult<List<MatchSummary>> = AppResult.Success(emptyList())
        override fun clearMatches() = Unit
    }
}
