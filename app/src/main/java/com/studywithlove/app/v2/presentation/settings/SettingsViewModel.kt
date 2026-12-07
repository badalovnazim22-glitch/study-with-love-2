package com.studywithlove.app.v2.presentation.settings

import android.app.Application
import android.content.res.Configuration
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.studywithlove.app.v2.data.settings.SettingsStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SettingsStore(application)
    private val systemDark = (application.resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val darkTheme = store.darkTheme.stateIn(viewModelScope, SharingStarted.Eagerly, systemDark)
    val accentTheme = store.accentTheme.stateIn(viewModelScope, SharingStarted.Eagerly, "blue")
    val reminderWeekdaysOnly = store.reminderWeekdaysOnly.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val reminderDays = store.reminderDays.stateIn(viewModelScope, SharingStarted.Eagerly, setOf(1, 2, 3, 4, 5, 6, 7))
    val studyReminders = store.studyReminders.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val hapticsEnabled = store.hapticsEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val soundEffectsEnabled = store.soundEffectsEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val defaultSessionMinutes = store.defaultSessionMinutes.stateIn(viewModelScope, SharingStarted.Eagerly, 25)
    val reminderHour = store.reminderHour.stateIn(viewModelScope, SharingStarted.Eagerly, 18)
    val reminderMinute = store.reminderMinute.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val deadlineReminderHour = store.deadlineReminderHour.stateIn(viewModelScope, SharingStarted.Eagerly, 9)
    val deadlineReminderMinute = store.deadlineReminderMinute.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val deadlineRemindersEnabled = store.deadlineRemindersEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { store.setDarkTheme(enabled) }
    fun setAccentTheme(value: String) = viewModelScope.launch { store.setAccentTheme(value) }
    fun setReminderWeekdaysOnly(enabled: Boolean) = viewModelScope.launch { store.setReminderWeekdaysOnly(enabled) }
    fun setReminderDays(days: Set<Int>) = viewModelScope.launch { store.setReminderDays(days) }
    fun setStudyReminders(enabled: Boolean) = viewModelScope.launch { store.setStudyReminders(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { store.setHapticsEnabled(enabled) }
    fun setSoundEffectsEnabled(enabled: Boolean) = viewModelScope.launch { store.setSoundEffectsEnabled(enabled) }
    fun setDefaultSessionMinutes(minutes: Int) = viewModelScope.launch { store.setDefaultSessionMinutes(minutes) }
    fun setReminderTime(hour: Int, minute: Int) = viewModelScope.launch { store.setReminderTime(hour, minute) }
    fun setDeadlineReminderTime(hour: Int, minute: Int) = viewModelScope.launch { store.setDeadlineReminderTime(hour, minute) }
    fun setDeadlineRemindersEnabled(enabled: Boolean) = viewModelScope.launch { store.setDeadlineRemindersEnabled(enabled) }
}
