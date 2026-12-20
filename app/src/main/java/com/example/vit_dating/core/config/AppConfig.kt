package com.example.vit_dating.core.config

import com.example.vit_dating.BuildConfig

/**
 * Runtime mode for data sources and authentication.
 *
 * - [SUPABASE]: Live Supabase backend configured via `local.properties`.
 * - [LOCAL_PREVIEW]: Debug-only local repositories so UI & flows run without external credentials.
 * - [UNCONFIGURED]: Release fail-closed state when credentials are absent (never bypasses auth).
 */
enum class DataSourceMode {
    SUPABASE,
    LOCAL_PREVIEW,
    UNCONFIGURED
}

data class AppConfig(
    val supabaseUrl: String = BuildConfig.SUPABASE_URL.trim(),
    val supabasePublishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim(),
    val authRedirectScheme: String = BuildConfig.AUTH_REDIRECT_SCHEME.trim().ifEmpty { "vitdating" },
    val authRedirectHost: String = BuildConfig.AUTH_REDIRECT_HOST.trim().ifEmpty { "auth-callback" },
    val isFirebaseConfigured: Boolean = BuildConfig.FIREBASE_CONFIGURED,
    val playMonthlyProductId: String = BuildConfig.PLAY_SUB_MONTHLY_ID.trim(),
    val playSemesterProductId: String = BuildConfig.PLAY_SUB_SEMESTER_ID.trim(),
    val isDebugBuild: Boolean = BuildConfig.DEBUG
) {
    val isSupabaseConfigured: Boolean
        get() = supabaseUrl.startsWith("https://") && supabasePublishableKey.isNotBlank()

    val isBillingConfigured: Boolean
        get() = playMonthlyProductId.isNotBlank() || playSemesterProductId.isNotBlank()

    val authRedirectUrl: String
        get() = "$authRedirectScheme://$authRedirectHost"

    val dataSourceMode: DataSourceMode
        get() = when {
            isSupabaseConfigured -> DataSourceMode.SUPABASE
            isDebugBuild -> DataSourceMode.LOCAL_PREVIEW
            else -> DataSourceMode.UNCONFIGURED
        }
}
