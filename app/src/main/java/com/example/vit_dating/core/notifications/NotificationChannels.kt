package com.example.vit_dating.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/**
 * Channel IDs stay aligned with supabase/functions/send-push-notification/index.ts.
 */
object NotificationChannels {
    const val MATCHES = "vit_dating_matches"
    const val MESSAGES = "vit_dating_messages"
    const val GENERAL = "vit_dating_general"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channels = listOf(
            NotificationChannel(MATCHES, "New Matches", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alerts when someone at VIT Pune likes you back."
            },
            NotificationChannel(MESSAGES, "Messages", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Privacy-safe alerts for new chat messages."
            },
            NotificationChannel(GENERAL, "Account & Updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "General updates from vit-dating."
            }
        )
        manager.createNotificationChannels(channels)
    }
}
