package com.example.vit_dating.core.notifications

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.security.SafeLogger
import com.example.vit_dating.domain.model.AuthState
import com.example.vit_dating.domain.repository.ChatRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

/**
 * Coordinates FCM token retrieval, refresh, sign-in retry, and logout cleanup
 * without logging or exposing raw FCM tokens.
 */
class FcmTokenSyncManager(
    private val isFirebaseConfigured: Boolean,
    private val authState: StateFlow<AuthState>,
    private val chatRepository: ChatRepository,
    private val scope: CoroutineScope,
    private val tokenFetcher: suspend () -> String? = ::fetchFirebaseTokenSafely,
    private val notificationsEnabledProvider: suspend () -> Boolean = { true }
) {
    private val mutex = Mutex()
    private var observerJob: Job? = null

    @Volatile
    private var pendingOrCurrentToken: String? = null

    @Volatile
    private var lastSyncedPair: Pair<String, String>? = null

    fun start() {
        if (!isFirebaseConfigured || observerJob != null) return
        observerJob = scope.launch {
            authState.collect { state ->
                when (state) {
                    is AuthState.Authenticated -> {
                        syncTokenForAuthenticatedUser(state.session.userId)
                    }
                    AuthState.Unauthenticated -> {
                        mutex.withLock {
                            lastSyncedPair = null
                        }
                    }
                    AuthState.Loading -> Unit
                }
            }
        }
    }

    suspend fun onNewToken(rawToken: String) {
        if (!isFirebaseConfigured) return
        val token = normalizeAndValidateToken(rawToken) ?: return

        mutex.withLock {
            pendingOrCurrentToken = token
        }

        val currentUser = (authState.value as? AuthState.Authenticated)?.session?.userId ?: run {
            SafeLogger.d(TAG, "FCM token received before sign-in; queued for sync.")
            return
        }
        syncTokenForAuthenticatedUser(currentUser, explicitToken = token)
    }

    suspend fun syncCurrentTokenIfPossible() {
        if (!isFirebaseConfigured) return
        val currentUser = (authState.value as? AuthState.Authenticated)?.session?.userId ?: return
        syncTokenForAuthenticatedUser(currentUser)
    }

    /**
     * Deletes the device token from Supabase while the session is still authenticated.
     * Call before `authRepository.signOut()`.
     */
    suspend fun unregisterOnSignOut() {
        if (!isFirebaseConfigured) return
        if (authState.value !is AuthState.Authenticated) {
            mutex.withLock {
                lastSyncedPair = null
            }
            return
        }

        val tokenToRemove = mutex.withLock {
            pendingOrCurrentToken ?: lastSyncedPair?.second
        } ?: tokenFetcher()?.let(::normalizeAndValidateToken)

        if (tokenToRemove != null) {
            when (chatRepository.unregisterFcmToken(tokenToRemove)) {
                is AppResult.Success -> SafeLogger.d(TAG, "FCM token removed on sign-out.")
                is AppResult.Failure -> SafeLogger.w(TAG, "Could not remove FCM token on sign-out.")
            }
        }

        mutex.withLock {
            lastSyncedPair = null
        }
    }

    private suspend fun syncTokenForAuthenticatedUser(
        userId: String,
        explicitToken: String? = null
    ) {
        if (!notificationsEnabledProvider()) {
            SafeLogger.d(TAG, "Notifications disabled in preferences; skipping FCM sync.")
            return
        }

        val token = explicitToken?.let(::normalizeAndValidateToken)
            ?: mutex.withLock { pendingOrCurrentToken }
            ?: tokenFetcher()?.let(::normalizeAndValidateToken)
            ?: run {
                SafeLogger.w(TAG, "FCM token unavailable; will retry on next refresh or sign-in.")
                return
            }

        mutex.withLock {
            pendingOrCurrentToken = token
            if (lastSyncedPair == (userId to token)) {
                return
            }
        }

        when (chatRepository.registerFcmToken(token)) {
            is AppResult.Success -> {
                mutex.withLock {
                    lastSyncedPair = userId to token
                }
                SafeLogger.d(TAG, "FCM token synchronized with Supabase.")
            }
            is AppResult.Failure -> {
                // Keep pendingOrCurrentToken set so sync retries cleanly on next sign-in or refresh.
                SafeLogger.w(TAG, "FCM token sync failed; kept pending for retry.")
            }
        }
    }

    companion object {
        private const val TAG = "FcmTokenSync"
        const val MIN_TOKEN_LENGTH = 20
        const val MAX_TOKEN_LENGTH = 512

        fun normalizeAndValidateToken(raw: String): String? {
            val cleaned = raw.trim()
            return if (cleaned.length in MIN_TOKEN_LENGTH..MAX_TOKEN_LENGTH) cleaned else null
        }

        private suspend fun fetchFirebaseTokenSafely(): String? = suspendCancellableCoroutine { cont ->
            runCatching {
                FirebaseMessaging.getInstance().token
                    .addOnCompleteListener { task ->
                        if (cont.isActive) {
                            cont.resume(if (task.isSuccessful) task.result else null)
                        }
                    }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }
}
