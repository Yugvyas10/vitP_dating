package com.example.vit_dating.core.media

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.AuthSession
import com.example.vit_dating.domain.model.AuthState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfilePhotoUrlResolverTest {

    @Test
    fun resolvesAndCachesPrivateStoragePathWithoutDuplicateCalls() = runTest {
        var calls = 0
        val nowMs = 1_000_000L
        val resolver = CachedSignedPhotoUrlResolver(
            signedUrlProvider = { path, ttl ->
                calls += 1
                AppResult.Success("https://signed.example/$path?ttl=$ttl&n=$calls")
            },
            signedUrlTtlSeconds = 600,
            refreshMarginSeconds = 60,
            nowEpochMs = { nowMs }
        )

        val path = "user-1/photo-1.jpg"
        assertNull(resolver.peekCached(path))

        val first = resolver.resolve(path)
        val second = resolver.resolve(path)

        assertTrue(first is AppResult.Success)
        assertTrue(second is AppResult.Success)
        assertEquals(1, calls)
        assertEquals((first as AppResult.Success).data, (second as AppResult.Success).data)
        assertEquals(first.data, resolver.peekCached(path))
    }

    @Test
    fun refreshesSignedUrlWhenWithinExpiryMargin() = runTest {
        var calls = 0
        var nowMs = 1_000_000L
        val resolver = CachedSignedPhotoUrlResolver(
            signedUrlProvider = { _, _ ->
                calls += 1
                AppResult.Success("https://signed.example/token-$calls")
            },
            signedUrlTtlSeconds = 600,
            refreshMarginSeconds = 60,
            nowEpochMs = { nowMs }
        )

        val path = "user-1/avatar.jpg"
        val first = resolver.resolve(path) as AppResult.Success
        assertEquals("https://signed.example/token-1", first.data)

        // Still fresh at 539s elapsed (margin is 60s before 600s expiry).
        nowMs += 539_000L
        assertEquals("https://signed.example/token-1", resolver.peekCached(path))
        assertEquals(1, calls)

        // Within 60s refresh margin at 541s elapsed -> must refresh.
        nowMs += 2_000L
        assertNull(resolver.peekCached(path))
        val refreshed = resolver.resolve(path) as AppResult.Success
        assertEquals("https://signed.example/token-2", refreshed.data)
        assertEquals(2, calls)
    }

    @Test
    fun forceRefreshBypassesCacheAndReplacesEntry() = runTest {
        var calls = 0
        val resolver = CachedSignedPhotoUrlResolver(
            signedUrlProvider = { _, _ ->
                calls += 1
                AppResult.Success("https://signed.example/v$calls")
            },
            signedUrlTtlSeconds = 600,
            refreshMarginSeconds = 60
        )

        val path = "user-1/card.jpg"
        assertEquals("https://signed.example/v1", (resolver.resolve(path) as AppResult.Success).data)
        assertEquals(
            "https://signed.example/v2",
            (resolver.resolve(path, forceRefresh = true) as AppResult.Success).data
        )
        assertEquals("https://signed.example/v2", resolver.peekCached(path))
        assertEquals(2, calls)
    }

    @Test
    fun signOutAndUserSwitchInvalidateCachedUrls() = runTest(UnconfinedTestDispatcher()) {
        val authFlow = MutableStateFlow<AuthState>(
            AuthState.Authenticated(AuthSession("user-a", "a@vit.edu"))
        )
        var calls = 0
        val resolver = CachedSignedPhotoUrlResolver(
            signedUrlProvider = { _, _ ->
                calls += 1
                AppResult.Success("https://signed.example/u$calls")
            },
            authState = authFlow,
            scope = backgroundScope
        )

        val path = "user-a/p1.jpg"
        assertEquals("https://signed.example/u1", (resolver.resolve(path) as AppResult.Success).data)
        assertEquals("https://signed.example/u1", resolver.peekCached(path))

        // Sign out clears cache immediately.
        authFlow.value = AuthState.Unauthenticated
        assertNull(resolver.peekCached(path))

        // Sign in as user-a, cache, then switch to user-b -> cache clears.
        authFlow.value = AuthState.Authenticated(AuthSession("user-a", "a@vit.edu"))
        assertEquals("https://signed.example/u2", (resolver.resolve(path) as AppResult.Success).data)
        authFlow.value = AuthState.Authenticated(AuthSession("user-b", "b@vit.edu"))
        assertNull(resolver.peekCached(path))
    }

    @Test
    fun concurrentRequestsForSamePathShareSingleProviderCall() = runTest {
        val gate = CompletableDeferred<AppResult<String>>()
        var calls = 0
        val resolver = CachedSignedPhotoUrlResolver(
            signedUrlProvider = { _, _ ->
                calls += 1
                gate.await()
            }
        )

        val path = "user-1/shared.jpg"
        val r1 = async { resolver.resolve(path) }
        val r2 = async { resolver.resolve(path) }

        testScheduler.runCurrent()
        assertEquals(1, calls)

        gate.complete(AppResult.Success("https://signed.example/shared"))
        assertEquals("https://signed.example/shared", (r1.await() as AppResult.Success).data)
        assertEquals("https://signed.example/shared", (r2.await() as AppResult.Success).data)
        assertEquals(1, calls)
    }

    @Test
    fun invalidationDuringInFlightSignPreventsCachingStaleUrl() = runTest {
        val gate = CompletableDeferred<AppResult<String>>()
        val resolver = CachedSignedPhotoUrlResolver(
            signedUrlProvider = { _, _ -> gate.await() }
        )

        val path = "user-1/private.jpg"
        val pending = async { resolver.resolve(path) }
        testScheduler.runCurrent()

        resolver.invalidateAll()
        gate.complete(AppResult.Success("https://signed.example/stale"))

        val result = pending.await()
        assertTrue(result is AppResult.Failure)
        assertTrue((result as AppResult.Failure).error is UiError.Unauthorized)
        assertNull(resolver.peekCached(path))
    }

    @Test
    fun passesThroughLocalUrisAndRejectsPreviewAndInvalidPaths() = runTest {
        var calls = 0
        val resolver = CachedSignedPhotoUrlResolver(
            signedUrlProvider = { _, _ ->
                calls += 1
                AppResult.Success("https://should-not-happen")
            }
        )

        val localUri = "content://media/external/images/media/42"
        assertEquals(localUri, resolver.peekCached(localUri))
        assertEquals(localUri, (resolver.resolve(localUri) as AppResult.Success).data)

        assertTrue(resolver.resolve("preview://sample_photo_1") is AppResult.Failure)
        assertTrue(resolver.resolve("../other/secret.jpg") is AppResult.Failure)
        assertTrue(resolver.resolve("/leading/slash.jpg") is AppResult.Failure)
        assertTrue(resolver.resolve("no-folder.jpg") is AppResult.Failure)
        assertEquals(0, calls)
    }

    @Test
    fun localOnlyResolverPassesLocalUrisAndFailsClosedForRemotePaths() = runTest {
        val resolver = LocalOnlyPhotoUrlResolver()
        assertEquals(
            "content://picker/1",
            (resolver.resolve("content://picker/1") as AppResult.Success).data
        )
        val remote = resolver.resolve("user-1/photo.jpg")
        assertTrue(remote is AppResult.Failure)
        assertTrue((remote as AppResult.Failure).error is UiError.BackendNotConfigured)
    }
}
