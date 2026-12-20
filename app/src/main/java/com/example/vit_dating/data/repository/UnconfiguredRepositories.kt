package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.AuthState
import com.example.vit_dating.domain.model.ProfilePhoto
import com.example.vit_dating.domain.model.UserProfile
import com.example.vit_dating.domain.repository.AuthRepository
import com.example.vit_dating.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Fail-closed repositories used in release builds when Supabase credentials are missing.
 */
class UnconfiguredAuthRepository : AuthRepository {
    override val authState: StateFlow<AuthState> =
        MutableStateFlow<AuthState>(AuthState.Unauthenticated).asStateFlow()

    override suspend fun sendVitEmailOtp(email: String): AppResult<Unit> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun verifyEmailOtp(email: String, code: String): AppResult<Unit> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun handleAuthDeepLink(uriString: String): AppResult<Boolean> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun signOut(): AppResult<Unit> =
        AppResult.Failure(UiError.BackendNotConfigured())
}

class UnconfiguredProfileRepository : ProfileRepository {
    override val currentProfile: Flow<UserProfile?> =
        MutableStateFlow<UserProfile?>(null).asStateFlow()

    override suspend fun fetchMyProfile(userId: String): AppResult<UserProfile?> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun saveProfile(profile: UserProfile): AppResult<UserProfile> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun uploadProfilePhoto(
        userId: String,
        localUriString: String,
        sortOrder: Int
    ): AppResult<ProfilePhoto> =
        AppResult.Failure(UiError.BackendNotConfigured())
}
