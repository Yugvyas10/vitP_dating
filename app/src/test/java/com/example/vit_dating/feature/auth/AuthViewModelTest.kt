package com.example.vit_dating.feature.auth

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.data.repository.UnconfiguredAuthRepository
import com.example.vit_dating.domain.model.AuthState
import com.example.vit_dating.domain.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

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
    fun rejectsNonVitPuneEmailWithoutCallingRepository() = runTest {
        val fakeRepo = FakeAuthRepository()
        val viewModel = AuthViewModel(fakeRepo)

        viewModel.onEmailChanged("student@vitstudent.ac.in")
        viewModel.sendOtp()
        advanceUntilIdle()

        assertEquals(0, fakeRepo.sendCalls)
        assertNotNull(viewModel.uiState.value.emailError)
    }

    @Test
    fun validVitEmailSendsOtpAndSetsNavigationTarget() = runTest {
        val fakeRepo = FakeAuthRepository()
        val viewModel = AuthViewModel(fakeRepo)

        viewModel.onEmailChanged("Aarav.Patil@VIT.EDU")
        viewModel.sendOtp()
        runCurrent()

        assertEquals(1, fakeRepo.sendCalls)
        assertEquals("aarav.patil@vit.edu", fakeRepo.lastEmail)
        assertEquals("aarav.patil@vit.edu", viewModel.uiState.value.otpSentToEmail)
        assertEquals(AuthViewModel.RESEND_COOLDOWN_SECONDS, viewModel.uiState.value.resendCooldownSeconds)
    }

    @Test
    fun unconfiguredRepositoryFailsClosedWithBannerError() = runTest {
        val viewModel = AuthViewModel(UnconfiguredAuthRepository())

        viewModel.onEmailChanged("aarav@vit.edu")
        viewModel.sendOtp()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.otpSentToEmail)
        assertTrue(viewModel.uiState.value.bannerError?.contains("not configured", ignoreCase = true) == true)
    }

    @Test
    fun invalidOtpResponseSurfacesError() = runTest {
        val fakeRepo = FakeAuthRepository(verifyResult = AppResult.Failure(UiError.Unauthorized("Bad code")))
        val viewModel = AuthViewModel(fakeRepo)

        viewModel.onOtpChanged("123456")
        viewModel.verifyOtp("aarav@vit.edu")
        advanceUntilIdle()

        assertEquals("Bad code", viewModel.uiState.value.otpError)
        assertEquals(false, viewModel.uiState.value.isVerified)
    }

    private class FakeAuthRepository(
        private val sendResult: AppResult<Unit> = AppResult.Success(Unit),
        private val verifyResult: AppResult<Unit> = AppResult.Success(Unit)
    ) : AuthRepository {
        var sendCalls = 0
        var lastEmail: String? = null
        override val authState: StateFlow<AuthState> = MutableStateFlow(AuthState.Unauthenticated)

        override suspend fun sendVitEmailOtp(email: String): AppResult<Unit> {
            sendCalls++
            lastEmail = email
            return sendResult
        }

        override suspend fun verifyEmailOtp(email: String, code: String): AppResult<Unit> = verifyResult
        override suspend fun handleAuthDeepLink(uriString: String): AppResult<Boolean> = AppResult.Success(false)
        override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)
    }
}
