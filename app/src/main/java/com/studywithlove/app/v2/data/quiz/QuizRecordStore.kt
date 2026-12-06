package com.studywithlove.app.v2.data.quiz

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.quizRecordsDataStore: DataStore<Preferences> by preferencesDataStore(name = "quiz_records")

class QuizRecordStore(private val context: Context) {
    val bestOverallScore: Flow<Int> = context.quizRecordsDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences ->
            preferences.asMap()
                .filterKeys { it.name.startsWith("best_") }
                .values
                .filterIsInstance<Int>()
                .maxOrNull() ?: 0
        }

    fun bestScore(subject: String, difficulty: String): Flow<Int> {
        val key = intPreferencesKey("best_${subject.lowercase()}_${difficulty.lowercase()}")
        return context.quizRecordsDataStore.data
            .catch { error ->
                if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
                else throw error
            }
            .map { preferences -> preferences[key] ?: 0 }
    }

    suspend fun saveBestScore(subject: String, difficulty: String, score: Int) {
        val key = intPreferencesKey("best_${subject.lowercase()}_${difficulty.lowercase()}")
        context.quizRecordsDataStore.edit { preferences ->
            val current = preferences[key] ?: 0
            if (score > current) preferences[key] = score
        }
    }
}
