package com.example.vit_dating.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vitDatingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vit_dating_preferences"
)

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(raw: String?): ThemeMode =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

class PreferencesDataStore(private val context: Context) {
    val onboardingComplete: Flow<Boolean> =
        context.vitDatingDataStore.data.map { prefs -> prefs[KEY_ONBOARDING_COMPLETE] ?: false }

    val themeMode: Flow<ThemeMode> =
        context.vitDatingDataStore.data.map { prefs -> ThemeMode.fromKey(prefs[KEY_THEME_MODE]) }

    val notificationsEnabled: Flow<Boolean> =
        context.vitDatingDataStore.data.map { prefs -> prefs[KEY_NOTIFICATIONS_ENABLED] ?: true }

    suspend fun setOnboardingComplete(complete: Boolean) {
        context.vitDatingDataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETE] = complete
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vitDatingDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.key
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.vitDatingDataStore.edit { prefs ->
            prefs[KEY_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun clear() {
        context.vitDatingDataStore.edit { it.clear() }
    }

    private companion object {
        val KEY_ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }
}
