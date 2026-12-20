package com.example.vit_dating.core.network

import com.example.vit_dating.core.config.AppConfig
import com.example.vit_dating.core.security.SafeLogger
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp

/**
 * Lazily initializes a single [SupabaseClient] when valid HTTPS credentials are supplied.
 * Returns null safely when running without backend configuration.
 */
class SupabaseClientProvider(
    private val appConfig: AppConfig
) {
    val clientOrNull: SupabaseClient? by lazy {
        if (!appConfig.isSupabaseConfigured) {
            SafeLogger.d(TAG, "Supabase not configured; running in ${appConfig.dataSourceMode} mode.")
            return@lazy null
        }

        runCatching {
            createSupabaseClient(
                supabaseUrl = appConfig.supabaseUrl,
                supabaseKey = appConfig.supabasePublishableKey
            ) {
                httpEngine = OkHttp.create()
                install(Auth) {
                    flowType = FlowType.PKCE
                    scheme = appConfig.authRedirectScheme
                    host = appConfig.authRedirectHost
                    defaultRedirectUrl = appConfig.authRedirectUrl
                    autoLoadFromStorage = true
                    autoSaveToStorage = true
                    alwaysAutoRefresh = true
                }
                install(Postgrest)
                install(Storage)
                install(Realtime)
                install(Functions)
            }
        }.onFailure { error ->
            SafeLogger.e(TAG, "Failed to initialize Supabase client: ${error::class.simpleName}")
        }.getOrNull()
    }

    private companion object {
        const val TAG = "SupabaseClientProvider"
    }
}
