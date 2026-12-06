package com.studywithlove.app.v2.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

class SettingsStore(private val context: Context) {
    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val remindersKey = booleanPreferencesKey("study_reminders")
    private val hapticsKey = booleanPreferencesKey("haptics_enabled")
    private val soundEffectsKey = booleanPreferencesKey("sound_effects_enabled")
    private val defaultSessionMinutesKey = androidx.datastore.preferences.core.intPreferencesKey("default_session_minutes")

    val darkTheme: Flow<Boolean> = context.settingsDataStore.data.map { it[darkThemeKey] ?: true }
    val studyReminders: Flow<Boolean> = context.settingsDataStore.data.map { it[remindersKey] ?: false }
    val hapticsEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[hapticsKey] ?: true }
    val soundEffectsEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[soundEffectsKey] ?: true }
    val defaultSessionMinutes: Flow<Int> = context.settingsDataStore.data.map { it[defaultSessionMinutesKey] ?: 25 }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsDataStore.edit { it[darkThemeKey] = enabled }
    }

    suspend fun setStudyReminders(enabled: Boolean) {
        context.settingsDataStore.edit { it[remindersKey] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[hapticsKey] = enabled }
    }

    suspend fun setDefaultSessionMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[defaultSessionMinutesKey] = minutes.coerceIn(15, 45) }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[soundEffectsKey] = enabled }
    }
}
