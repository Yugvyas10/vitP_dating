package com.example.vit_dating.domain.validation

import com.example.vit_dating.core.common.AppResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageValidatorTest {

    @Test
    fun rejectsBlankMessage() {
        assertTrue(MessageValidator.validate("   \n\t  ") is AppResult.Failure)
    }

    @Test
    fun trimsValidMessageAndStripsNullBytes() {
        val result = MessageValidator.validate("  Hey\u0000 there!  ")
        assertTrue(result is AppResult.Success)
        assertEquals("Hey there!", (result as AppResult.Success).data)
    }

    @Test
    fun rejectsOverlongMessage() {
        val tooLong = "a".repeat(MessageValidator.MAX_MESSAGE_LENGTH + 1)
        assertTrue(MessageValidator.validate(tooLong) is AppResult.Failure)
    }
}
