package com.example.vit_dating.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.media.CachedSignedPhotoUrlResolver
import com.example.vit_dating.core.media.LocalOnlyPhotoUrlResolver
import com.example.vit_dating.core.media.ProfilePhotoUrlResolver

val LocalProfilePhotoUrlResolver = staticCompositionLocalOf<ProfilePhotoUrlResolver> {
    LocalOnlyPhotoUrlResolver()
}

sealed interface ProfilePhotoUrlState {
    data object Placeholder : ProfilePhotoUrlState
    data object Loading : ProfilePhotoUrlState
    data class Resolved(val url: String) : ProfilePhotoUrlState
    data object Failed : ProfilePhotoUrlState
}

/**
 * Resolves a local URI or private Supabase Storage object path once per `(pathOrUri, resolver, refreshNonce)`.
 * Checks the resolver cache synchronously so recompositions and scrolls do not trigger duplicate RPCs.
 */
@Composable
fun rememberResolvedPhotoUrl(
    pathOrUri: String?,
    refreshNonce: Int = 0,
    resolver: ProfilePhotoUrlResolver = LocalProfilePhotoUrlResolver.current
): ProfilePhotoUrlState {
    val trimmed = pathOrUri?.trim().orEmpty()
    val initial = remember(trimmed, refreshNonce, resolver) {
        when {
            trimmed.isEmpty() || CachedSignedPhotoUrlResolver.isPreviewUri(trimmed) ->
                ProfilePhotoUrlState.Placeholder
            CachedSignedPhotoUrlResolver.isLocalUri(trimmed) ->
                ProfilePhotoUrlState.Resolved(trimmed)
            refreshNonce == 0 -> {
                val cached = resolver.peekCached(trimmed)
                if (cached != null) ProfilePhotoUrlState.Resolved(cached)
                else ProfilePhotoUrlState.Loading
            }
            else -> ProfilePhotoUrlState.Loading
        }
    }

    return produceState(
        initialValue = initial,
        key1 = trimmed,
        key2 = refreshNonce,
        key3 = resolver
    ) {
        if (initial is ProfilePhotoUrlState.Placeholder ||
            (initial is ProfilePhotoUrlState.Resolved && refreshNonce == 0)
        ) {
            value = initial
            return@produceState
        }
        value = ProfilePhotoUrlState.Loading
        value = when (val result = resolver.resolve(trimmed, forceRefresh = refreshNonce > 0)) {
            is AppResult.Success -> ProfilePhotoUrlState.Resolved(result.data)
            is AppResult.Failure -> ProfilePhotoUrlState.Failed
        }
    }.value
}

/**
 * Renders a profile photo (local URI or private Supabase Storage path) with:
 * - Cached signed-URL resolution (no URL churn per recomposition)
 * - At most one automatic signed-URL refresh if image loading fails
 * - Caller-provided loading and placeholder/error fallbacks
 */
@Composable
fun ResolvedProfilePhoto(
    pathOrUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    loadingContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            )
        }
    },
    fallbackContent: @Composable () -> Unit
) {
    val resolver = LocalProfilePhotoUrlResolver.current
    var refreshAttempts by remember(pathOrUri, resolver) { mutableIntStateOf(0) }
    var imageFailedAfterRefresh by remember(pathOrUri, resolver) { mutableIntStateOf(0) }
    val urlState = rememberResolvedPhotoUrl(
        pathOrUri = pathOrUri,
        refreshNonce = refreshAttempts,
        resolver = resolver
    )

    Box(modifier = modifier) {
        when {
            imageFailedAfterRefresh > 0 -> fallbackContent()
            urlState is ProfilePhotoUrlState.Resolved -> {
                AsyncImage(
                    model = urlState.url,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    onError = {
                        val raw = pathOrUri?.trim().orEmpty()
                        val canRefresh = !CachedSignedPhotoUrlResolver.isLocalUri(raw) &&
                            !CachedSignedPhotoUrlResolver.isPreviewUri(raw) &&
                            refreshAttempts == 0
                        if (canRefresh) {
                            resolver.invalidate(raw)
                            refreshAttempts = 1
                        } else {
                            imageFailedAfterRefresh = 1
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            urlState is ProfilePhotoUrlState.Loading -> loadingContent()
            else -> fallbackContent()
        }
    }
}

@Composable
fun AvatarCircle(
    initials: String,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    highlightBorder: Boolean = false,
    photoPathOrUri: String? = null,
    contentDescription: String? = null
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = if (highlightBorder) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    ) {
        val initialsFallback: @Composable () -> Unit = {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials.take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        if (photoPathOrUri.isNullOrBlank()) {
            initialsFallback()
        } else {
            ResolvedProfilePhoto(
                pathOrUri = photoPathOrUri,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                loadingContent = initialsFallback,
                fallbackContent = initialsFallback
            )
        }
    }
}

@Composable
fun PhotoIndicatorBar(
    totalPhotos: Int,
    currentIndex: Int,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.35f)
) {
    if (totalPhotos <= 1) return
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(totalPhotos) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .background(
                        color = if (index == currentIndex) activeColor else inactiveColor,
                        shape = CircleShape
                    )
            )
        }
    }
}
