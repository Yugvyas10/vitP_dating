package com.example.vit_dating.core.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.core.designsystem.components.ActionCircleButton
import com.example.vit_dating.core.designsystem.components.BrandButton
import com.example.vit_dating.core.designsystem.components.BrandOutlinedButton
import com.example.vit_dating.core.designsystem.components.EditorialTextField
import com.example.vit_dating.core.designsystem.components.LocalPreviewBanner
import com.example.vit_dating.core.designsystem.components.PillChip
import com.example.vit_dating.core.designsystem.components.QuotaIndicator
import com.example.vit_dating.core.designsystem.components.VerifiedStudentBadge
import com.example.vit_dating.core.designsystem.theme.Spacing
import com.example.vit_dating.core.designsystem.theme.VitDatingTheme
import com.example.vit_dating.core.designsystem.theme.VitDatingThemeTokens
import com.example.vit_dating.feature.navigation.WelcomeScreen

@Preview(name = "Welcome Light", showSystemUi = true)
@Composable
fun WelcomeLightPreview() {
    VitDatingTheme(darkTheme = false) {
        WelcomeScreen(
            dataSourceMode = DataSourceMode.LOCAL_PREVIEW,
            onContinueClick = {},
            onExplorePreviewClick = {}
        )
    }
}

@Preview(name = "Welcome Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun WelcomeDarkPreview() {
    VitDatingTheme(darkTheme = true) {
        WelcomeScreen(
            dataSourceMode = DataSourceMode.SUPABASE,
            onContinueClick = {}
        )
    }
}

@Preview(name = "Components Light", showBackground = true)
@Preview(name = "Components Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun ComponentsGalleryPreview() {
    VitDatingTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    VerifiedStudentBadge()
                    QuotaIndicator(remaining = 18, limit = 25)
                }
                LocalPreviewBanner()
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    PillChip(label = "Bibwewadi", selected = true, onClick = {})
                    PillChip(label = "Kondhwa", selected = false, onClick = {})
                }
                EditorialTextField(
                    value = "aarav.patil@vit.edu",
                    onValueChange = {},
                    label = "VIT Pune Email",
                    helperText = "Verified students only."
                )
                BrandButton(text = "Continue with @vit.edu", onClick = {})
                BrandOutlinedButton(text = "Explore Preview Shell", onClick = {})
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    ActionCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Pass",
                        contentColor = VitDatingThemeTokens.colors.pass,
                        onClick = {}
                    )
                    ActionCircleButton(
                        icon = Icons.Rounded.Star,
                        contentDescription = "Super Like",
                        contentColor = VitDatingThemeTokens.colors.superLike,
                        onClick = {}
                    )
                    ActionCircleButton(
                        icon = Icons.Rounded.Favorite,
                        contentDescription = "Like",
                        contentColor = VitDatingThemeTokens.colors.like,
                        onClick = {}
                    )
                }
            }
        }
    }
}
