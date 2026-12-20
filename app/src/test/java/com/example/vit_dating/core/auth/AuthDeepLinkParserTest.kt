package com.example.vit_dating.core.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthDeepLinkParserTest {

    @Test
    fun extractsPkceCodeFromValidCallback() {
        val result = AuthDeepLinkParser.parse("vitdating://auth-callback?code=abc-123-xyz")
        assertEquals(AuthDeepLinkResult.PkceCode("abc-123-xyz"), result)
    }

    @Test
    fun rejectsMismatchedSchemeOrHost() {
        assertEquals(
            AuthDeepLinkResult.Ignored,
            AuthDeepLinkParser.parse("https://evil.example/auth-callback?code=abc")
        )
        assertEquals(
            AuthDeepLinkResult.Ignored,
            AuthDeepLinkParser.parse("vitdating://other-host?code=abc")
        )
    }

    @Test
    fun mapsExpiredAndDeniedErrorParams() {
        val expired = AuthDeepLinkParser.parse(
            "vitdating://auth-callback?error=access_denied&error_code=otp_expired"
        )
        assertTrue(expired is AuthDeepLinkResult.AuthError)
        assertTrue((expired as AuthDeepLinkResult.AuthError).message.contains("expired", ignoreCase = true))

        val fragmentError = AuthDeepLinkParser.parse(
            "vitdating://auth-callback#error=unauthorized_client&error_code=access_denied"
        )
        assertTrue(fragmentError is AuthDeepLinkResult.AuthError)
        assertTrue((fragmentError as AuthDeepLinkResult.AuthError).message.contains("@vit.edu"))
    }

    @Test
    fun ignoresEmptyOrMissingCodeCallbacks() {
        assertEquals(AuthDeepLinkResult.Ignored, AuthDeepLinkParser.parse(null))
        assertEquals(AuthDeepLinkResult.Ignored, AuthDeepLinkParser.parse(""))
        assertEquals(AuthDeepLinkResult.Ignored, AuthDeepLinkParser.parse("vitdating://auth-callback"))
    }
}
