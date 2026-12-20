package com.example.vit_dating.domain.validation

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError

object MessageValidator {
    const val MAX_MESSAGE_LENGTH = 2000

    fun validate(raw: String): AppResult<String> {
        val cleaned = raw.replace("\u0000", "").trim()
        return when {
            cleaned.isEmpty() -> AppResult.Failure(UiError.Validation("Message cannot be empty."))
            cleaned.length > MAX_MESSAGE_LENGTH ->
                AppResult.Failure(UiError.Validation("Message must be $MAX_MESSAGE_LENGTH characters or fewer."))
            else -> AppResult.Success(cleaned)
        }
    }
}
