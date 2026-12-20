package com.example.vit_dating.data.repository

import com.example.vit_dating.core.auth.AuthDeepLinkParser
import com.example.vit_dating.core.auth.AuthDeepLinkResult
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.core.config.AppConfig
import com.example.vit_dating.core.security.SafeLogger
import com.example.vit_dating.domain.model.AuthSession
import com.example.vit_dating.domain.model.AuthState
import com.example.vit_dating.domain.repository.AuthRepository
import com.example.vit_dating.domain.validation.ProfileInputValidator
import com.example.vit_dating.domain.validation.VitEmailValidator
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

class SupabaseAuthRepository(
    private val client: SupabaseClient,
    private val appConfig: AppConfig,
    scope: CoroutineScope
) : AuthRepository {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        scope.launch {
            client.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val user = status.session.user
                        val email = user?.email.orEmpty()
                        if (user != null && VitEmailValidator.isValid(email)) {
                            _authState.value = AuthState.Authenticated(
                                AuthSession(userId = user.id, email = email, isLocalPreview = false)
                            )
                        } else {
                            // Defense in depth: revoke any unexpected non-@vit.edu session.
                            SafeLogger.w(TAG, "Rejected session outside @vit.edu domain; signing out.")
                            _authState.value = AuthState.Unauthenticated
                            runCatching { client.auth.signOut() }
                        }
                    }
                    is SessionStatus.Initializing -> {
                        _authState.value = AuthState.Loading
                    }
                    else -> {
                        _authState.value = AuthState.Unauthenticated
                    }
                }
            }
        }
    }

    override suspend fun sendVitEmailOtp(email: String): AppResult<Unit> {
        val validEmail = when (val result = VitEmailValidator.validate(email)) {
            is AppResult.Success -> result.data
            is AppResult.Failure -> return result
        }
        return runCatching {
            client.auth.signInWith(
                provider = OTP,
                redirectUrl = appConfig.authRedirectUrl
            ) {
                this.email = validEmail
                createUser = true
            }
            AppResult.Success(Unit)
        }.getOrElse { error ->
            SafeLogger.w(TAG, "OTP send failed: ${error::class.simpleName}")
            AppResult.Failure(mapAuthError(error, isVerification = false))
        }
    }

    override suspend fun verifyEmailOtp(email: String, code: String): AppResult<Unit> {
        val validEmail = when (val result = VitEmailValidator.validate(email)) {
            is AppResult.Success -> result.data
            is AppResult.Failure -> return result
        }
        val validCode = when (val result = ProfileInputValidator.validateOtpCode(code)) {
            is AppResult.Success -> result.data
            is AppResult.Failure -> return result
        }
        return runCatching {
            client.auth.verifyEmailOtp(
                type = OtpType.Email.EMAIL,
                email = validEmail,
                token = validCode
            )
            AppResult.Success(Unit)
        }.getOrElse { error ->
            SafeLogger.w(TAG, "OTP verification failed: ${error::class.simpleName}")
            AppResult.Failure(mapAuthError(error, isVerification = true))
        }
    }

    override suspend fun handleAuthDeepLink(uriString: String): AppResult<Boolean> {
        return when (
            val parsed = AuthDeepLinkParser.parse(
                uriString = uriString,
                expectedScheme = appConfig.authRedirectScheme,
                expectedHost = appConfig.authRedirectHost
            )
        ) {
            AuthDeepLinkResult.Ignored -> AppResult.Success(false)
            is AuthDeepLinkResult.AuthError -> AppResult.Failure(UiError.Unauthorized(parsed.message))
            is AuthDeepLinkResult.PkceCode -> runCatching {
                client.auth.exchangeCodeForSession(parsed.code)
                AppResult.Success(true)
            }.getOrElse { error ->
                SafeLogger.w(TAG, "Auth deep-link exchange failed: ${error::class.simpleName}")
                AppResult.Failure(UiError.Unauthorized("Sign-in link is invalid or expired. Request a new one."))
            }
        }
    }

    override suspend fun signOut(): AppResult<Unit> = runCatching {
        client.auth.signOut()
        AppResult.Success(Unit)
    }.getOrElse { error ->
        SafeLogger.w(TAG, "Sign out failed: ${error::class.simpleName}")
        AppResult.Failure(UiError.Server("Could not sign out right now."))
    }

    private fun mapAuthError(error: Throwable, isVerification: Boolean): UiError {
        if (error is IOException) {
            return UiError.Network("Check your internet connection and try again.")
        }
        val msg = error.message.orEmpty().lowercase()
        return when {
            msg.contains("rate limit") || msg.contains("security purposes") || msg.contains("429") ->
                UiError.RateLimited("Please wait a minute before requesting another code.")
            msg.contains("vit.edu") || msg.contains("22023") ->
                UiError.Validation("Only Vishwakarma Institute of Technology, Pune (@vit.edu) emails are allowed.")
            isVerification ->
                UiError.Unauthorized("Invalid or expired verification code.")
            else ->
                UiError.Server("Could not send verification code. Please try again.")
        }
    }

    private companion object {
        const val TAG = "SupabaseAuthRepo"
    }
}
