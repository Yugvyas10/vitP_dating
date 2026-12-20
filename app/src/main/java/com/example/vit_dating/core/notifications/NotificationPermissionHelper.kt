package com.example.vit_dating.core.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

enum class NotificationPermissionStatus {
    /** Android 12L (API 32) and lower do not require a runtime permission. */
    NOT_REQUIRED,

    /** Android 13+ runtime permission is granted. */
    GRANTED,

    /** Android 13+ runtime permission is not granted yet. */
    DENIED;

    val canPostNotifications: Boolean
        get() = this == NOT_REQUIRED || this == GRANTED

    val requiresRuntimeRequest: Boolean
        get() = this == DENIED
}

object NotificationPermissionHelper {
    /**
     * Pure status resolver kept platform-independent for unit testing.
     */
    fun resolveStatus(sdkInt: Int, isPostNotificationsGranted: Boolean): NotificationPermissionStatus =
        when {
            sdkInt < Build.VERSION_CODES.TIRAMISU -> NotificationPermissionStatus.NOT_REQUIRED
            isPostNotificationsGranted -> NotificationPermissionStatus.GRANTED
            else -> NotificationPermissionStatus.DENIED
        }

    fun checkStatus(context: Context): NotificationPermissionStatus {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return resolveStatus(Build.VERSION.SDK_INT, granted)
    }

    fun canPostNotifications(context: Context): Boolean =
        checkStatus(context).canPostNotifications
}
