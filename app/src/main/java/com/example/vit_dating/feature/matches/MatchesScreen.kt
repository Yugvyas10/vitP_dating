package com.example.vit_dating.feature.matches

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.core.designsystem.components.EditorialPalettes
import com.example.vit_dating.core.designsystem.components.EmptyStateView
import com.example.vit_dating.core.designsystem.components.ErrorBanner
import com.example.vit_dating.core.designsystem.components.LoadingShimmerBox
import com.example.vit_dating.core.designsystem.components.LocalPreviewBanner
import com.example.vit_dating.core.designsystem.components.ResolvedProfilePhoto
import com.example.vit_dating.core.designsystem.components.SectionHeader
import com.example.vit_dating.core.designsystem.theme.Spacing
import com.example.vit_dating.core.designsystem.theme.VitDatingThemeTokens
import com.example.vit_dating.domain.model.MatchSummary

@Composable
fun MatchesScreen(
    contentPadding: PaddingValues,
    state: MatchesUiState,
    dataSourceMode: DataSourceMode,
    onSearchChanged: (String) -> Unit,
    onOpenChat: (matchId: String, matchName: String) -> Unit,
    onRetry: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .consumeWindowInsets(contentPadding),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + Spacing.md,
            bottom = contentPadding.calculateBottomPadding() + Spacing.lg
        )
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = Spacing.screenHorizontal)) {
                Text(
                    text = "Matches",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW) {
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    LocalPreviewBanner(message = "Local Preview — Realtime sync activates with Supabase")
                }
                Spacer(modifier = Modifier.height(Spacing.md))
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChanged,
                    placeholder = {
                        Text(
                            "Search matches or campus",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(Spacing.lg))
            }
        }

        if (state.errorMessage != null) {
            item {
                Column(modifier = Modifier.padding(horizontal = Spacing.screenHorizontal)) {
                    ErrorBanner(message = state.errorMessage)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onRetry) {
                            Text("Retry")
                        }
                    }
                    Spacer(modifier = Modifier.height(Spacing.sm))
                }
            }
        }

        if (state.isLoading && state.isEmpty) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    repeat(3) {
                        LoadingShimmerBox(
                            modifier = Modifier.fillMaxWidth(),
                            height = 68.dp
                        )
                    }
                }
            }
        } else if (state.isEmpty) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = "No matches yet",
                    description = "Like someone on Bibwewadi or Kondhwa campus. Mutual likes appear right here."
                )
            }
        } else {
            if (state.newMatches.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "New matches",
                        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal)
                    )
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Spacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        items(state.newMatches, key = { it.matchId }) { match ->
                            NewMatchAvatarItem(
                                match = match,
                                onClick = { onOpenChat(match.matchId, match.otherName) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(Spacing.xl))
                }
            }

            if (state.conversations.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Messages",
                        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal)
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                }
                items(state.conversations, key = { it.matchId }) { match ->
                    ConversationRow(
                        match = match,
                        onClick = { onOpenChat(match.matchId, match.otherName) }
                    )
                    HorizontalDivider(
                        color = VitDatingThemeTokens.colors.hairline,
                        modifier = Modifier.padding(start = 88.dp, end = Spacing.screenHorizontal)
                    )
                }
            } else if (state.newMatches.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Search,
                        title = "No results",
                        description = "Try searching by first name, branch, or campus."
                    )
                }
            }
        }
    }
}

@Composable
private fun NewMatchAvatarItem(
    match: MatchSummary,
    onClick: () -> Unit
) {
    val (gradStart, gradEnd) = EditorialPalettes.gradientFor(match.accentPaletteIndex)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        ) {
            val fallback: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(gradStart, gradEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = match.otherName.take(2).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
            ResolvedProfilePhoto(
                pathOrUri = match.otherPhotoPath,
                contentDescription = "${match.otherName}'s photo",
                modifier = Modifier.fillMaxSize(),
                loadingContent = fallback,
                fallbackContent = fallback
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = match.otherName,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ConversationRow(
    match: MatchSummary,
    onClick: () -> Unit
) {
    val (gradStart, gradEnd) = EditorialPalettes.gradientFor(match.accentPaletteIndex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(modifier = Modifier.size(54.dp), shape = CircleShape) {
            val fallback: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(gradStart, gradEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = match.otherName.take(2).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                }
            }
            ResolvedProfilePhoto(
                pathOrUri = match.otherPhotoPath,
                contentDescription = "${match.otherName}'s photo",
                modifier = Modifier.fillMaxSize(),
                loadingContent = fallback,
                fallbackContent = fallback
            )
        }
        Spacer(modifier = Modifier.width(Spacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.otherName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (match.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatRelativeTime(match.lastMessageAtEpochMs ?: match.matchedAtEpochMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = match.lastMessagePreview.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (match.unreadCount > 0) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (match.unreadCount > 0) {
                    Spacer(modifier = Modifier.width(Spacing.xs))
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

internal fun formatRelativeTime(epochMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diffSec = ((nowMs - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "now"
        diffSec < 3600 -> "${diffSec / 60}m"
        diffSec < 86_400 -> "${diffSec / 3600}h"
        diffSec < 172_800 -> "Yesterday"
        else -> "${diffSec / 86_400}d"
    }
}
