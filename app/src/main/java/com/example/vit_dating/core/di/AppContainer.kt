package com.example.vit_dating.core.di

import android.content.Context
import com.example.vit_dating.core.billing.PlayBillingManager
import com.example.vit_dating.core.common.DefaultDispatchersProvider
import com.example.vit_dating.core.common.DispatchersProvider
import com.example.vit_dating.core.config.AppConfig
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.core.media.PhotoProcessor
import com.example.vit_dating.core.network.SupabaseClientProvider
import com.example.vit_dating.data.local.PreferencesDataStore
import com.example.vit_dating.data.repository.LocalPreviewAuthRepository
import com.example.vit_dating.data.repository.LocalPreviewBillingRepository
import com.example.vit_dating.data.repository.LocalPreviewChatRepository
import com.example.vit_dating.data.repository.LocalPreviewDiscoveryRepository
import com.example.vit_dating.data.repository.LocalPreviewProfileRepository
import com.example.vit_dating.data.repository.SupabaseAuthRepository
import com.example.vit_dating.data.repository.SupabaseBillingRepository
import com.example.vit_dating.data.repository.SupabaseChatRepository
import com.example.vit_dating.data.repository.SupabaseDiscoveryRepository
import com.example.vit_dating.data.repository.SupabaseProfileRepository
import com.example.vit_dating.data.repository.UnconfiguredAuthRepository
import com.example.vit_dating.data.repository.UnconfiguredBillingRepository
import com.example.vit_dating.data.repository.UnconfiguredChatRepository
import com.example.vit_dating.data.repository.UnconfiguredDiscoveryRepository
import com.example.vit_dating.data.repository.UnconfiguredProfileRepository
import com.example.vit_dating.domain.repository.AuthRepository
import com.example.vit_dating.domain.repository.BillingRepository
import com.example.vit_dating.domain.repository.ChatRepository
import com.example.vit_dating.domain.repository.DiscoveryRepository
import com.example.vit_dating.domain.repository.ProfileRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first

/**
 * Lightweight manual dependency injection container scoped to Application lifecycle.
 * Keeps wiring explicit, testable, and free of codegen/KSP coupling.
 */
class AppContainer(
    appContext: Context,
    val appConfig: AppConfig = AppConfig(),
    val dispatchers: DispatchersProvider = DefaultDispatchersProvider()
) {
    val applicationContext: Context = appContext.applicationContext
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatchers.io)

    val preferencesDataStore: PreferencesDataStore by lazy {
        PreferencesDataStore(applicationContext)
    }

    val photoProcessor: PhotoProcessor by lazy {
        PhotoProcessor(applicationContext)
    }

    val supabaseClientProvider: SupabaseClientProvider by lazy {
        SupabaseClientProvider(appConfig)
    }

    val authRepository: AuthRepository by lazy {
        when (appConfig.dataSourceMode) {
            DataSourceMode.SUPABASE -> {
                val client = supabaseClientProvider.clientOrNull
                if (client != null) {
                    SupabaseAuthRepository(client, appConfig, appScope)
                } else {
                    UnconfiguredAuthRepository()
                }
            }
            DataSourceMode.LOCAL_PREVIEW -> LocalPreviewAuthRepository()
            DataSourceMode.UNCONFIGURED -> UnconfiguredAuthRepository()
        }
    }

    val profileRepository: ProfileRepository by lazy {
        when (appConfig.dataSourceMode) {
            DataSourceMode.SUPABASE -> {
                val client = supabaseClientProvider.clientOrNull
                if (client != null) {
                    SupabaseProfileRepository(client, photoProcessor)
                } else {
                    UnconfiguredProfileRepository()
                }
            }
            DataSourceMode.LOCAL_PREVIEW -> LocalPreviewProfileRepository()
            DataSourceMode.UNCONFIGURED -> UnconfiguredProfileRepository()
        }
    }

    val discoveryRepository: DiscoveryRepository by lazy {
        when (appConfig.dataSourceMode) {
            DataSourceMode.SUPABASE -> {
                val client = supabaseClientProvider.clientOrNull
                if (client != null) {
                    SupabaseDiscoveryRepository(
                        client = client,
                        authState = authRepository.authState,
                        scope = appScope
                    )
                } else {
                    UnconfiguredDiscoveryRepository()
                }
            }
            DataSourceMode.LOCAL_PREVIEW -> LocalPreviewDiscoveryRepository()
            DataSourceMode.UNCONFIGURED -> UnconfiguredDiscoveryRepository()
        }
    }

    val chatRepository: ChatRepository by lazy {
        when (appConfig.dataSourceMode) {
            DataSourceMode.SUPABASE -> {
                val client = supabaseClientProvider.clientOrNull
                if (client != null) {
                    SupabaseChatRepository(client)
                } else {
                    UnconfiguredChatRepository()
                }
            }
            DataSourceMode.LOCAL_PREVIEW -> LocalPreviewChatRepository()
            DataSourceMode.UNCONFIGURED -> UnconfiguredChatRepository()
        }
    }

    val billingRepository: BillingRepository by lazy {
        when (appConfig.dataSourceMode) {
            DataSourceMode.SUPABASE -> {
                val client = supabaseClientProvider.clientOrNull
                if (client != null) {
                    SupabaseBillingRepository(client)
                } else {
                    UnconfiguredBillingRepository()
                }
            }
            DataSourceMode.LOCAL_PREVIEW -> LocalPreviewBillingRepository()
            DataSourceMode.UNCONFIGURED -> UnconfiguredBillingRepository()
        }
    }

    val playBillingManager: PlayBillingManager by lazy {
        PlayBillingManager(
            context = applicationContext,
            appConfig = appConfig,
            billingRepository = billingRepository,
            scope = appScope
        )
    }

    val fcmTokenSyncManager: com.example.vit_dating.core.notifications.FcmTokenSyncManager by lazy {
        com.example.vit_dating.core.notifications.FcmTokenSyncManager(
            isFirebaseConfigured = appConfig.isFirebaseConfigured,
            authState = authRepository.authState,
            chatRepository = chatRepository,
            scope = appScope,
            notificationsEnabledProvider = {
                preferencesDataStore.notificationsEnabled.first()
            }
        )
    }

    val profilePhotoUrlResolver: com.example.vit_dating.core.media.ProfilePhotoUrlResolver by lazy {
        when (appConfig.dataSourceMode) {
            DataSourceMode.SUPABASE -> {
                val client = supabaseClientProvider.clientOrNull
                if (client != null) {
                    com.example.vit_dating.core.media.CachedSignedPhotoUrlResolver(
                        signedUrlProvider = com.example.vit_dating.core.media.createSupabaseSignedPhotoUrlProvider(client),
                        authState = authRepository.authState,
                        scope = appScope
                    )
                } else {
                    com.example.vit_dating.core.media.LocalOnlyPhotoUrlResolver()
                }
            }
            DataSourceMode.LOCAL_PREVIEW -> com.example.vit_dating.core.media.LocalOnlyPhotoUrlResolver()
            DataSourceMode.UNCONFIGURED -> com.example.vit_dating.core.media.LocalOnlyPhotoUrlResolver()
        }
    }
}
