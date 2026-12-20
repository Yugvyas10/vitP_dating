package com.example.vit_dating.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.domain.repository.AuthRepository
import com.example.vit_dating.domain.validation.ProfileInputValidator
import com.example.vit_dating.domain.validation.VitEmailValidator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val email: String = "",
    val emailError: String? = null,
    val otpCode: String = "",
    val otpError: String? = null,
    val isSendingOtp: Boolean = false,
    val isVerifyingOtp: Boolean = false,
    val resendCooldownSeconds: Int = 0,
    val bannerError: String? = null,
    val otpSentToEmail: String? = null,
    val isVerified: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var cooldownJob: Job? = null

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, bannerError = null) }
    }

    fun onOtpChanged(value: String) {
        val digits = value.filter(Char::isDigit).take(6)
        _uiState.update { it.copy(otpCode = digits, otpError = null, bannerError = null) }
    }

    fun consumeOtpNavigation() {
        _uiState.update { it.copy(otpSentToEmail = null) }
    }

    fun consumeVerifiedNavigation() {
        _uiState.update { it.copy(isVerified = false) }
    }

    fun onExternalAuthError(message: String) {
        _uiState.update {
            it.copy(isSendingOtp = false, isVerifyingOtp = false, bannerError = message)
        }
    }

    fun sendOtp() {
        val currentEmail = _uiState.value.email
        val validEmail = when (val validation = VitEmailValidator.validate(currentEmail)) {
            is AppResult.Success -> validation.data
            is AppResult.Failure -> {
                _uiState.update { it.copy(emailError = validation.error.message) }
                return
            }
        }
        if (_uiState.value.isSendingOtp) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingOtp = true, emailError = null, bannerError = null) }
            when (val result = authRepository.sendVitEmailOtp(validEmail)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSendingOtp = false,
                            email = validEmail,
                            otpCode = "",
                            otpSentToEmail = validEmail
                        )
                    }
                    startResendCooldown()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSendingOtp = false, bannerError = result.error.message)
                    }
                }
            }
        }
    }

    fun resendOtp(email: String) {
        if (_uiState.value.resendCooldownSeconds > 0 || _uiState.value.isSendingOtp) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingOtp = true, bannerError = null, otpError = null) }
            when (val result = authRepository.sendVitEmailOtp(email)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSendingOtp = false) }
                    startResendCooldown()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSendingOtp = false, bannerError = result.error.message)
                    }
                }
            }
        }
    }

    fun verifyOtp(email: String) {
        val validCode = when (val validation = ProfileInputValidator.validateOtpCode(_uiState.value.otpCode)) {
            is AppResult.Success -> validation.data
            is AppResult.Failure -> {
                _uiState.update { it.copy(otpError = validation.error.message) }
                return
            }
        }
        if (_uiState.value.isVerifyingOtp) return

        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingOtp = true, otpError = null, bannerError = null) }
            when (val result = authRepository.verifyEmailOtp(email, validCode)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isVerifyingOtp = false, isVerified = true) }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isVerifyingOtp = false, otpError = result.error.message)
                    }
                }
            }
        }
    }

    private fun startResendCooldown(seconds: Int = RESEND_COOLDOWN_SECONDS) {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (remaining in seconds downTo 0) {
                _uiState.update { it.copy(resendCooldownSeconds = remaining) }
                if (remaining > 0) delay(1_000L)
            }
        }
    }

    companion object {
        const val RESEND_COOLDOWN_SECONDS = 60

        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AuthViewModel(authRepository) as T
            }
    }
}
