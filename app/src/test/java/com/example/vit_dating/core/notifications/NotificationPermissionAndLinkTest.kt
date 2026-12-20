package com.example.vit_dating.core.notifications

import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionAndLinkTest {

    @Test
    fun apiBelow33DoesNotRequireRuntimePermission() {
        val status = NotificationPermissionHelper.resolveStatus(
            sdkInt = Build.VERSION_CODES.S_V2,
            isPostNotificationsGranted = false
        )
        assertEquals(NotificationPermissionStatus.NOT_REQUIRED, status)
        assertTrue(status.canPostNotifications)
        assertFalse(status.requiresRuntimeRequest)
    }

    @Test
    fun api33GrantedDoesNotPromptAgain() {
        val status = NotificationPermissionHelper.resolveStatus(
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            isPostNotificationsGranted = true
        )
        assertEquals(NotificationPermissionStatus.GRANTED, status)
        assertTrue(status.canPostNotifications)
        assertFalse(status.requiresRuntimeRequest)
    }

    @Test
    fun api33DeniedRequiresContextualUserRequest() {
        val status = NotificationPermissionHelper.resolveStatus(
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            isPostNotificationsGranted = false
        )
        assertEquals(NotificationPermissionStatus.DENIED, status)
        assertFalse(status.canPostNotifications)
        assertTrue(status.requiresRuntimeRequest)
    }

    @Test
    fun parsesMatchesAndChatNotificationTargets() {
        assertEquals(
            NotificationTarget.Matches,
            NotificationDeepLink.parse("matches", null)
        )
        assertEquals(
            NotificationTarget.Chat("match-42"),
            NotificationDeepLink.parse("chat", " match-42 ")
        )
        assertEquals(
            NotificationTarget.Matches,
            NotificationDeepLink.parse("chat", "   ")
        )
        assertNull(NotificationDeepLink.parse("unknown", "match-42"))
        assertNull(NotificationDeepLink.parse(null, null))
    }
}
