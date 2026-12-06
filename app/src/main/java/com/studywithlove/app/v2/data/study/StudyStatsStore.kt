package com.studywithlove.app.v2.data.study

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.studyStatsDataStore by preferencesDataStore(name = "study_stats")

class StudyStatsStore(context: Context) {
    private val dataStore: DataStore<Preferences> =
        context.applicationContext.studyStatsDataStore

    val completedSessions: Flow<Int> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences[COMPLETED_SESSIONS] ?: 0 }

    val currentStreak: Flow<Int> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            val lastDate = preferences[LAST_STUDY_DATE]?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }
            val today = LocalDate.now()
            val yesterday = today.minusDays(1)
            val savedStreak = preferences[CURRENT_STREAK] ?: 0
            when (lastDate) {
                today, yesterday -> savedStreak
                else -> 0
            }
        }

    val longestStreak: Flow<Int> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences[LONGEST_STREAK] ?: 0 }

    suspend fun recordCompletedSession() {
        dataStore.edit { preferences ->
            val current = preferences[COMPLETED_SESSIONS] ?: 0
            preferences[COMPLETED_SESSIONS] = current + 1

            val today = LocalDate.now()
            val lastDate = preferences[LAST_STUDY_DATE]?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }
            val currentStreak = preferences[CURRENT_STREAK] ?: 0
            val nextStreak = when {
                lastDate == today -> currentStreak
                lastDate == today.minusDays(1) -> currentStreak + 1
                else -> 1
            }
            preferences[CURRENT_STREAK] = nextStreak
            preferences[LONGEST_STREAK] = maxOf(preferences[LONGEST_STREAK] ?: 0, nextStreak)
            preferences[LAST_STUDY_DATE] = today.toString()
        }
    }

    private companion object {
        val COMPLETED_SESSIONS = intPreferencesKey("completed_sessions")
        val CURRENT_STREAK = intPreferencesKey("current_streak")
        val LONGEST_STREAK = intPreferencesKey("longest_streak")
        val LAST_STUDY_DATE = stringPreferencesKey("last_study_date")
    }
}
