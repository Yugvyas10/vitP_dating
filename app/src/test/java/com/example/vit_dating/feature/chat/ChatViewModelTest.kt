package com.example.vit_dating.feature.chat

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.ChatMessage
import com.example.vit_dating.domain.model.DiscoveryCandidate
import com.example.vit_dating.domain.model.DiscoveryFilters
import com.example.vit_dating.domain.model.MatchSummary
import com.example.vit_dating.domain.model.MessageDeliveryStatus
import com.example.vit_dating.domain.model.QuotaState
import com.example.vit_dating.domain.model.ReportReason
import com.example.vit_dating.domain.model.SwipeDirection
import com.example.vit_dating.domain.model.SwipeOutcome
import com.example.vit_dating.domain.repository.ChatRepository
import com.example.vit_dating.domain.repository.DiscoveryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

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
    fun rejectsBlankMessageWithoutCallingRepository() = runTest {
        val chatRepo = FakeChatRepository()
        val vm = ChatViewModel("m1", "Ishita", chatRepo, NoOpDiscoveryRepository())
        advanceUntilIdle()

        vm.onComposerChanged("   ")
        vm.sendMessage()
        advanceUntilIdle()

        assertEquals(0, chatRepo.sendCalls)
        assertTrue(vm.uiState.value.errorMessage != null)
    }

    @Test
    fun sendMessageAppendsSentMessageAndClearsComposer() = runTest {
        val chatRepo = FakeChatRepository()
        val vm = ChatViewModel("m1", "Ishita", chatRepo, NoOpDiscoveryRepository())
        advanceUntilIdle()

        vm.onComposerChanged("Coffee after lab?")
        vm.sendMessage()
        advanceUntilIdle()

        assertEquals(1, chatRepo.sendCalls)
        assertEquals("m1", chatRepo.lastMatchId)
        assertEquals("", vm.uiState.value.composerText)
        assertEquals(1, vm.uiState.value.messages.size)
        assertEquals(MessageDeliveryStatus.SENT, vm.uiState.value.messages.first().status)
    }

    @Test
    fun sendFailureMarksMessageFailedForRetryAndRetrySucceedsWithoutDuplicates() = runTest {
        val chatRepo = FakeChatRepository(sendError = UiError.Network("Offline"))
        val vm = ChatViewModel("match-42", "Ishita", chatRepo, NoOpDiscoveryRepository())
        advanceUntilIdle()

        vm.onComposerChanged("Hello!")
        vm.sendMessage()
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.messages.size)
        val failed = vm.uiState.value.messages.first()
        assertEquals(MessageDeliveryStatus.FAILED, failed.status)
        assertEquals("match-42", chatRepo.lastMatchId)

        chatRepo.sendError = null
        vm.retryMessage(failed)
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.messages.size)
        assertEquals(MessageDeliveryStatus.SENT, vm.uiState.value.messages.first().status)
        assertEquals("Hello!", vm.uiState.value.messages.first().body)
    }

    @Test
    fun unauthorizedLoadStopsSpinnerAndSkipsMarkReadAndObserve() = runTest {
        val chatRepo = FakeChatRepository(
            loadResult = AppResult.Failure(UiError.Forbidden("You don't have permission to view this conversation."))
        )
        val vm = ChatViewModel("match-forbidden", "Ishita", chatRepo, NoOpDiscoveryRepository())
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isLoading)
        assertNotNull(vm.uiState.value.errorMessage)
        assertEquals(0, chatRepo.markReadCalls)
        assertEquals(0, chatRepo.observeCalls)
        assertEquals("match-forbidden", chatRepo.lastLoadMatchId)
    }

    @Test
    fun forbiddenSendShowsPermissionErrorAndMarksBubbleFailed() = runTest {
        val chatRepo = FakeChatRepository(
            sendError = UiError.Forbidden("You can no longer message this match.")
        )
        val vm = ChatViewModel("m-unmatched", "Ishita", chatRepo, NoOpDiscoveryRepository())
        advanceUntilIdle()

        vm.onComposerChanged("Still there?")
        vm.sendMessage()
        advanceUntilIdle()

        assertEquals("You can no longer message this match.", vm.uiState.value.errorMessage)
        assertEquals(MessageDeliveryStatus.FAILED, vm.uiState.value.messages.first().status)
    }

    @Test
    fun unmatchSetsUnmatchedFlag() = runTest {
        val vm = ChatViewModel("m1", "Ishita", FakeChatRepository(), NoOpDiscoveryRepository())
        advanceUntilIdle()

        vm.unmatch()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isUnmatched)
    }

    @Test
    fun successfulMarkReadClearsUnreadBadgeLocally() = runTest {
        val discoveryRepo = NoOpDiscoveryRepository()
        ChatViewModel("m-unread", "Ishita", FakeChatRepository(), discoveryRepo)
        advanceUntilIdle()

        assertEquals(listOf("m-unread"), discoveryRepo.markedReadMatchIds)
    }

    @Test
    fun failedMarkReadDoesNotClearUnreadBadgeLocally() = runTest {
        val discoveryRepo = NoOpDiscoveryRepository()
        val chatRepo = FakeChatRepository(
            markReadResult = AppResult.Failure(UiError.Network("Offline"))
        )
        ChatViewModel("m-unread", "Ishita", chatRepo, discoveryRepo)
        advanceUntilIdle()

        assertTrue(discoveryRepo.markedReadMatchIds.isEmpty())
    }

    private class FakeChatRepository(
        var loadResult: AppResult<List<ChatMessage>>? = null,
        var sendError: UiError? = null,
        var markReadResult: AppResult<Unit> = AppResult.Success(Unit)
    ) : ChatRepository {
        var sendCalls = 0
        var markReadCalls = 0
        var observeCalls = 0
        var lastLoadMatchId: String? = null
        var lastMatchId: String? = null
        private val flow = MutableStateFlow<List<ChatMessage>>(emptyList())

        override fun observeMessages(matchId: String): Flow<List<ChatMessage>> {
            observeCalls++
            lastMatchId = matchId
            return flow
        }

        override suspend fun loadMessages(matchId: String): AppResult<List<ChatMessage>> {
            lastLoadMatchId = matchId
            return loadResult ?: AppResult.Success(flow.value)
        }

        override suspend fun sendMessage(matchId: String, body: String): AppResult<ChatMessage> {
            sendCalls++
            lastMatchId = matchId
            sendError?.let { return AppResult.Failure(it) }
            val msg = ChatMessage("id-$sendCalls", matchId, "me", body, 1000L, isMine = true)
            flow.value = flow.value + msg
            return AppResult.Success(msg)
        }

        override suspend fun markRead(matchId: String): AppResult<Unit> {
            markReadCalls++
            lastMatchId = matchId
            return markReadResult
        }

        override suspend fun registerFcmToken(token: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun unregisterFcmToken(token: String): AppResult<Unit> = AppResult.Success(Unit)
    }

    private class NoOpDiscoveryRepository : DiscoveryRepository {
        val markedReadMatchIds = mutableListOf<String>()
        override val matches: StateFlow<List<MatchSummary>> = MutableStateFlow(emptyList())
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
        override suspend fun loadMatches(): AppResult<List<MatchSummary>> = AppResult.Success(emptyList())
        override fun clearMatches() = Unit
        override fun markMatchReadLocally(matchId: String) {
            markedReadMatchIds += matchId
        }
    }
}
