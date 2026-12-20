package com.example.vit_dating.feature.matches

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.data.dto.MatchPhotoDto
import com.example.vit_dating.data.dto.MatchProfileDto
import com.example.vit_dating.data.dto.MatchRowDto
import com.example.vit_dating.data.dto.mapActiveMatches
import com.example.vit_dating.domain.model.DiscoveryCandidate
import com.example.vit_dating.domain.model.DiscoveryFilters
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
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MatchMappingAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun mapsBothParticipantPositionsAndSortsByLatestActivity() {
        val me = "user-b"
        val rows = listOf(
            // Current user is user_b_id
            MatchRowDto(
                id = "m-user-is-b",
                userAId = "user-a",
                userBId = me,
                matchedAt = "2026-12-10T10:00:00Z",
                lastMessageAt = "2026-12-12T08:00:00Z",
                lastMessagePreview = "Chai at 5?"
            ),
            // Current user is user_a_id
            MatchRowDto(
                id = "m-user-is-a",
                userAId = me,
                userBId = "user-c",
                matchedAt = "2026-12-11T10:00:00Z",
                lastMessageAt = null,
                lastMessagePreview = null
            )
        )
        val profiles = mapOf(
            "user-a" to MatchProfileDto("user-a", "Aarav", "bibwewadi", "Computer Engineering", 2027),
            "user-c" to MatchProfileDto("user-c", "Meera", "kondhwa", "Information Technology", 2026)
        )
        val photos = mapOf(
            "user-a" to listOf(
                MatchPhotoDto("user-a", "user-a/p2.jpg", sortOrder = 2),
                MatchPhotoDto("user-a", "user-a/p0.jpg", sortOrder = 0)
            )
        )
        val unread = mapOf("m-user-is-b" to 3)

        val mapped = mapActiveMatches(
            currentUserId = me,
            matchRows = rows,
            profilesById = profiles,
            photosByUserId = photos,
            unreadCountsByMatchId = unread
        )

        assertEquals(2, mapped.size)
        // Sorted by coalesce(last_message_at, matched_at) desc: m-user-is-b (Dec 12) before m-user-is-a (Dec 11)
        assertEquals("m-user-is-b", mapped[0].matchId)
        assertEquals("user-a", mapped[0].otherUserId)
        assertEquals("Aarav", mapped[0].otherName)
        assertEquals(VitCampus.BIBWEWADI, mapped[0].otherCampus)
        assertEquals("user-a/p0.jpg", mapped[0].otherPhotoPath)
        assertEquals(3, mapped[0].unreadCount)

        assertEquals("m-user-is-a", mapped[1].matchId)
        assertEquals("user-c", mapped[1].otherUserId)
        assertEquals("Meera", mapped[1].otherName)
        assertEquals(VitCampus.KONDHWA, mapped[1].otherCampus)
        assertNull(mapped[1].otherPhotoPath)
        assertEquals(0, mapped[1].unreadCount)
    }

    @Test
    fun excludesUnmatchedNonParticipantAndMissingProfileRows() {
        val me = "me"
        val rows = listOf(
            MatchRowDto(
                id = "m-unmatched",
                userAId = me,
                userBId = "u1",
                matchedAt = "2026-12-10T10:00:00Z",
                unmatchedAt = "2026-12-11T10:00:00Z"
            ),
            MatchRowDto(
                id = "m-other-pair",
                userAId = "u1",
                userBId = "u2",
                matchedAt = "2026-12-10T10:00:00Z"
            ),
            MatchRowDto(
                id = "m-missing-profile",
                userAId = me,
                userBId = "u-blocked",
                matchedAt = "2026-12-10T10:00:00Z"
            )
        )
        val profiles = mapOf(
            "u1" to MatchProfileDto("u1", "Rohan", "bibwewadi", "Mechanical", 2027),
            "u2" to MatchProfileDto("u2", "Riya", "kondhwa", "CS", 2027)
        )

        val mapped = mapActiveMatches(
            currentUserId = me,
            matchRows = rows,
            profilesById = profiles,
            photosByUserId = emptyMap()
        )

        assertTrue(mapped.isEmpty())
    }

    @Test
    fun returnsEmptyListWhenNoMatchesOrUnauthenticated() {
        val result = mapActiveMatches(
            currentUserId = "",
            matchRows = listOf(
                MatchRowDto("m1", "a", "b", "2026-12-10T10:00:00Z")
            ),
            profilesById = mapOf("b" to MatchProfileDto("b", "X", "bibwewadi", "CS", 2027)),
            photosByUserId = emptyMap()
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun viewModelHandlesErrorRetryAndClearsMatchesOnSignOut() = runTest {
        val repo = FakeMatchesDiscoveryRepository(
            loadResult = AppResult.Failure(UiError.Network("No internet"))
        )
        val vm = MatchesViewModel(repo)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isLoading)
        assertEquals("No internet", vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.isEmpty)

        val activeMatch = MatchSummary(
            matchId = "match-live-1",
            otherUserId = "u-ishita",
            otherName = "Ishita",
            otherCampus = VitCampus.BIBWEWADI,
            otherBranch = "Computer Engineering",
            otherYear = 2027,
            matchedAtEpochMs = 1_000L,
            lastMessagePreview = "Hey!",
            lastMessageAtEpochMs = 2_000L,
            otherPhotoPath = "u-ishita/main.jpg"
        )
        repo.loadResult = AppResult.Success(listOf(activeMatch))
        vm.refreshMatches()
        advanceUntilIdle()

        assertNull(vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isEmpty)
        assertEquals(1, vm.uiState.value.conversations.size)
        assertEquals("match-live-1", vm.uiState.value.conversations.first().matchId)

        // Sign-out clears matches immediately.
        repo.clearMatches()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isEmpty)
        assertTrue(vm.uiState.value.conversations.isEmpty())
        assertTrue(vm.uiState.value.newMatches.isEmpty())
        collector.cancel()
    }

    @Test
    fun viewModelSplitsNewMatchesAndConversationsAndFiltersBySearch() = runTest {
        val newMatch = MatchSummary(
            matchId = "m-new",
            otherUserId = "u-new",
            otherName = "Ananya",
            otherCampus = VitCampus.KONDHWA,
            otherBranch = "IT",
            otherYear = 2027,
            matchedAtEpochMs = 5_000L
        )
        val convo = MatchSummary(
            matchId = "m-chat",
            otherUserId = "u-chat",
            otherName = "Kabir",
            otherCampus = VitCampus.BIBWEWADI,
            otherBranch = "Mechanical",
            otherYear = 2026,
            matchedAtEpochMs = 1_000L,
            lastMessagePreview = "See you near auditorium",
            lastMessageAtEpochMs = 6_000L
        )
        val repo = FakeMatchesDiscoveryRepository(
            loadResult = AppResult.Success(listOf(newMatch, convo))
        )
        val vm = MatchesViewModel(repo)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect()
        }
        advanceUntilIdle()

        assertEquals(listOf("m-new"), vm.uiState.value.newMatches.map { it.matchId })
        assertEquals(listOf("m-chat"), vm.uiState.value.conversations.map { it.matchId })

        vm.onSearchChanged("kondhwa")
        advanceUntilIdle()
        assertEquals(listOf("m-new"), vm.uiState.value.newMatches.map { it.matchId })
        assertTrue(vm.uiState.value.conversations.isEmpty())
        assertNotNull(vm.uiState.value.newMatches.first().otherName)
        collector.cancel()
    }

    private class FakeMatchesDiscoveryRepository(
        var loadResult: AppResult<List<MatchSummary>>
    ) : DiscoveryRepository {
        private val _matches = MutableStateFlow<List<MatchSummary>>(emptyList())
        override val matches: StateFlow<List<MatchSummary>> = _matches

        override suspend fun loadQuota(): AppResult<QuotaState> = AppResult.Success(QuotaState())
        override suspend fun loadCandidates(filters: DiscoveryFilters, limit: Int): AppResult<List<DiscoveryCandidate>> =
            AppResult.Success(emptyList())
        override suspend fun recordSwipe(candidate: DiscoveryCandidate, direction: SwipeDirection): AppResult<SwipeOutcome> =
            AppResult.Success(SwipeOutcome(false, null, null, QuotaState()))
        override suspend fun rewindLastSwipe(): AppResult<DiscoveryCandidate?> = AppResult.Success(null)
        override suspend fun blockUser(targetUserId: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun reportUser(targetUserId: String, reason: ReportReason, details: String): AppResult<Unit> =
            AppResult.Success(Unit)
        override suspend fun unmatch(matchId: String): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun loadMatches(): AppResult<List<MatchSummary>> {
            val res = loadResult
            if (res is AppResult.Success) {
                _matches.value = res.data
            }
            return res
        }

        override fun clearMatches() {
            _matches.value = emptyList()
        }
    }
}
