package com.example.vit_dating.core.notifications

import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.vit_dating.MainActivity
import com.example.vit_dating.R
import com.example.vit_dating.VitDatingApp
import com.example.vit_dating.core.security.SafeLogger
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging service.
 * Reuses [FcmTokenSyncManager] for token persistence, [NotificationPermissionHelper]
 * for API 33+ permission checks, and [NotificationDeepLink] for tap routing.
 */
class VitDatingMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val app = application as? VitDatingApp ?: return
        if (!app.container.appConfig.isFirebaseConfigured) return

        app.container.appScope.launch {
            app.container.fcmTokenSyncManager.onNewToken(token)
        }
        SafeLogger.d(TAG, "FCM token refresh queued for sync.")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val app = application as? VitDatingApp ?: return
        if (!app.container.appConfig.isFirebaseConfigured) return

        NotificationChannels.ensureCreated(this)
        if (!NotificationPermissionHelper.canPostNotifications(this)) {
            SafeLogger.d(TAG, "Notification permission not granted; skipping foreground display.")
            return
        }

        val route = message.data[NotificationDeepLink.EXTRA_ROUTE]
        val matchId = message.data[NotificationDeepLink.EXTRA_MATCH_ID]
        val channelId = when (route?.lowercase()) {
            NotificationDeepLink.ROUTE_MATCHES -> NotificationChannels.MATCHES
            NotificationDeepLink.ROUTE_CHAT -> NotificationChannels.MESSAGES
            else -> NotificationChannels.GENERAL
        }

        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "You have a new update."

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!route.isNullOrBlank()) {
                putExtra(NotificationDeepLink.EXTRA_ROUTE, route)
            }
            if (!matchId.isNullOrBlank()) {
                putExtra(NotificationDeepLink.EXTRA_MATCH_ID, matchId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            (message.messageId ?: route ?: "vit_dating").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            val notificationId = (message.messageId ?: "${System.currentTimeMillis()}").hashCode()
            NotificationManagerCompat.from(this).notify(notificationId, notification)
        } catch (_: SecurityException) {
            SafeLogger.w(TAG, "Notification permission rejected at post time.")
        } catch (error: Throwable) {
            SafeLogger.w(TAG, "Failed to post notification: ${error::class.simpleName}")
        }
    }

    private companion object {
        const val TAG = "VitDatingFcm"
    }
}
