package com.example.vit_dating.core.notifications

sealed interface NotificationTarget {
    data object Matches : NotificationTarget
    data class Chat(val matchId: String) : NotificationTarget
}

object NotificationDeepLink {
    const val EXTRA_ROUTE = "route"
    const val EXTRA_MATCH_ID = "matchId"

    const val ROUTE_MATCHES = "matches"
    const val ROUTE_CHAT = "chat"

    /**
     * Maps FCM notification payload extras to an in-app navigation target.
     * Returns null when the intent does not carry a recognized notification route.
     */
    fun parse(route: String?, matchId: String?): NotificationTarget? {
        val normalizedRoute = route?.trim()?.lowercase() ?: return null
        val cleanedMatchId = matchId?.trim().orEmpty()
        return when (normalizedRoute) {
            ROUTE_CHAT -> if (cleanedMatchId.isNotEmpty()) {
                NotificationTarget.Chat(matchId = cleanedMatchId)
            } else {
                NotificationTarget.Matches
            }
            ROUTE_MATCHES -> NotificationTarget.Matches
            else -> null
        }
    }
}
