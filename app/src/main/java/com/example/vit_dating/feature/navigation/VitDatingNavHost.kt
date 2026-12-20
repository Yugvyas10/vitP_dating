package com.example.vit_dating.feature.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.designsystem.components.LocalProfilePhotoUrlResolver
import com.example.vit_dating.core.di.AppContainer
import com.example.vit_dating.core.designsystem.theme.VitDatingThemeTokens
import com.example.vit_dating.core.notifications.NotificationTarget
import com.example.vit_dating.domain.model.AuthState
import com.example.vit_dating.feature.auth.AuthViewModel
import com.example.vit_dating.feature.auth.EmailEntryScreen
import com.example.vit_dating.feature.auth.OtpVerifyScreen
import com.example.vit_dating.feature.chat.ChatScreen
import com.example.vit_dating.feature.chat.ChatViewModel
import com.example.vit_dating.feature.discovery.DiscoveryScreen
import com.example.vit_dating.feature.discovery.DiscoveryViewModel
import com.example.vit_dating.feature.matches.MatchesScreen
import com.example.vit_dating.feature.matches.MatchesViewModel
import com.example.vit_dating.feature.onboarding.OnboardingScreen
import com.example.vit_dating.feature.onboarding.OnboardingViewModel
import com.example.vit_dating.feature.premium.PaywallScreen
import com.example.vit_dating.feature.profile.EditProfileScreen
import com.example.vit_dating.feature.profile.MyProfileScreen
import com.example.vit_dating.feature.profile.SettingsScreen
import kotlinx.coroutines.flow.first

@Composable
fun VitDatingNavHost(
    appContainer: AppContainer,
    pendingNotificationTarget: NotificationTarget? = null,
    onNotificationTargetConsumed: () -> Unit = {},
    pendingAuthError: String? = null,
    onAuthErrorConsumed: () -> Unit = {}
) {
    val appConfig = appContainer.appConfig
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val authState by appContainer.authRepository.authState.collectAsStateWithLifecycle()
    val matches by appContainer.discoveryRepository.matches.collectAsStateWithLifecycle()
    val myProfile by appContainer.profileRepository.currentProfile.collectAsStateWithLifecycle(initialValue = null)
    val myPrimaryPhotoPath = myProfile?.photos?.minByOrNull { it.sortOrder }?.uriOrPath

    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.factory(appContainer.authRepository)
    )

    // Surface any failed magic-link callback error on the email entry screen.
    LaunchedEffect(pendingAuthError) {
        val message = pendingAuthError ?: return@LaunchedEffect
        authViewModel.onExternalAuthError(message)
        onAuthErrorConsumed()
        navController.navigate(Route.EmailEntry) {
            launchSingleTop = true
        }
    }

    // Route authenticated users (OTP, deep link, or restored persisted session)
    // to Discover when onboarding is complete, otherwise Onboarding.
    LaunchedEffect(authState, currentDestination) {
        val authenticated = authState as? AuthState.Authenticated ?: return@LaunchedEffect
        val onAuthEntry = currentDestination?.hasRoute(Route.Welcome::class) == true ||
            currentDestination?.hasRoute(Route.EmailEntry::class) == true ||
            currentDestination?.hasRoute(Route.OtpVerify::class) == true
        if (!onAuthEntry) return@LaunchedEffect

        val completed = when (
            val profileResult = appContainer.profileRepository.fetchMyProfile(authenticated.session.userId)
        ) {
            is AppResult.Success -> {
                val isDone = profileResult.data?.isOnboardingComplete == true
                appContainer.preferencesDataStore.setOnboardingComplete(isDone)
                isDone
            }
            is AppResult.Failure -> {
                // On transient offline errors, fall back to cached onboarding status instead of
                // bouncing an already-onboarded returning user back into Onboarding.
                appContainer.preferencesDataStore.onboardingComplete.first()
            }
        }
        val target = if (completed) Route.Discover else Route.Onboarding
        navController.navigate(target) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    // Route notification taps only when the user is signed in (or exploring local preview).
    LaunchedEffect(pendingNotificationTarget, authState) {
        val target = pendingNotificationTarget ?: return@LaunchedEffect
        val canNavigate = authState is AuthState.Authenticated ||
            appConfig.dataSourceMode == com.example.vit_dating.core.config.DataSourceMode.LOCAL_PREVIEW
        if (!canNavigate) return@LaunchedEffect

        when (target) {
            NotificationTarget.Matches -> {
                navController.navigate(Route.Matches) {
                    launchSingleTop = true
                }
            }
            is NotificationTarget.Chat -> {
                val matchName = matches.firstOrNull { it.matchId == target.matchId }?.otherName
                    ?: "Match"
                navController.navigate(Route.Chat(matchId = target.matchId, matchName = matchName)) {
                    launchSingleTop = true
                }
            }
        }
        onNotificationTargetConsumed()
    }

    val showBottomBar = TopLevelDestination.entries.any { destination ->
        currentDestination?.hasRoute(destination.route::class) == true
    }

    CompositionLocalProvider(
        LocalProfilePhotoUrlResolver provides appContainer.profilePhotoUrlResolver
    ) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = VitDatingThemeTokens.colors.hairline
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        TopLevelDestination.entries.forEach { destination ->
                            val selected = currentDestination?.hasRoute(destination.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(destination.route) {
                                        popUpTo<Route.Discover> {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = destination.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = destination.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.Welcome,
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(180)) },
            popEnterTransition = { EnterTransition.None + fadeIn(tween(180)) },
            popExitTransition = { ExitTransition.None + fadeOut(tween(180)) }
        ) {
            composable<Route.Welcome> {
                WelcomeScreen(
                    dataSourceMode = appConfig.dataSourceMode,
                    onContinueClick = { navController.navigate(Route.EmailEntry) },
                    onExplorePreviewClick = {
                        navController.navigate(Route.Discover) {
                            popUpTo<Route.Welcome> { inclusive = true }
                        }
                    }
                )
            }

            composable<Route.EmailEntry> {
                val authState by authViewModel.uiState.collectAsStateWithLifecycle()
                EmailEntryScreen(
                    state = authState,
                    dataSourceMode = appConfig.dataSourceMode,
                    onEmailChanged = authViewModel::onEmailChanged,
                    onSubmit = authViewModel::sendOtp,
                    onBack = { navController.popBackStack() },
                    onNavigateToOtp = { validEmail ->
                        navController.navigate(Route.OtpVerify(email = validEmail))
                    },
                    onOtpNavigationConsumed = authViewModel::consumeOtpNavigation
                )
            }

            composable<Route.OtpVerify> { entry ->
                val args = entry.toRoute<Route.OtpVerify>()
                val authState by authViewModel.uiState.collectAsStateWithLifecycle()
                OtpVerifyScreen(
                    email = args.email,
                    state = authState,
                    dataSourceMode = appConfig.dataSourceMode,
                    onOtpChanged = authViewModel::onOtpChanged,
                    onVerify = { authViewModel.verifyOtp(args.email) },
                    onResend = { authViewModel.resendOtp(args.email) },
                    onBack = { navController.popBackStack() },
                    onVerified = {
                        // In Supabase mode, LaunchedEffect(authState) routes returning users to Discover
                        // and new users to Onboarding. For local preview/fakes without session flip,
                        // keep fallback navigation to Onboarding.
                        if (appContainer.authRepository.authState.value !is AuthState.Authenticated) {
                            navController.navigate(Route.Onboarding) {
                                popUpTo<Route.Welcome> { inclusive = true }
                            }
                        }
                    },
                    onVerifiedConsumed = authViewModel::consumeVerifiedNavigation
                )
            }

            composable<Route.Onboarding> {
                val onboardingViewModel: OnboardingViewModel = viewModel(
                    factory = OnboardingViewModel.factory(
                        authRepository = appContainer.authRepository,
                        profileRepository = appContainer.profileRepository,
                        preferencesDataStore = appContainer.preferencesDataStore,
                        dataSourceMode = appConfig.dataSourceMode
                    )
                )
                val onboardingState by onboardingViewModel.uiState.collectAsStateWithLifecycle()
                OnboardingScreen(
                    state = onboardingState,
                    dataSourceMode = appConfig.dataSourceMode,
                    viewModel = onboardingViewModel,
                    onExit = {
                        navController.navigate(Route.Welcome) {
                            popUpTo<Route.Onboarding> { inclusive = true }
                        }
                    },
                    onFinished = {
                        navController.navigate(Route.Discover) {
                            popUpTo<Route.Onboarding> { inclusive = true }
                        }
                    }
                )
            }

            composable<Route.Discover> {
                val discoveryViewModel: DiscoveryViewModel = viewModel(
                    factory = DiscoveryViewModel.factory(appContainer.discoveryRepository)
                )
                val discoveryState by discoveryViewModel.uiState.collectAsStateWithLifecycle()
                DiscoveryScreen(
                    contentPadding = innerPadding,
                    state = discoveryState,
                    dataSourceMode = appConfig.dataSourceMode,
                    viewModel = discoveryViewModel,
                    onOpenPaywall = { navController.navigate(Route.Paywall) },
                    onMessageMatch = { matchId, matchName ->
                        navController.navigate(Route.Chat(matchId, matchName))
                    },
                    myPhotoPath = myPrimaryPhotoPath
                )
            }

            composable<Route.Matches> {
                val matchesViewModel: MatchesViewModel = viewModel(
                    factory = MatchesViewModel.factory(appContainer.discoveryRepository)
                )
                val matchesState by matchesViewModel.uiState.collectAsStateWithLifecycle()
                MatchesScreen(
                    contentPadding = innerPadding,
                    state = matchesState,
                    dataSourceMode = appConfig.dataSourceMode,
                    onSearchChanged = matchesViewModel::onSearchChanged,
                    onOpenChat = { matchId, matchName ->
                        navController.navigate(Route.Chat(matchId, matchName))
                    },
                    onRetry = matchesViewModel::refreshMatches
                )
            }

            composable<Route.Profile> {
                MyProfileScreen(
                    contentPadding = innerPadding,
                    dataSourceMode = appConfig.dataSourceMode,
                    profileRepository = appContainer.profileRepository,
                    billingRepository = appContainer.billingRepository,
                    onEditProfile = { navController.navigate(Route.EditProfile) },
                    onOpenSettings = { navController.navigate(Route.Settings) },
                    onOpenPaywall = { navController.navigate(Route.Paywall) }
                )
            }

            composable<Route.Chat> { entry ->
                val args = entry.toRoute<Route.Chat>()
                val chatViewModel: ChatViewModel = viewModel(
                    key = "chat-${args.matchId}",
                    factory = ChatViewModel.factory(
                        matchId = args.matchId,
                        matchName = args.matchName,
                        chatRepository = appContainer.chatRepository,
                        discoveryRepository = appContainer.discoveryRepository
                    )
                )
                val chatState by chatViewModel.uiState.collectAsStateWithLifecycle()
                val matchPhotoPath = matches.firstOrNull { it.matchId == args.matchId }?.otherPhotoPath
                ChatScreen(
                    state = chatState,
                    viewModel = chatViewModel,
                    onBack = { navController.popBackStack() },
                    matchPhotoPath = matchPhotoPath
                )
            }

            composable<Route.EditProfile> {
                EditProfileScreen(
                    profileRepository = appContainer.profileRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<Route.Settings> {
                SettingsScreen(
                    dataSourceMode = appConfig.dataSourceMode,
                    preferencesDataStore = appContainer.preferencesDataStore,
                    authRepository = appContainer.authRepository,
                    billingRepository = appContainer.billingRepository,
                    fcmTokenSyncManager = appContainer.fcmTokenSyncManager,
                    onBack = { navController.popBackStack() },
                    onSignedOut = {
                        appContainer.discoveryRepository.clearMatches()
                        navController.navigate(Route.Welcome) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                    onInvalidatePhotoCache = {
                        appContainer.profilePhotoUrlResolver.invalidateAll()
                    }
                )
            }

            composable<Route.Paywall> {
                PaywallScreen(
                    billingManager = appContainer.playBillingManager,
                    billingRepository = appContainer.billingRepository,
                    dataSourceMode = appConfig.dataSourceMode,
                    isBillingConfigured = appConfig.isBillingConfigured,
                    onClose = { navController.popBackStack() }
                )
            }
        }
    }
    }
}
