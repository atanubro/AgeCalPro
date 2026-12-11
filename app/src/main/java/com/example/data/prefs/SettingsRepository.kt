package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.calendar.LeapDayConvention
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val languageCode: String = "en",
    val saveHistoryEnabled: Boolean = true,
    val leapDayConvention: LeapDayConvention = LeapDayConvention.FEB_28,
    val largeTextMode: Boolean = false
)

private val Context.ageCalcDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "agecalc_pro_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val SAVE_HISTORY = booleanPreferencesKey("save_history_enabled")
        val LEAP_DAY_CONVENTION = stringPreferencesKey("leap_day_convention")
        val LARGE_TEXT_MODE = booleanPreferencesKey("large_text_mode")
    }

    val settingsFlow: Flow<UserSettings> = context.ageCalcDataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { AppThemeMode.valueOf(it) }.getOrNull()
            } ?: AppThemeMode.SYSTEM,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            saveHistoryEnabled = prefs[Keys.SAVE_HISTORY] ?: true,
            leapDayConvention = prefs[Keys.LEAP_DAY_CONVENTION]?.let {
                runCatching { LeapDayConvention.valueOf(it) }.getOrNull()
            } ?: LeapDayConvention.FEB_28,
            largeTextMode = prefs[Keys.LARGE_TEXT_MODE] ?: false
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.ageCalcDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguageCode(code: String) {
        context.ageCalcDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setSaveHistoryEnabled(enabled: Boolean) {
        context.ageCalcDataStore.edit { it[Keys.SAVE_HISTORY] = enabled }
    }

    suspend fun setLeapDayConvention(convention: LeapDayConvention) {
        context.ageCalcDataStore.edit { it[Keys.LEAP_DAY_CONVENTION] = convention.name }
    }

    suspend fun setLargeTextMode(enabled: Boolean) {
        context.ageCalcDataStore.edit { it[Keys.LARGE_TEXT_MODE] = enabled }
    }
}
