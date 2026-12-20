package com.example.vit_dating.domain.validation

import com.example.vit_dating.core.common.AppResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VitEmailValidatorTest {

    @Test
    fun acceptsValidVitPuneEmail() {
        val result = VitEmailValidator.validate("  Aarav.Patil23@VIT.EDU  ")
        assertTrue(result is AppResult.Success)
        assertEquals("aarav.patil23@vit.edu", (result as AppResult.Success).data)
    }

    @Test
    fun acceptsSingleCharacterLocalPart() {
        assertTrue(VitEmailValidator.isValid("a@vit.edu"))
    }

    @Test
    fun rejectsOtherCollegeAndPersonalDomains() {
        val rejected = listOf(
            "student@vitstudent.ac.in",
            "student@vit.ac.in",
            "student@vitbhopal.ac.in",
            "student@vitap.ac.in",
            "student@gmail.com",
            "student@sub.vit.edu",
            "student@vit.edu.evil.com",
            "student@myvit.edu"
        )
        rejected.forEach { email ->
            assertFalse("Expected rejection for $email", VitEmailValidator.isValid(email))
        }
    }

    @Test
    fun rejectsMalformedAddresses() {
        val malformed = listOf(
            "",
            "   ",
            "@vit.edu",
            "aarav..patil@vit.edu",
            ".aarav@vit.edu",
            "aarav.@vit.edu",
            "aarav patil@vit.edu",
            "aarav@@vit.edu",
            "aarav@vit.edu@vit.edu"
        )
        malformed.forEach { email ->
            assertFalse("Expected rejection for '$email'", VitEmailValidator.isValid(email))
        }
    }
}
