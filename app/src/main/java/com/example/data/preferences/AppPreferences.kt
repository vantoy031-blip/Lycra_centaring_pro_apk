package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.KeyDensity
import com.example.performance.PerformanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lycra_settings")

data class UserSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val confirmBeforeClear: Boolean = false,
    val keyDensity: KeyDensity = KeyDensity.COMPACT,
    val autoLandscape: Boolean = true,
    val language: AppLanguage = AppLanguage.BANGLA,
    val introEnabled: Boolean = true,
    val performanceMode: PerformanceMode = PerformanceMode.AUTO
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val CONFIRM_BEFORE_CLEAR = booleanPreferencesKey("confirm_before_clear")
        val KEY_DENSITY = stringPreferencesKey("key_density")
        val AUTO_LANDSCAPE = booleanPreferencesKey("auto_landscape")
        val LANGUAGE = stringPreferencesKey("app_language")
        val INTRO_ENABLED = booleanPreferencesKey("intro_enabled")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            confirmBeforeClear = prefs[Keys.CONFIRM_BEFORE_CLEAR] ?: false,
            keyDensity = KeyDensity.fromStored(prefs[Keys.KEY_DENSITY] ?: KeyDensity.COMPACT.name),
            autoLandscape = prefs[Keys.AUTO_LANDSCAPE] ?: true,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            introEnabled = prefs[Keys.INTRO_ENABLED] ?: true,
            performanceMode = PerformanceMode.fromStored(prefs[Keys.PERFORMANCE_MODE])
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setConfirmBeforeClear(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CONFIRM_BEFORE_CLEAR] = enabled }
    }

    suspend fun setKeyDensity(density: KeyDensity) {
        context.dataStore.edit { it[Keys.KEY_DENSITY] = density.name }
    }

    suspend fun setAutoLandscape(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_LANDSCAPE] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setIntroEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.INTRO_ENABLED] = enabled }
    }

    suspend fun setPerformanceMode(mode: PerformanceMode) {
        context.dataStore.edit { it[Keys.PERFORMANCE_MODE] = mode.name }
    }
}
