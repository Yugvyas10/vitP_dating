package com.example.vit_dating.core.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppConfigTest {

    @Test
    fun unconfiguredDebugBuildUsesLocalPreviewMode() {
        val config = AppConfig(
            supabaseUrl = "",
            supabasePublishableKey = "",
            isDebugBuild = true
        )
        assertFalse(config.isSupabaseConfigured)
        assertEquals(DataSourceMode.LOCAL_PREVIEW, config.dataSourceMode)
    }

    @Test
    fun unconfiguredReleaseBuildFailsClosed() {
        val config = AppConfig(
            supabaseUrl = "",
            supabasePublishableKey = "",
            isDebugBuild = false
        )
        assertFalse(config.isSupabaseConfigured)
        assertEquals(DataSourceMode.UNCONFIGURED, config.dataSourceMode)
    }

    @Test
    fun httpUrlIsNotAcceptedAsConfiguredSupabaseBackend() {
        val config = AppConfig(
            supabaseUrl = "http://insecure.supabase.co",
            supabasePublishableKey = "sb_publishable_example",
            isDebugBuild = false
        )
        assertFalse(config.isSupabaseConfigured)
        assertEquals(DataSourceMode.UNCONFIGURED, config.dataSourceMode)
    }

    @Test
    fun validHttpsCredentialsEnableSupabaseMode() {
        val config = AppConfig(
            supabaseUrl = "https://projectref.supabase.co",
            supabasePublishableKey = "sb_publishable_example",
            isDebugBuild = false
        )
        assertTrue(config.isSupabaseConfigured)
        assertEquals(DataSourceMode.SUPABASE, config.dataSourceMode)
    }
}
