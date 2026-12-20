package com.example.vit_dating.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.example.vit_dating.core.designsystem.theme.VitDatingTheme

/**
 * Legacy wrapper delegating to [VitDatingTheme] so existing template references stay valid.
 */
@Composable
fun VitdatingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    VitDatingTheme(darkTheme = darkTheme, content = content)
}
