package com.example.vit_dating.domain.validation

import com.example.vit_dating.core.common.AppResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ProfileInputValidatorTest {

    private fun fixedToday(year: Int, month: Int, day: Int): Calendar = Calendar.getInstance().apply {
        set(year, month - 1, day, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }

    @Test
    fun acceptsAdultBirthDateOn18thBirthday() {
        val result = ProfileInputValidator.validateBirthDate(
            day = 19,
            month = 12,
            year = 2008,
            today = fixedToday(2026, 12, 19)
        )
        assertTrue(result is AppResult.Success)
        assertEquals("2008-12-19", (result as AppResult.Success).data)
    }

    @Test
    fun rejectsUnder18ByOneDay() {
        val result = ProfileInputValidator.validateBirthDate(
            day = 20,
            month = 12,
            year = 2008,
            today = fixedToday(2026, 12, 19)
        )
        assertTrue(result is AppResult.Failure)
    }

    @Test
    fun rejectsInvalidCalendarDate() {
        val result = ProfileInputValidator.validateBirthDate(
            day = 31,
            month = 2,
            year = 2005,
            today = fixedToday(2026, 12, 19)
        )
        assertTrue(result is AppResult.Failure)
    }

    @Test
    fun trimsAndValidatesDisplayName() {
        val ok = ProfileInputValidator.validateDisplayName("  Aarav   Patil ")
        assertEquals("Aarav Patil", (ok as AppResult.Success).data)

        val tooShort = ProfileInputValidator.validateDisplayName("A")
        assertTrue(tooShort is AppResult.Failure)
    }

    @Test
    fun enforcesInterestsMinAndMaxBounds() {
        assertTrue(ProfileInputValidator.validateInterests(listOf("coffee")) is AppResult.Failure)
        assertTrue(ProfileInputValidator.validateInterests(listOf("coffee", "f1")) is AppResult.Success)
        assertTrue(ProfileInputValidator.validateInterests((1..9).map { "i$it" }) is AppResult.Failure)
    }

    @Test
    fun enforcesSixDigitOtp() {
        assertTrue(ProfileInputValidator.validateOtpCode("12345") is AppResult.Failure)
        assertTrue(ProfileInputValidator.validateOtpCode("12a456") is AppResult.Failure)
        assertEquals("123456", (ProfileInputValidator.validateOtpCode("123456") as AppResult.Success).data)
    }

    @Test
    fun validatesPreferredGendersBranchAndPhotoCount() {
        assertTrue(ProfileInputValidator.validatePreferredGenders(emptySet()) is AppResult.Failure)
        assertTrue(
            ProfileInputValidator.validatePreferredGenders(setOf(com.example.vit_dating.domain.model.Gender.WOMAN))
                is AppResult.Success
        )
        assertTrue(ProfileInputValidator.validateBranch(" ") is AppResult.Failure)
        assertTrue(ProfileInputValidator.validateBranch("Computer Engineering") is AppResult.Success)
        assertTrue(ProfileInputValidator.validatePhotoCount(1) is AppResult.Failure)
        assertTrue(ProfileInputValidator.validatePhotoCount(2) is AppResult.Success)
        assertTrue(ProfileInputValidator.validatePhotoCount(6) is AppResult.Success)
        assertTrue(ProfileInputValidator.validatePhotoCount(7) is AppResult.Failure)
    }
}
