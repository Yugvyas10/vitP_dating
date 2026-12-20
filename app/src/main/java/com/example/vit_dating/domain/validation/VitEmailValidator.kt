package com.example.vit_dating.domain.validation

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError

/**
 * Strict email validation for Vishwakarma Institute of Technology, Pune.
 * Only exact `@vit.edu` domain addresses are accepted.
 * Server-side enforcement in Supabase Auth triggers/Edge Functions mirrors this rule.
 */
object VitEmailValidator {
    const val ALLOWED_DOMAIN = "vit.edu"

    private val EMAIL_REGEX = Regex(
        pattern = "^[a-z0-9](?:[a-z0-9._+-]{0,62}[a-z0-9])?@vit\\.edu$"
    )

    fun normalize(raw: String): String = raw.trim().lowercase()

    fun validate(raw: String): AppResult<String> {
        val normalized = normalize(raw)
        if (normalized.isEmpty()) {
            return AppResult.Failure(UiError.Validation("Enter your @vit.edu college email."))
        }
        if (normalized.contains(" ")) {
            return AppResult.Failure(UiError.Validation("Email address cannot contain spaces."))
        }
        if (normalized.contains("..")) {
            return AppResult.Failure(UiError.Validation("Enter a valid @vit.edu email address."))
        }
        val atIndex = normalized.indexOf('@')
        if (atIndex <= 0 || atIndex != normalized.lastIndexOf('@')) {
            return AppResult.Failure(UiError.Validation("Enter a valid email address."))
        }
        val domain = normalized.substring(atIndex + 1)
        if (domain != ALLOWED_DOMAIN) {
            return AppResult.Failure(
                UiError.Validation("Only Vishwakarma Institute of Technology, Pune (@vit.edu) emails are allowed.")
            )
        }
        if (!EMAIL_REGEX.matches(normalized)) {
            return AppResult.Failure(UiError.Validation("Enter a valid @vit.edu email address."))
        }
        return AppResult.Success(normalized)
    }

    fun isValid(raw: String): Boolean = validate(raw) is AppResult.Success
}
