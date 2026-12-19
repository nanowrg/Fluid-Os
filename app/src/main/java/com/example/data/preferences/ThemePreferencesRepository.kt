package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.FluidThemeStyle
import com.example.ui.theme.ThemeAppearanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.fluidDataStore: DataStore<Preferences> by preferencesDataStore(name = "fluid_os_prefs")

data class UserVisualPreferences(
    val themeStyle: FluidThemeStyle = FluidThemeStyle.EXPRESSIVE,
    val appearanceMode: ThemeAppearanceMode = ThemeAppearanceMode.AUTO,
    val smartRemindersAutoSchedule: Boolean = true,
    val googleTasksEnabled: Boolean = false
)

class ThemePreferencesRepository(context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val SMART_REMINDERS_AUTO = booleanPreferencesKey("smart_reminders_auto")
        val GOOGLE_TASKS_ENABLED = booleanPreferencesKey("google_tasks_enabled")
    }

    val preferencesFlow: Flow<UserVisualPreferences> = appContext.fluidDataStore.data.map { prefs ->
        UserVisualPreferences(
            themeStyle = FluidThemeStyle.fromId(prefs[Keys.THEME_STYLE]),
            appearanceMode = ThemeAppearanceMode.fromId(prefs[Keys.APPEARANCE_MODE]),
            smartRemindersAutoSchedule = prefs[Keys.SMART_REMINDERS_AUTO] ?: true,
            googleTasksEnabled = prefs[Keys.GOOGLE_TASKS_ENABLED] ?: false
        )
    }

    suspend fun setThemeStyle(style: FluidThemeStyle) {
        appContext.fluidDataStore.edit { prefs ->
            prefs[Keys.THEME_STYLE] = style.id
        }
    }

    suspend fun setAppearanceMode(mode: ThemeAppearanceMode) {
        appContext.fluidDataStore.edit { prefs ->
            prefs[Keys.APPEARANCE_MODE] = mode.id
        }
    }

    suspend fun setSmartRemindersAutoSchedule(enabled: Boolean) {
        appContext.fluidDataStore.edit { prefs ->
            prefs[Keys.SMART_REMINDERS_AUTO] = enabled
        }
    }

    suspend fun setGoogleTasksEnabled(enabled: Boolean) {
        appContext.fluidDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_TASKS_ENABLED] = enabled
        }
    }
}
