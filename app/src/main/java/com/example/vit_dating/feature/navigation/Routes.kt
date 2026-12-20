package com.example.vit_dating.feature.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation Compose routes for vit-dating.
 */
sealed interface Route {
    @Serializable
    data object Welcome : Route

    @Serializable
    data object EmailEntry : Route

    @Serializable
    data class OtpVerify(val email: String) : Route

    @Serializable
    data object Onboarding : Route

    @Serializable
    data object Discover : Route

    @Serializable
    data object Matches : Route

    @Serializable
    data object Profile : Route

    @Serializable
    data class Chat(val matchId: String, val matchName: String) : Route

    @Serializable
    data object EditProfile : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object Paywall : Route
}

enum class TopLevelDestination(
    val route: Route,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DISCOVER(
        route = Route.Discover,
        label = "Discover",
        selectedIcon = Icons.Rounded.Explore,
        unselectedIcon = Icons.Outlined.Explore
    ),
    MATCHES(
        route = Route.Matches,
        label = "Matches",
        selectedIcon = Icons.Rounded.ChatBubble,
        unselectedIcon = Icons.Outlined.ChatBubbleOutline
    ),
    PROFILE(
        route = Route.Profile,
        label = "Profile",
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.PersonOutline
    )
}
