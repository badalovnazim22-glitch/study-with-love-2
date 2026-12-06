package com.studywithlove.app.v2.data.study

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.studyStatsDataStore by preferencesDataStore(name = "study_stats")

class StudyStatsStore(context: Context) {
    private val dataStore: DataStore<Preferences> =
        context.applicationContext.studyStatsDataStore

    val completedSessions: Flow<Int> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences[COMPLETED_SESSIONS] ?: 0 }

    suspend fun recordCompletedSession() {
        dataStore.edit { preferences ->
            val current = preferences[COMPLETED_SESSIONS] ?: 0
            preferences[COMPLETED_SESSIONS] = current + 1
        }
    }

    private companion object {
        val COMPLETED_SESSIONS = intPreferencesKey("completed_sessions")
    }
}
