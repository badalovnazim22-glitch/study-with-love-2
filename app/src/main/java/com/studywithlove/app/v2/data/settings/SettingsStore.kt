package com.studywithlove.app.v2.data.settings

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

data class ReminderSettings(val enabled: Boolean, val hour: Int, val minute: Int, val weekdaysOnly: Boolean, val days: Set<Int>)

class SettingsStore(private val context: Context) {
    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val accentThemeKey = stringPreferencesKey("accent_theme")
    private val reminderWeekdaysOnlyKey = booleanPreferencesKey("reminder_weekdays_only")
    private val remindersKey = booleanPreferencesKey("study_reminders")
    private val hapticsKey = booleanPreferencesKey("haptics_enabled")
    private val soundEffectsKey = booleanPreferencesKey("sound_effects_enabled")
    private val defaultSessionMinutesKey = androidx.datastore.preferences.core.intPreferencesKey("default_session_minutes")
    private val reminderHourKey = androidx.datastore.preferences.core.intPreferencesKey("reminder_hour")
    private val reminderMinuteKey = androidx.datastore.preferences.core.intPreferencesKey("reminder_minute")
    private val reminderDaysKey = stringPreferencesKey("reminder_days")
    private val deadlineReminderHourKey = androidx.datastore.preferences.core.intPreferencesKey("deadline_reminder_hour")
    private val deadlineReminderMinuteKey = androidx.datastore.preferences.core.intPreferencesKey("deadline_reminder_minute")
    private val deadlineRemindersEnabledKey = booleanPreferencesKey("deadline_reminders_enabled")
    private val followsSystemDarkTheme =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val darkTheme: Flow<Boolean> = context.settingsDataStore.data.map { it[darkThemeKey] ?: followsSystemDarkTheme }
    val accentTheme: Flow<String> = context.settingsDataStore.data.map { it[accentThemeKey] ?: "blue" }
    val reminderWeekdaysOnly: Flow<Boolean> = context.settingsDataStore.data.map { it[reminderWeekdaysOnlyKey] ?: false }
    val studyReminders: Flow<Boolean> = context.settingsDataStore.data.map { it[remindersKey] ?: false }
    val hapticsEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[hapticsKey] ?: true }
    val soundEffectsEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[soundEffectsKey] ?: true }
    val defaultSessionMinutes: Flow<Int> = context.settingsDataStore.data.map { it[defaultSessionMinutesKey] ?: 25 }
    val reminderHour: Flow<Int> = context.settingsDataStore.data.map { it[reminderHourKey] ?: 18 }
    val reminderMinute: Flow<Int> = context.settingsDataStore.data.map { it[reminderMinuteKey] ?: 0 }
    val deadlineReminderHour: Flow<Int> = context.settingsDataStore.data.map { it[deadlineReminderHourKey] ?: 9 }
    val deadlineReminderMinute: Flow<Int> = context.settingsDataStore.data.map { it[deadlineReminderMinuteKey] ?: 0 }
    val deadlineRemindersEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[deadlineRemindersEnabledKey] ?: true }
    val reminderDays: Flow<Set<Int>> = context.settingsDataStore.data.map { preferences ->
        preferences[reminderDaysKey]?.split(",")?.mapNotNull { it.toIntOrNull()?.takeIf { day -> day in 1..7 } }?.toSet()
            ?: if (preferences[reminderWeekdaysOnlyKey] == true) setOf(2, 3, 4, 5, 6) else setOf(1, 2, 3, 4, 5, 6, 7)
    }

    suspend fun readReminderSettings(): ReminderSettings {
        val preferences = context.settingsDataStore.data.first()
        return ReminderSettings(
            enabled = preferences[remindersKey] ?: false,
            hour = preferences[reminderHourKey] ?: 18,
            minute = preferences[reminderMinuteKey] ?: 0,
            weekdaysOnly = preferences[reminderWeekdaysOnlyKey] ?: false,
            days = preferences[reminderDaysKey]?.split(",")?.mapNotNull { it.toIntOrNull()?.takeIf { day -> day in 1..7 } }?.toSet()
                ?: if (preferences[reminderWeekdaysOnlyKey] == true) setOf(2, 3, 4, 5, 6) else setOf(1, 2, 3, 4, 5, 6, 7)
        )
    }

    suspend fun setAccentTheme(value: String) {
        val allowed = setOf("blue", "violet", "mint", "rose", "peach", "gold")
        context.settingsDataStore.edit { it[accentThemeKey] = value.takeIf { it in allowed } ?: "blue" }
    }

    suspend fun setReminderDays(days: Set<Int>) {
        val validDays = days.filter { it in 1..7 }.toSortedSet()
        context.settingsDataStore.edit { it[reminderDaysKey] = validDays.joinToString(",") }
    }

    suspend fun setReminderWeekdaysOnly(enabled: Boolean) {
        context.settingsDataStore.edit { it[reminderWeekdaysOnlyKey] = enabled }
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

    suspend fun readDeadlineRemindersEnabled(): Boolean = context.settingsDataStore.data.first()[deadlineRemindersEnabledKey] ?: true

    suspend fun readDeadlineReminderTime(): Pair<Int, Int> {
        val preferences = context.settingsDataStore.data.first()
        return (preferences[deadlineReminderHourKey] ?: 9) to (preferences[deadlineReminderMinuteKey] ?: 0)
    }

    suspend fun setDeadlineRemindersEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[deadlineRemindersEnabledKey] = enabled }
    }

    suspend fun setDeadlineReminderTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit {
            it[deadlineReminderHourKey] = hour.coerceIn(0, 23)
            it[deadlineReminderMinuteKey] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setDefaultSessionMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[defaultSessionMinutesKey] = minutes.coerceIn(15, 45) }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[soundEffectsKey] = enabled }
    }
}
