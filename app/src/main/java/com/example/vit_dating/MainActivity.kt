package com.example.vit_dating

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.vit_dating.core.auth.AuthDeepLinkParser
import com.example.vit_dating.core.auth.AuthDeepLinkResult
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.designsystem.theme.VitDatingTheme
import com.example.vit_dating.core.notifications.NotificationDeepLink
import com.example.vit_dating.core.notifications.NotificationTarget
import com.example.vit_dating.data.local.ThemeMode
import com.example.vit_dating.feature.navigation.VitDatingNavHost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pendingNotificationTarget = MutableStateFlow<NotificationTarget?>(null)
    private val pendingAuthError = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        val appContainer = (application as VitDatingApp).container
        captureIncomingIntent(intent, appContainer)

        setContent {
            val themeMode by appContainer.preferencesDataStore.themeMode
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val notificationTarget by pendingNotificationTarget.collectAsStateWithLifecycle()
            val authCallbackError by pendingAuthError.collectAsStateWithLifecycle()
            val useDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Keep status and navigation bar icon contrast matched to in-app theme overrides.
            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            VitDatingTheme(darkTheme = useDarkTheme) {
                VitDatingNavHost(
                    appContainer = appContainer,
                    pendingNotificationTarget = notificationTarget,
                    onNotificationTargetConsumed = { pendingNotificationTarget.value = null },
                    pendingAuthError = authCallbackError,
                    onAuthErrorConsumed = { pendingAuthError.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val appContainer = (application as VitDatingApp).container
        captureIncomingIntent(intent, appContainer)
    }

    private fun captureIncomingIntent(
        intent: Intent?,
        appContainer: com.example.vit_dating.core.di.AppContainer
    ) {
        if (intent == null) return

        // 1. Supabase Auth callback (`vitdating://auth-callback`).
        val dataString = intent.dataString
        if (dataString != null) {
            val parsed = AuthDeepLinkParser.parse(
                uriString = dataString,
                expectedScheme = appContainer.appConfig.authRedirectScheme,
                expectedHost = appContainer.appConfig.authRedirectHost
            )
            if (parsed !is AuthDeepLinkResult.Ignored) {
                // Clear single-use PKCE URI so configuration changes cannot replay it.
                intent.data = null
                lifecycleScope.launch {
                    when (val result = appContainer.authRepository.handleAuthDeepLink(dataString)) {
                        is AppResult.Failure -> pendingAuthError.value = result.error.message
                        is AppResult.Success -> Unit
                    }
                }
                return
            }
        }

        // 2. Notification tap routing.
        val target = NotificationDeepLink.parse(
            route = intent.getStringExtra(NotificationDeepLink.EXTRA_ROUTE),
            matchId = intent.getStringExtra(NotificationDeepLink.EXTRA_MATCH_ID)
        ) ?: return
        pendingNotificationTarget.value = target
        intent.removeExtra(NotificationDeepLink.EXTRA_ROUTE)
        intent.removeExtra(NotificationDeepLink.EXTRA_MATCH_ID)
    }
}
