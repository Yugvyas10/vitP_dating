package com.example.vit_dating.feature.discovery

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.core.designsystem.components.ActionCircleButton
import com.example.vit_dating.core.designsystem.components.AvatarCircle
import com.example.vit_dating.core.designsystem.components.AvatarCircle
import com.example.vit_dating.core.designsystem.components.BrandButton
import com.example.vit_dating.core.designsystem.components.BrandOutlinedButton
import com.example.vit_dating.core.designsystem.components.EditorialPalettes
import com.example.vit_dating.core.designsystem.components.EmptyStateView
import com.example.vit_dating.core.designsystem.components.ErrorBanner
import com.example.vit_dating.core.designsystem.components.LoadingShimmerBox
import com.example.vit_dating.core.designsystem.components.LocalPreviewBanner
import com.example.vit_dating.core.designsystem.components.PhotoIndicatorBar
import com.example.vit_dating.core.designsystem.components.PillChip
import com.example.vit_dating.core.designsystem.components.QuotaIndicator
import com.example.vit_dating.core.designsystem.components.ResolvedProfilePhoto
import com.example.vit_dating.core.designsystem.components.VerifiedStudentBadge
import com.example.vit_dating.core.designsystem.theme.DisplayFontFamily
import com.example.vit_dating.core.designsystem.theme.Spacing
import com.example.vit_dating.core.designsystem.theme.VitDatingThemeTokens
import com.example.vit_dating.domain.model.DiscoveryCandidate
import com.example.vit_dating.domain.model.DiscoveryFilters
import com.example.vit_dating.domain.model.ReportReason
import com.example.vit_dating.domain.model.SwipeDirection
import com.example.vit_dating.domain.model.VitCampus
import com.example.vit_dating.domain.model.VitPuneCatalog
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoveryScreen(
    contentPadding: PaddingValues,
    state: DiscoveryUiState,
    dataSourceMode: DataSourceMode,
    viewModel: DiscoveryViewModel,
    onOpenPaywall: () -> Unit,
    onMessageMatch: (matchId: String, matchName: String) -> Unit,
    myPhotoPath: String? = null
) {
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(state.openPaywallRequested) {
        if (state.openPaywallRequested) {
            viewModel.consumePaywallRequest()
            onOpenPaywall()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .consumeWindowInsets(contentPadding)
            .padding(contentPadding)
            .padding(horizontal = Spacing.md)
    ) {
        // Minimal Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.xs, bottom = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "vit-dating",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 4.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                QuotaIndicator(
                    remaining = state.quota.likesRemaining,
                    limit = state.quota.likeLimit,
                    isUnlimited = state.quota.isUnlimited
                )
                IconButton(onClick = viewModel::openFilters) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Filters",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW) {
            LocalPreviewBanner(
                message = "Local Preview — Sample VIT Pune profiles",
                modifier = Modifier.padding(bottom = Spacing.xs)
            )
        }

        if (state.limitReachedMessage != null) {
            ErrorBanner(
                message = state.limitReachedMessage,
                actionLabel = "VIT+",
                onActionClick = {
                    viewModel.dismissLimitBanner()
                    onOpenPaywall()
                },
                modifier = Modifier.padding(bottom = Spacing.xs)
            )
        } else if (state.errorMessage != null) {
            ErrorBanner(
                message = state.errorMessage,
                actionLabel = "Retry",
                onActionClick = { viewModel.loadDeck() },
                modifier = Modifier.padding(bottom = Spacing.xs)
            )
        } else if (state.statusMessage != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.xs),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = state.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                )
            }
        }

        // Deck area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = Spacing.xs),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.isLoading -> {
                    LoadingShimmerBox(modifier = Modifier.fillMaxSize(), height = 500.dp)
                }
                state.candidates.isEmpty() -> {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        EmptyStateView(
                            icon = Icons.Rounded.Explore,
                            title = "You're all caught up",
                            description = "You've seen everyone matching your current campus filters. Check back later or widen your filters.",
                            primaryActionLabel = "Adjust Filters",
                            onPrimaryAction = viewModel::openFilters
                        )
                    }
                }
                else -> {
                    val top = state.candidates.first()
                    val next = state.candidates.getOrNull(1)
                    SwipeDeckArea(
                        topCandidate = top,
                        nextCandidate = next,
                        onSwiped = { direction ->
                            haptic.performHapticFeedback(
                                if (direction == SwipeDirection.PASS) HapticFeedbackType.TextHandleMove
                                else HapticFeedbackType.LongPress
                            )
                            viewModel.swipeTopCard(direction)
                        },
                        onInspect = { viewModel.openDetail(top) }
                    )
                }
            }
        }

        // Tactile action row
        if (state.candidates.isNotEmpty() && !state.isLoading) {
            val extended = VitDatingThemeTokens.colors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs, bottom = Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionCircleButton(
                    icon = Icons.Rounded.Replay,
                    contentDescription = "Rewind",
                    size = 48.dp,
                    iconSize = 20.dp,
                    contentColor = extended.verified,
                    onClick = viewModel::rewind
                )
                ActionCircleButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Pass",
                    size = 58.dp,
                    iconSize = 26.dp,
                    contentColor = extended.pass,
                    enabled = !state.isSwiping,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.swipeTopCard(SwipeDirection.PASS)
                    }
                )
                ActionCircleButton(
                    icon = Icons.Rounded.Star,
                    contentDescription = "Super Like",
                    size = 50.dp,
                    iconSize = 22.dp,
                    contentColor = extended.superLike,
                    enabled = !state.isSwiping,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.swipeTopCard(SwipeDirection.SUPER_LIKE)
                    }
                )
                ActionCircleButton(
                    icon = Icons.Rounded.Favorite,
                    contentDescription = "Like",
                    size = 62.dp,
                    iconSize = 28.dp,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    borderColor = MaterialTheme.colorScheme.primary,
                    enabled = !state.isSwiping,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.swipeTopCard(SwipeDirection.LIKE)
                    }
                )
            }
        }
    }

    if (state.showFiltersSheet) {
        FiltersBottomSheet(
            initial = state.filters,
            onDismiss = viewModel::closeFilters,
            onApply = viewModel::applyFilters
        )
    }

    state.selectedDetailCandidate?.let { candidate ->
        ProfileDetailBottomSheet(
            candidate = candidate,
            onDismiss = viewModel::closeDetail,
            onLike = {
                viewModel.closeDetail()
                viewModel.swipeTopCard(SwipeDirection.LIKE)
            },
            onPass = {
                viewModel.closeDetail()
                viewModel.swipeTopCard(SwipeDirection.PASS)
            },
            onBlock = { viewModel.blockCandidate(candidate) },
            onReport = { reason -> viewModel.reportCandidate(candidate, reason) }
        )
    }

    state.matchCelebration?.let { celebration ->
        MatchOverlayDialog(
            celebration = celebration,
            myPhotoPath = myPhotoPath,
            onKeepExploring = viewModel::dismissMatchCelebration,
            onSendMessage = {
                viewModel.dismissMatchCelebration()
                onMessageMatch(celebration.matchId, celebration.candidate.displayName)
            }
        )
    }
}

@Composable
private fun SwipeDeckArea(
    topCandidate: DiscoveryCandidate,
    nextCandidate: DiscoveryCandidate?,
    onSwiped: (SwipeDirection) -> Unit,
    onInspect: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 120.dp.toPx() }
    val flyOutPx = with(density) { 520.dp.toPx() }

    key(topCandidate.id) {
        val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
        val progress = (maxOf(abs(offset.value.x), abs(offset.value.y)) / swipeThresholdPx).coerceIn(0f, 1f)

        Box(modifier = Modifier.fillMaxSize()) {
            // Next card behind
            if (nextCandidate != null) {
                val scale = 0.94f + (0.06f * progress)
                val shiftY = (12f * (1f - progress)).dp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationY = with(density) { shiftY.toPx() }
                        }
                ) {
                    CandidateCardContent(
                        candidate = nextCandidate,
                        onInspect = {},
                        likeAlpha = 0f,
                        passAlpha = 0f,
                        superLikeAlpha = 0f
                    )
                }
            }

            // Active draggable card
            val likeAlpha = (offset.value.x / swipeThresholdPx).coerceIn(0f, 1f)
            val passAlpha = (-offset.value.x / swipeThresholdPx).coerceIn(0f, 1f)
            val superAlpha = (-offset.value.y / swipeThresholdPx).coerceIn(0f, 1f) *
                (if (abs(offset.value.y) > abs(offset.value.x)) 1f else 0f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = offset.value.x
                        translationY = offset.value.y
                        rotationZ = (offset.value.x / 38f).coerceIn(-13f, 13f)
                    }
                    .pointerInput(topCandidate.id) {
                        detectDragGestures(
                            onDragEnd = {
                                val dx = offset.value.x
                                val dy = offset.value.y
                                val direction = when {
                                    dx > swipeThresholdPx -> SwipeDirection.LIKE
                                    dx < -swipeThresholdPx -> SwipeDirection.PASS
                                    dy < -swipeThresholdPx && abs(dy) > abs(dx) -> SwipeDirection.SUPER_LIKE
                                    else -> null
                                }
                                if (direction != null) {
                                    val target = when (direction) {
                                        SwipeDirection.LIKE -> Offset(flyOutPx, dy * 0.4f)
                                        SwipeDirection.PASS -> Offset(-flyOutPx, dy * 0.4f)
                                        SwipeDirection.SUPER_LIKE -> Offset(0f, -flyOutPx)
                                    }
                                    scope.launch {
                                        offset.animateTo(target, tween(180))
                                        onSwiped(direction)
                                    }
                                } else {
                                    scope.launch {
                                        offset.animateTo(
                                            Offset.Zero,
                                            spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    offset.animateTo(Offset.Zero, spring())
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    offset.snapTo(offset.value + dragAmount)
                                }
                            }
                        )
                    }
            ) {
                CandidateCardContent(
                    candidate = topCandidate,
                    onInspect = onInspect,
                    likeAlpha = likeAlpha,
                    passAlpha = passAlpha,
                    superLikeAlpha = superAlpha
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CandidateCardContent(
    candidate: DiscoveryCandidate,
    onInspect: () -> Unit,
    likeAlpha: Float,
    passAlpha: Float,
    superLikeAlpha: Float
) {
    var photoIndex by remember(candidate.id) { mutableIntStateOf(0) }
    val (gradStart, gradEnd) = EditorialPalettes.gradientFor(candidate.accentPaletteIndex)
    val extended = VitDatingThemeTokens.colors

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = MaterialTheme.shapes.extraLarge,
        shadowElevation = 4.dp,
        color = gradEnd
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val activeUrl = candidate.photoUrls.getOrNull(photoIndex)
            val editorialFallback: @Composable () -> Unit = {
                // Art-directed editorial gradient portrait for local preview, loading, or failed loads
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(colors = listOf(gradStart, gradEnd))
                        )
                ) {
                    Text(
                        text = candidate.displayName.take(1).uppercase(),
                        fontFamily = DisplayFontFamily,
                        fontSize = 180.sp,
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 120.dp)
                    )
                }
            }
            ResolvedProfilePhoto(
                pathOrUri = activeUrl,
                contentDescription = "${candidate.displayName}'s photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loadingContent = {
                    LoadingShimmerBox(modifier = Modifier.fillMaxSize(), height = 500.dp)
                },
                fallbackContent = editorialFallback
            )

            // Left/right tap zones to cycle photos
            if (candidate.photoUrls.size > 1) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable { photoIndex = (photoIndex - 1).coerceAtLeast(0) }
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable {
                                photoIndex = (photoIndex + 1).coerceAtMost(candidate.photoUrls.lastIndex)
                            }
                    )
                }
            }

            // Top indicator bar
            PhotoIndicatorBar(
                totalPhotos = candidate.photoUrls.size,
                currentIndex = photoIndex,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = Spacing.md, vertical = Spacing.md)
            )

            // Bottom gradient scrim + editorial profile info
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.55f),
                                Color.Black.copy(alpha = 0.86f)
                            )
                        )
                    )
                    .clickable(onClick = onInspect)
                    .padding(Spacing.xl)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${candidate.displayName}, ${candidate.age}",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                        }
                        IconButton(onClick = onInspect) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "View full profile",
                                tint = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = Color(0xFFE8CFA1),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${candidate.campus.displayName} • ${candidate.branch} '${candidate.graduationYear % 100}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (candidate.bio.isNotBlank()) {
                        Text(
                            text = candidate.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (candidate.interests.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            candidate.interests.take(3).forEach { slug ->
                                val label = VitPuneCatalog.interests.firstOrNull { it.slug == slug }?.label ?: slug
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Swipe stamp overlays
            if (likeAlpha > 0.05f) {
                SwipeStamp(
                    text = "LIKE",
                    color = extended.like,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.xl)
                        .alpha(likeAlpha)
                )
            }
            if (passAlpha > 0.05f) {
                SwipeStamp(
                    text = "PASS",
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Spacing.xl)
                        .alpha(passAlpha)
                )
            }
            if (superLikeAlpha > 0.05f) {
                SwipeStamp(
                    text = "SUPER LIKE",
                    color = extended.superLike,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 180.dp)
                        .alpha(superLikeAlpha)
                )
            }
        }
    }
}

@Composable
private fun SwipeStamp(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = Color.Black.copy(alpha = 0.35f),
        border = BorderStroke(2.dp, color)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            ),
            color = color,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FiltersBottomSheet(
    initial: DiscoveryFilters,
    onDismiss: () -> Unit,
    onApply: (DiscoveryFilters) -> Unit
) {
    var campuses by remember { mutableStateOf(initial.campuses) }
    var ageRange by remember { mutableStateOf(initial.minAge.toFloat()..initial.maxAge.toFloat()) }
    var minYear by remember { mutableIntStateOf(initial.minYear) }
    var maxYear by remember { mutableIntStateOf(initial.maxYear) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screenHorizontal)
                .padding(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Discovery Filters", style = MaterialTheme.typography.headlineSmall)
                TextButton(
                    onClick = {
                        campuses = VitCampus.entries.toSet()
                        ageRange = 18f..25f
                        minYear = 2026
                        maxYear = 2031
                    }
                ) {
                    Text("Reset")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text("VIT Pune Campus", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    VitCampus.entries.forEach { campus ->
                        val selected = campus in campuses
                        PillChip(
                            label = campus.displayName,
                            selected = selected,
                            onClick = {
                                campuses = if (selected && campuses.size > 1) campuses - campus else campuses + campus
                            }
                        )
                    }
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Age range", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${ageRange.start.roundToInt()} – ${ageRange.endInclusive.roundToInt()}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                RangeSlider(
                    value = ageRange,
                    onValueChange = { ageRange = it },
                    valueRange = 18f..30f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text("Graduation year", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    VitPuneCatalog.graduationYears.forEach { year ->
                        val inRange = year in minYear..maxYear
                        PillChip(
                            label = year.toString(),
                            selected = inRange,
                            onClick = {
                                if (year < minYear) minYear = year
                                else if (year > maxYear) maxYear = year
                                else if (minYear != maxYear) {
                                    minYear = year
                                    maxYear = year
                                }
                            }
                        )
                    }
                }
            }

            BrandButton(
                text = "Apply Filters",
                onClick = {
                    onApply(
                        DiscoveryFilters(
                            campuses = campuses,
                            minAge = ageRange.start.roundToInt(),
                            maxAge = ageRange.endInclusive.roundToInt(),
                            minYear = minYear,
                            maxYear = maxYear
                        )
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ProfileDetailBottomSheet(
    candidate: DiscoveryCandidate,
    onDismiss: () -> Unit,
    onLike: () -> Unit,
    onPass: () -> Unit,
    onBlock: () -> Unit,
    onReport: (ReportReason) -> Unit
) {
    var showReportDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenHorizontal)
                .padding(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Text(
                text = "${candidate.displayName}, ${candidate.age}",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            VerifiedStudentBadge(label = "${candidate.campus.displayName} • ${candidate.branch} '${candidate.graduationYear % 100}")

            if (candidate.bio.isNotBlank()) {
                Text(
                    text = candidate.bio,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            candidate.prompts.forEach { prompt ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(Spacing.md)) {
                        Text(
                            text = prompt.question,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = prompt.answer,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (candidate.interests.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    candidate.interests.forEach { slug ->
                        val label = VitPuneCatalog.interests.firstOrNull { it.slug == slug }?.label ?: slug
                        PillChip(label = label, selected = false)
                    }
                }
            }

            HorizontalDivider(color = VitDatingThemeTokens.colors.hairline)

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                BrandOutlinedButton(
                    text = "Pass",
                    onClick = onPass,
                    modifier = Modifier.weight(1f)
                )
                BrandButton(
                    text = "Like",
                    onClick = onLike,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = { showReportDialog = true }) {
                    Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Report")
                }
                Spacer(modifier = Modifier.width(Spacing.md))
                TextButton(onClick = onBlock) {
                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Block")
                }
            }
        }
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report ${candidate.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    ReportReason.entries.forEach { reason ->
                        Surface(
                            onClick = {
                                showReportDialog = false
                                onReport(reason)
                            },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = reason.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(Spacing.sm)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MatchOverlayDialog(
    celebration: MatchCelebration,
    myPhotoPath: String? = null,
    onKeepExploring: () -> Unit,
    onSendMessage: () -> Unit
) {
    Dialog(
        onDismissRequest = onKeepExploring,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
                .padding(horizontal = Spacing.screenHorizontal),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = VitDatingThemeTokens.colors.verified,
                    modifier = Modifier.size(36.dp)
                )

                Text(
                    text = "It's a match",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    AvatarCircle(
                        initials = "ME",
                        size = 84.dp,
                        highlightBorder = true,
                        photoPathOrUri = myPhotoPath,
                        contentDescription = "Your profile photo"
                    )
                    AvatarCircle(
                        initials = celebration.candidate.displayName.take(2),
                        size = 84.dp,
                        highlightBorder = true,
                        photoPathOrUri = celebration.candidate.photoUrls.firstOrNull(),
                        contentDescription = "${celebration.candidate.displayName}'s photo"
                    )
                }

                Text(
                    text = "You and ${celebration.candidate.displayName} liked each other on ${celebration.candidate.campus.displayName} campus.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(Spacing.sm))

                BrandButton(
                    text = "Send a message",
                    onClick = onSendMessage
                )
                BrandOutlinedButton(
                    text = "Keep exploring",
                    onClick = onKeepExploring
                )
            }
        }
    }
}
