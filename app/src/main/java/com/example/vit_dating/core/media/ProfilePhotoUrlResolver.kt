package com.example.vit_dating.core.media

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.core.security.SafeLogger
import com.example.vit_dating.domain.model.AuthState
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.seconds

/**
 * Resolves private Supabase Storage object paths into short-lived signed URLs.
 * Local device URIs and preview placeholders are handled without network requests.
 */
interface ProfilePhotoUrlResolver {
    fun peekCached(pathOrUri: String): String?
    suspend fun resolve(pathOrUri: String, forceRefresh: Boolean = false): AppResult<String>
    fun invalidate(pathOrUri: String)
    fun invalidateAll()
}

/**
 * Thread-safe signed URL cache with:
 * - Short-lived TTL and proactive refresh margin before expiry
 * - In-flight request deduplication so concurrent composables share one RPC
 * - Epoch guard so responses completing after sign-out are never cached or returned
 * - Optional automatic invalidation when [AuthState] changes user or signs out
 *
 * Security: never logs signed URLs, query tokens, or private object paths.
 */
class CachedSignedPhotoUrlResolver(
    private val signedUrlProvider: suspend (path: String, expiresInSeconds: Long) -> AppResult<String>,
    private val signedUrlTtlSeconds: Long = DEFAULT_TTL_SECONDS,
    private val refreshMarginSeconds: Long = DEFAULT_REFRESH_MARGIN_SECONDS,
    private val nowEpochMs: () -> Long = System::currentTimeMillis,
    authState: StateFlow<AuthState>? = null,
    scope: CoroutineScope? = null
) : ProfilePhotoUrlResolver {

    private data class CachedUrl(
        val url: String,
        val expiresAtEpochMs: Long
    )

    private val mutex = Mutex()
    private val cache = mutableMapOf<String, CachedUrl>()
    private val inFlight = mutableMapOf<String, CompletableDeferred<AppResult<String>>>()
    private var cacheEpoch: Long = 0L
    private var lastAuthenticatedUserId: String? = null

    init {
        if (authState != null && scope != null) {
            scope.launch {
                authState.collect { state ->
                    val currentUserId = (state as? AuthState.Authenticated)?.session?.userId
                    if (currentUserId == null) {
                        invalidateAll()
                        lastAuthenticatedUserId = null
                    } else if (lastAuthenticatedUserId != null && lastAuthenticatedUserId != currentUserId) {
                        invalidateAll()
                        lastAuthenticatedUserId = currentUserId
                    } else {
                        lastAuthenticatedUserId = currentUserId
                    }
                }
            }
        }
    }

    override fun peekCached(pathOrUri: String): String? {
        val trimmed = pathOrUri.trim()
        if (trimmed.isEmpty() || isPreviewUri(trimmed)) return null
        if (isLocalUri(trimmed)) return trimmed
        if (!isValidStoragePath(trimmed)) return null

        val entry = synchronized(this) { cache[trimmed] } ?: return null
        return if (isFresh(entry, nowEpochMs())) entry.url else null
    }

    override suspend fun resolve(pathOrUri: String, forceRefresh: Boolean): AppResult<String> {
        val trimmed = pathOrUri.trim()
        if (trimmed.isEmpty() || isPreviewUri(trimmed)) {
            return AppResult.Failure(UiError.Validation("No displayable photo path."))
        }
        if (isLocalUri(trimmed)) {
            return AppResult.Success(trimmed)
        }
        if (!isValidStoragePath(trimmed)) {
            return AppResult.Failure(UiError.Validation("Invalid private photo reference."))
        }

        val deferred: CompletableDeferred<AppResult<String>>
        val isOwner: Boolean
        val requestEpoch: Long

        mutex.withLock {
            if (!forceRefresh) {
                val cached = synchronized(this) { cache[trimmed] }
                if (cached != null && isFresh(cached, nowEpochMs())) {
                    return AppResult.Success(cached.url)
                }
                if (cached != null) {
                    synchronized(this) { cache.remove(trimmed) }
                }
            } else {
                synchronized(this) { cache.remove(trimmed) }
            }

            val existing = inFlight[trimmed]
            if (existing != null && !forceRefresh) {
                deferred = existing
                isOwner = false
                requestEpoch = synchronized(this) { cacheEpoch }
            } else {
                deferred = CompletableDeferred()
                inFlight[trimmed] = deferred
                isOwner = true
                requestEpoch = synchronized(this) { cacheEpoch }
            }
        }

        if (!isOwner) {
            return deferred.await()
        }

        val result = try {
            val providerResult = signedUrlProvider(trimmed, signedUrlTtlSeconds)
            when (providerResult) {
                is AppResult.Success -> {
                    val url = providerResult.data.trim()
                    if (url.isEmpty()) {
                        AppResult.Failure(UiError.Server("Photo link was empty."))
                    } else {
                        val stored = mutex.withLock {
                            synchronized(this) {
                                if (cacheEpoch == requestEpoch) {
                                    val ttlMs = (signedUrlTtlSeconds.coerceAtLeast(1L)) * 1_000L
                                    cache[trimmed] = CachedUrl(
                                        url = url,
                                        expiresAtEpochMs = nowEpochMs() + ttlMs
                                    )
                                    true
                                } else {
                                    false
                                }
                            }
                        }
                        if (stored) {
                            AppResult.Success(url)
                        } else {
                            AppResult.Failure(UiError.Unauthorized("Session changed. Please try again."))
                        }
                    }
                }
                is AppResult.Failure -> providerResult
            }
        } catch (cancel: CancellationException) {
            deferred.completeExceptionally(cancel)
            throw cancel
        } catch (t: Throwable) {
            SafeLogger.w(TAG, "Photo URL resolution failed: ${t::class.simpleName}")
            AppResult.Failure(UiError.Network("Could not load photo right now."))
        } finally {
            mutex.withLock {
                if (inFlight[trimmed] === deferred) {
                    inFlight.remove(trimmed)
                }
            }
        }

        deferred.complete(result)
        return result
    }

    override fun invalidate(pathOrUri: String) {
        val trimmed = pathOrUri.trim()
        synchronized(this) {
            cache.remove(trimmed)
        }
    }

    override fun invalidateAll() {
        synchronized(this) {
            cacheEpoch += 1L
            cache.clear()
        }
    }

    private fun isFresh(entry: CachedUrl, nowMs: Long): Boolean {
        val marginMs = refreshMarginSeconds.coerceAtLeast(0L) * 1_000L
        return nowMs < (entry.expiresAtEpochMs - marginMs)
    }

    companion object {
        const val DEFAULT_TTL_SECONDS = 600L
        const val DEFAULT_REFRESH_MARGIN_SECONDS = 60L
        private const val TAG = "PhotoUrlResolver"

        fun isPreviewUri(value: String): Boolean = value.startsWith("preview://")

        fun isLocalUri(value: String): Boolean =
            value.startsWith("content://") ||
                value.startsWith("file://") ||
                value.startsWith("android.resource://")

        fun isValidStoragePath(value: String): Boolean {
            if (value.isBlank()) return false
            if (value.startsWith("/")) return false
            if (value.contains("://")) return false
            if (value.any { it.isWhitespace() }) return false
            val segments = value.split("/")
            if (segments.size < 2) return false
            if (segments.any { it.isEmpty() || it == "." || it == ".." }) return false
            return true
        }
    }
}

/**
 * Resolver for local preview mode and unconfigured builds.
 * Passes through local picker URIs; never attempts remote network signing.
 */
class LocalOnlyPhotoUrlResolver(
    private val failReason: UiError = UiError.BackendNotConfigured()
) : ProfilePhotoUrlResolver {
    override fun peekCached(pathOrUri: String): String? {
        val trimmed = pathOrUri.trim()
        return if (CachedSignedPhotoUrlResolver.isLocalUri(trimmed)) trimmed else null
    }

    override suspend fun resolve(pathOrUri: String, forceRefresh: Boolean): AppResult<String> {
        val trimmed = pathOrUri.trim()
        return when {
            trimmed.isEmpty() || CachedSignedPhotoUrlResolver.isPreviewUri(trimmed) ->
                AppResult.Failure(UiError.Validation("No displayable photo path."))
            CachedSignedPhotoUrlResolver.isLocalUri(trimmed) ->
                AppResult.Success(trimmed)
            else -> AppResult.Failure(failReason)
        }
    }

    override fun invalidate(pathOrUri: String) = Unit
    override fun invalidateAll() = Unit
}

/**
 * Builds a Supabase-backed signed URL provider targeting the private `profile-photos` bucket.
 * Requires an active authenticated session before issuing any sign request.
 */
fun createSupabaseSignedPhotoUrlProvider(
    client: SupabaseClient,
    bucketName: String = PROFILE_PHOTOS_BUCKET
): suspend (path: String, expiresInSeconds: Long) -> AppResult<String> = { path, expiresInSeconds ->
    if (client.auth.currentUserOrNull() == null) {
        AppResult.Failure(UiError.Unauthorized())
    } else {
        runCatching {
            val signedUrl = client.storage
                .from(bucketName)
                .createSignedUrl(path = path, expiresIn = expiresInSeconds.seconds)
            AppResult.Success(signedUrl)
        }.getOrElse { error ->
            // Never log the signed URL or storage object path.
            SafeLogger.w("SupabasePhotoSign", "createSignedUrl failed: ${error::class.simpleName}")
            val message = error.message.orEmpty()
            when {
                message.contains("403") || message.contains("Unauthorized", ignoreCase = true) ->
                    AppResult.Failure(UiError.Forbidden("You don't have permission to view this photo."))
                message.contains("404") || message.contains("not found", ignoreCase = true) ->
                    AppResult.Failure(UiError.Server("Photo is unavailable."))
                else ->
                    AppResult.Failure(UiError.Network("Could not load photo."))
            }
        }
    }
}

const val PROFILE_PHOTOS_BUCKET = "profile-photos"
