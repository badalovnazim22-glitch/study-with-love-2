package com.studywithlove.app.v2.data.settings

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

data class ReminderSettings(val enabled: Boolean, val hour: Int, val minute: Int)

class SettingsStore(private val context: Context) {
    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val remindersKey = booleanPreferencesKey("study_reminders")
    private val hapticsKey = booleanPreferencesKey("haptics_enabled")
    private val soundEffectsKey = booleanPreferencesKey("sound_effects_enabled")
    private val defaultSessionMinutesKey = androidx.datastore.preferences.core.intPreferencesKey("default_session_minutes")
    private val reminderHourKey = androidx.datastore.preferences.core.intPreferencesKey("reminder_hour")
    private val reminderMinuteKey = androidx.datastore.preferences.core.intPreferencesKey("reminder_minute")
    private val followsSystemDarkTheme =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val darkTheme: Flow<Boolean> = context.settingsDataStore.data.map { it[darkThemeKey] ?: followsSystemDarkTheme }
    val studyReminders: Flow<Boolean> = context.settingsDataStore.data.map { it[remindersKey] ?: false }
    val hapticsEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[hapticsKey] ?: true }
    val soundEffectsEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[soundEffectsKey] ?: true }
    val defaultSessionMinutes: Flow<Int> = context.settingsDataStore.data.map { it[defaultSessionMinutesKey] ?: 25 }
    val reminderHour: Flow<Int> = context.settingsDataStore.data.map { it[reminderHourKey] ?: 18 }
    val reminderMinute: Flow<Int> = context.settingsDataStore.data.map { it[reminderMinuteKey] ?: 0 }

    suspend fun readReminderSettings(): ReminderSettings {
        val preferences = context.settingsDataStore.data.first()
        return ReminderSettings(
            enabled = preferences[remindersKey] ?: false,
            hour = preferences[reminderHourKey] ?: 18,
            minute = preferences[reminderMinuteKey] ?: 0
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsDataStore.edit { it[darkThemeKey] = enabled }
    }

    suspend fun setStudyReminders(enabled: Boolean) {
        context.settingsDataStore.edit { it[remindersKey] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[hapticsKey] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit {
            it[reminderHourKey] = hour.coerceIn(0, 23)
            it[reminderMinuteKey] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setDefaultSessionMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[defaultSessionMinutesKey] = minutes.coerceIn(15, 45) }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[soundEffectsKey] = enabled }
    }
}
