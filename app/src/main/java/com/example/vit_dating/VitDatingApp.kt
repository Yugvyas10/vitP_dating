package com.example.vit_dating

import android.app.Application
import com.example.vit_dating.core.di.AppContainer
import com.example.vit_dating.core.notifications.NotificationChannels
import com.example.vit_dating.core.security.SafeLogger

class VitDatingApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
        container = AppContainer(this)
        container.fcmTokenSyncManager.start()
        SafeLogger.d(
            tag = "VitDatingApp",
            message = "Initialized in ${container.appConfig.dataSourceMode} mode (firebase=${container.appConfig.isFirebaseConfigured})"
        )
    }
}
