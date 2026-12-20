package com.example.vit_dating.core.notifications

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.AuthSession
import com.example.vit_dating.domain.model.AuthState
import com.example.vit_dating.domain.model.ChatMessage
import com.example.vit_dating.domain.repository.ChatRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FcmTokenSyncManagerTest {

    private val validTokenA = "fcm_token_alpha_1234567890_valid"
    private val validTokenB = "fcm_token_bravo_1234567890_valid"

    @Test
    fun rejectsBlankOrShortTokens() {
        assertNull(FcmTokenSyncManager.normalizeAndValidateToken(""))
        assertNull(FcmTokenSyncManager.normalizeAndValidateToken("   "))
        assertNull(FcmTokenSyncManager.normalizeAndValidateToken("too_short"))
        assertNull(FcmTokenSyncManager.normalizeAndValidateToken("a".repeat(513)))
        assertEquals(validTokenA, FcmTokenSyncManager.normalizeAndValidateToken("  $validTokenA  "))
    }

    @Test
    fun unauthenticatedTokenIsQueuedAndSyncedAfterSignIn() = runTest(UnconfinedTestDispatcher()) {
        val authFlow = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
        val repo = RecordingChatRepository()
        val manager = FcmTokenSyncManager(
            isFirebaseConfigured = true,
            authState = authFlow,
            chatRepository = repo,
            scope = backgroundScope,
            tokenFetcher = { null }
        )

        manager.start()
        manager.onNewToken(validTokenA)
        advanceUntilIdle()

        assertTrue(repo.registeredTokens.isEmpty())

        authFlow.value = AuthState.Authenticated(AuthSession("user-1", "aarav@vit.edu"))
        advanceUntilIdle()

        assertEquals(listOf(validTokenA), repo.registeredTokens)
    }

    @Test
    fun tokenRefreshUpdatesAuthenticatedUserAndDeduplicatesIdenticalSync() = runTest {
        val authFlow = MutableStateFlow<AuthState>(
            AuthState.Authenticated(AuthSession("user-1", "aarav@vit.edu"))
        )
        val repo = RecordingChatRepository()
        val manager = FcmTokenSyncManager(
            isFirebaseConfigured = true,
            authState = authFlow,
            chatRepository = repo,
            scope = backgroundScope,
            tokenFetcher = { validTokenA }
        )

        manager.start()
        advanceUntilIdle()
        manager.syncCurrentTokenIfPossible()
        advanceUntilIdle()
        manager.onNewToken(validTokenB)
        advanceUntilIdle()

        assertEquals(listOf(validTokenA, validTokenB), repo.registeredTokens)
    }

    @Test
    fun failedSyncRemainsPendingForRetryOnNextAttempt() = runTest {
        val authFlow = MutableStateFlow<AuthState>(
            AuthState.Authenticated(AuthSession("user-1", "aarav@vit.edu"))
        )
        val repo = RecordingChatRepository(failNextRegister = true)
        val manager = FcmTokenSyncManager(
            isFirebaseConfigured = true,
            authState = authFlow,
            chatRepository = repo,
            scope = backgroundScope,
            tokenFetcher = { validTokenA }
        )

        manager.syncCurrentTokenIfPossible()
        assertEquals(0, repo.registeredTokens.size)

        repo.failNextRegister = false
        manager.syncCurrentTokenIfPossible()
        assertEquals(listOf(validTokenA), repo.registeredTokens)
    }

    @Test
    fun signOutUnregistersActiveTokenWhileAuthenticated() = runTest {
        val authFlow = MutableStateFlow<AuthState>(
            AuthState.Authenticated(AuthSession("user-1", "aarav@vit.edu"))
        )
        val repo = RecordingChatRepository()
        val manager = FcmTokenSyncManager(
            isFirebaseConfigured = true,
            authState = authFlow,
            chatRepository = repo,
            scope = backgroundScope,
            tokenFetcher = { validTokenA }
        )

        manager.start()
        advanceUntilIdle()
        manager.unregisterOnSignOut()

        assertEquals(listOf(validTokenA), repo.unregisteredTokens)
    }

    @Test
    fun skipsSyncWhenNotificationsDisabledOrFirebaseUnconfigured() = runTest {
        val authFlow = MutableStateFlow<AuthState>(
            AuthState.Authenticated(AuthSession("user-1", "aarav@vit.edu"))
        )
        val repoDisabled = RecordingChatRepository()
        val disabledManager = FcmTokenSyncManager(
            isFirebaseConfigured = true,
            authState = authFlow,
            chatRepository = repoDisabled,
            scope = backgroundScope,
            tokenFetcher = { validTokenA },
            notificationsEnabledProvider = { false }
        )
        disabledManager.syncCurrentTokenIfPossible()
        assertTrue(repoDisabled.registeredTokens.isEmpty())

        val repoNoFirebase = RecordingChatRepository()
        val noFirebaseManager = FcmTokenSyncManager(
            isFirebaseConfigured = false,
            authState = authFlow,
            chatRepository = repoNoFirebase,
            scope = backgroundScope,
            tokenFetcher = { validTokenA }
        )
        noFirebaseManager.onNewToken(validTokenA)
        noFirebaseManager.syncCurrentTokenIfPossible()
        assertTrue(repoNoFirebase.registeredTokens.isEmpty())
    }

    private class RecordingChatRepository(
        var failNextRegister: Boolean = false
    ) : ChatRepository {
        val registeredTokens = mutableListOf<String>()
        val unregisteredTokens = mutableListOf<String>()

        override fun observeMessages(matchId: String): Flow<List<ChatMessage>> = flowOf(emptyList())
        override suspend fun loadMessages(matchId: String): AppResult<List<ChatMessage>> = AppResult.Success(emptyList())
        override suspend fun sendMessage(matchId: String, body: String): AppResult<ChatMessage> =
            AppResult.Failure(UiError.Server("Not used"))
        override suspend fun markRead(matchId: String): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun registerFcmToken(token: String): AppResult<Unit> {
            if (failNextRegister) return AppResult.Failure(UiError.Network("Temporary failure"))
            registeredTokens += token
            return AppResult.Success(Unit)
        }

        override suspend fun unregisterFcmToken(token: String): AppResult<Unit> {
            unregisteredTokens += token
            return AppResult.Success(Unit)
        }
    }
}
