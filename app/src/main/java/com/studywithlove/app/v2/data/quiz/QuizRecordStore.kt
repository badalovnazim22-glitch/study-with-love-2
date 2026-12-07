package com.studywithlove.app.v2.data.quiz

import android.content.Context
import androidx.room.withTransaction
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.QuizHistoryEntity
import com.studywithlove.app.v2.data.database.QuizMistakeEntity
import com.studywithlove.app.v2.data.database.QuizRecordEntity
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.database.StudyActivityDayEntity
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

internal val Context.quizProgressDataStore by preferencesDataStore(name = "quiz_progress")

class QuizRecordStore(context: Context) {
    private val appContext = context.applicationContext
    private val totalExperienceKey = intPreferencesKey("total_experience")
    private val mathExperienceKey = intPreferencesKey("math_experience")
    private val englishExperienceKey = intPreferencesKey("english_experience")

    private val database = StudyDatabase.get(context)
    private val migrator = LegacyDataStoreMigrator(context.applicationContext, database)

    val recentHistory: Flow<List<QuizHistoryEntity>> = database.quizHistoryDao().observeRecent()
    suspend fun saveHistory(history: QuizHistoryEntity) {
        database.withTransaction {
            val activityDate = Instant.ofEpochMilli(history.completedAtEpochMillis)
                .atZone(ZoneId.systemDefault()).toLocalDate()
            database.studySessionDao().recordActivityDay(StudyActivityDayEntity(activityDate.toString()))
            database.quizHistoryDao().insert(history)
            database.quizHistoryDao().keepNewest(MAX_HISTORY_ENTRIES)
        }
    }

    fun mistakesForSubject(subject: String): Flow<List<QuizMistakeEntity>> =
        database.quizMistakeDao().observeOpenBySubject(subject)

    suspend fun saveMistake(mistake: QuizMistakeEntity) {
        val inserted = database.quizMistakeDao().insert(mistake)
        if (inserted == -1L) {
            database.quizMistakeDao().incrementExisting(
                mistake.subject, mistake.difficulty, mistake.prompt,
                mistake.chosenAnswer, mistake.lastWrongAtEpochMillis
            )
        }
        database.quizMistakeDao().keepMostRelevant(MAX_MISTAKE_ENTRIES)
    }

    suspend fun resolveMistake(id: Long) {
        database.quizMistakeDao().markResolved(id)
    }

    val totalExperience: Flow<Int> = appContext.quizProgressDataStore.data.map { preferences ->
        preferences[totalExperienceKey] ?: 0
    }

    fun experienceForSubject(subject: String): Flow<Int> {
        val key = if (subject.equals("MATH", ignoreCase = true)) mathExperienceKey else englishExperienceKey
        return appContext.quizProgressDataStore.data.map { preferences -> preferences[key] ?: 0 }
    }

    suspend fun addExperience(subject: String, points: Int) {
        if (points <= 0) return
        val subjectKey = if (subject.equals("MATH", ignoreCase = true)) mathExperienceKey else englishExperienceKey
        appContext.quizProgressDataStore.edit { preferences ->
            preferences[totalExperienceKey] = ((preferences[totalExperienceKey] ?: 0) + points).coerceAtLeast(0)
            preferences[subjectKey] = ((preferences[subjectKey] ?: 0) + points).coerceAtLeast(0)
        }
    }

    suspend fun addExperience(points: Int) {
        if (points <= 0) return
        appContext.quizProgressDataStore.edit { preferences ->
            preferences[totalExperienceKey] = ((preferences[totalExperienceKey] ?: 0) + points).coerceAtLeast(0)
        }
    }
    val bestOverallScore: Flow<Int> = flow {
        migrator.migrateIfNeeded()
        emitAll(database.quizRecordDao().observeRecords().map { records ->
            records.maxOfOrNull { it.bestScore } ?: 0
        })
    }

    fun bestScore(subject: String, difficulty: String): Flow<Int> {
        val normalizedSubject = subject.lowercase()
        val normalizedDifficulty = difficulty.lowercase()
        val key = "best_${normalizedSubject}_${normalizedDifficulty}"
        return flow {
            migrator.migrateIfNeeded()
            emitAll(database.quizRecordDao().observeBestScore(key).map { it ?: 0 })
        }
    }

    suspend fun saveBestScore(subject: String, difficulty: String, score: Int) {
        migrator.migrateIfNeeded()
        val normalizedSubject = subject.uppercase()
        val normalizedDifficulty = difficulty.uppercase()
        val key = "best_${normalizedSubject.lowercase()}_${normalizedDifficulty.lowercase()}"
        database.withTransaction {
            val current = database.quizRecordDao().getRecord(key)
            if (score > (current?.bestScore ?: 0)) {
                database.quizRecordDao().saveRecord(
                    QuizRecordEntity(key, normalizedSubject, normalizedDifficulty, score.coerceAtLeast(0))
                )
            }
        }
    }
    private companion object {
        const val MAX_HISTORY_ENTRIES = 100
        const val MAX_MISTAKE_ENTRIES = 200
    }
}
