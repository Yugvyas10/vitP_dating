package com.example.vit_dating.domain.model

data class AuthSession(
    val userId: String,
    val email: String,
    val isLocalPreview: Boolean = false
)

sealed interface AuthState {
    data object Loading : AuthState
    data object Unauthenticated : AuthState
    data class Authenticated(val session: AuthSession) : AuthState
}
