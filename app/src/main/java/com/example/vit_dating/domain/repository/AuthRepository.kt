package com.example.vit_dating.domain.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.domain.model.AuthState
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val authState: StateFlow<AuthState>

    suspend fun sendVitEmailOtp(email: String): AppResult<Unit>

    suspend fun verifyEmailOtp(email: String, code: String): AppResult<Unit>

    suspend fun handleAuthDeepLink(uriString: String): AppResult<Boolean>

    suspend fun signOut(): AppResult<Unit>
}
