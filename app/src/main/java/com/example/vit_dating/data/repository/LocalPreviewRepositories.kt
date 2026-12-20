package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.domain.model.AuthSession
import com.example.vit_dating.domain.model.AuthState
import com.example.vit_dating.domain.model.ProfilePhoto
import com.example.vit_dating.domain.model.UserProfile
import com.example.vit_dating.domain.repository.AuthRepository
import com.example.vit_dating.domain.repository.ProfileRepository
import com.example.vit_dating.domain.validation.ProfileInputValidator
import com.example.vit_dating.domain.validation.VitEmailValidator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Debug-only local preview authentication repository.
 * NEVER wired in release builds (see [com.example.vit_dating.core.config.AppConfig.dataSourceMode]).
 */
class LocalPreviewAuthRepository : AuthRepository {
    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    override suspend fun sendVitEmailOtp(email: String): AppResult<Unit> {
        val valid = when (val result = VitEmailValidator.validate(email)) {
            is AppResult.Success -> result.data
            is AppResult.Failure -> return result
        }
        delay(350)
        return if (valid.isNotEmpty()) AppResult.Success(Unit) else AppResult.Success(Unit)
    }

    override suspend fun verifyEmailOtp(email: String, code: String): AppResult<Unit> {
        val validEmail = when (val result = VitEmailValidator.validate(email)) {
            is AppResult.Success -> result.data
            is AppResult.Failure -> return result
        }
        when (val codeResult = ProfileInputValidator.validateOtpCode(code)) {
            is AppResult.Success -> Unit
            is AppResult.Failure -> return codeResult
        }
        delay(350)
        _authState.value = AuthState.Authenticated(
            AuthSession(
                userId = "preview-user-local",
                email = validEmail,
                isLocalPreview = true
            )
        )
        return AppResult.Success(Unit)
    }

    override suspend fun handleAuthDeepLink(uriString: String): AppResult<Boolean> =
        AppResult.Success(false)

    override suspend fun signOut(): AppResult<Unit> {
        _authState.value = AuthState.Unauthenticated
        return AppResult.Success(Unit)
    }
}

/**
 * Debug-only local preview profile repository.
 * Keeps onboarding profile state in memory while backend credentials are absent.
 */
class LocalPreviewProfileRepository : ProfileRepository {
    private val _currentProfile = MutableStateFlow<UserProfile?>(null)
    override val currentProfile: Flow<UserProfile?> = _currentProfile.asStateFlow()

    override suspend fun fetchMyProfile(userId: String): AppResult<UserProfile?> =
        AppResult.Success(_currentProfile.value)

    override suspend fun saveProfile(profile: UserProfile): AppResult<UserProfile> {
        delay(250)
        _currentProfile.value = profile
        return AppResult.Success(profile)
    }

    override suspend fun uploadProfilePhoto(
        userId: String,
        localUriString: String,
        sortOrder: Int
    ): AppResult<ProfilePhoto> {
        delay(200)
        return AppResult.Success(
            ProfilePhoto(
                id = UUID.randomUUID().toString(),
                uriOrPath = localUriString,
                sortOrder = sortOrder,
                isRemote = false
            )
        )
    }
}
