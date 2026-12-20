package com.example.vit_dating.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class VitDatingExtendedColors(
    val like: Color,
    val pass: Color,
    val superLike: Color,
    val verified: Color,
    val hairline: Color,
    val previewBadgeText: Color,
    val previewBadgeContainer: Color,
    val isDark: Boolean
)

private val LightExtendedColors = VitDatingExtendedColors(
    like = LikeEmeraldLight,
    pass = PassSlateLight,
    superLike = SuperLikeCobaltLight,
    verified = VerifiedGoldLight,
    hairline = HairlineDividerLight,
    previewBadgeText = PreviewAmberLight,
    previewBadgeContainer = PreviewAmberContainerLight,
    isDark = false
)

private val DarkExtendedColors = VitDatingExtendedColors(
    like = LikeEmeraldDark,
    pass = PassSlateDark,
    superLike = SuperLikeCobaltDark,
    verified = VerifiedGoldDark,
    hairline = HairlineDividerDark,
    previewBadgeText = PreviewAmberDark,
    previewBadgeContainer = PreviewAmberContainerDark,
    isDark = true
)

val LocalVitDatingColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = VelvetRoseLight,
    onPrimary = OnVelvetRoseLight,
    primaryContainer = VelvetRoseContainerLight,
    onPrimaryContainer = OnVelvetRoseContainerLight,
    secondary = ChampagneLight,
    onSecondary = OnChampagneLight,
    secondaryContainer = ChampagneContainerLight,
    onSecondaryContainer = OnChampagneContainerLight,
    tertiary = LikeEmeraldLight,
    onTertiary = Color.White,
    background = IvoryBackground,
    onBackground = InkOnSurface,
    surface = PureSurface,
    onSurface = InkOnSurface,
    surfaceVariant = StoneSurfaceContainer,
    onSurfaceVariant = SlateOnSurfaceVariant,
    surfaceContainerLowest = PureSurface,
    surfaceContainerLow = StoneSurfaceContainerLow,
    surfaceContainer = StoneSurfaceContainer,
    surfaceContainerHigh = StoneSurfaceContainerHigh,
    surfaceContainerHighest = StoneSurfaceContainerHighest,
    outline = OutlineStone,
    outlineVariant = HairlineDividerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftRoseDark,
    onPrimary = OnSoftRoseDark,
    primaryContainer = SoftRoseContainerDark,
    onPrimaryContainer = OnSoftRoseContainerDark,
    secondary = ChampagneDark,
    onSecondary = OnChampagneDark,
    secondaryContainer = ChampagneContainerDark,
    onSecondaryContainer = OnChampagneContainerDark,
    tertiary = LikeEmeraldDark,
    onTertiary = Color(0xFF062C1E),
    background = ObsidianBackground,
    onBackground = AlabasterOnSurface,
    surface = ObsidianSurface,
    onSurface = AlabasterOnSurface,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = AshOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0B0B0D),
    surfaceContainerLow = ObsidianSurfaceContainerLow,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceContainerHigh,
    surfaceContainerHighest = ObsidianSurfaceContainerHighest,
    outline = OutlineObsidian,
    outlineVariant = HairlineDividerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

@Composable
fun VitDatingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalVitDatingColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VitDatingTypography,
            shapes = VitDatingShapes,
            content = content
        )
    }
}

object VitDatingThemeTokens {
    val colors: VitDatingExtendedColors
        @Composable get() = LocalVitDatingColors.current
}
