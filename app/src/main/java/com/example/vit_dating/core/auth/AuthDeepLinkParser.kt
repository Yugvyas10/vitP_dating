package com.example.vit_dating.core.auth

import java.net.URI
import java.net.URLDecoder

sealed interface AuthDeepLinkResult {
    data object Ignored : AuthDeepLinkResult
    data class PkceCode(val code: String) : AuthDeepLinkResult
    data class AuthError(val message: String) : AuthDeepLinkResult
}

/**
 * Pure Kotlin parser for `vitdating://auth-callback` Supabase Auth redirects.
 * Keeps auth deep-link validation independent of Android framework classes for unit testing.
 */
object AuthDeepLinkParser {
    fun parse(
        uriString: String?,
        expectedScheme: String = "vitdating",
        expectedHost: String = "auth-callback"
    ): AuthDeepLinkResult {
        if (uriString.isNullOrBlank()) return AuthDeepLinkResult.Ignored

        val uri = runCatching { URI(uriString.trim()) }.getOrNull() ?: return AuthDeepLinkResult.Ignored
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()
        if (scheme != expectedScheme.lowercase() || host != expectedHost.lowercase()) {
            return AuthDeepLinkResult.Ignored
        }

        val params = parseKeyValues(uri.rawQuery) + parseKeyValues(uri.rawFragment)
        val error = params["error"]
        if (!error.isNullOrBlank()) {
            val friendly = when (params["error_code"]?.lowercase()) {
                "otp_expired" -> "This sign-in link has expired. Request a new code."
                "access_denied" -> "Sign-in was denied. Make sure you use your @vit.edu email."
                else -> "Could not complete email sign-in. Please try again."
            }
            return AuthDeepLinkResult.AuthError(friendly)
        }

        val code = params["code"]?.trim().orEmpty()
        return if (code.isNotEmpty()) {
            AuthDeepLinkResult.PkceCode(code)
        } else {
            AuthDeepLinkResult.Ignored
        }
    }

    private fun parseKeyValues(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val key = decode(pair.substring(0, idx)).lowercase()
                val value = decode(pair.substring(idx + 1))
                key to value
            }
            .toMap()
    }

    private fun decode(value: String): String =
        runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
}
