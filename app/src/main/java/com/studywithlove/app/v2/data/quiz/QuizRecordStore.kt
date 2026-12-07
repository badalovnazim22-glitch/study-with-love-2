package com.studywithlove.app.v2.data.quiz

import android.content.Context
import androidx.room.withTransaction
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

internal const val MISTAKE_REVIEW_DAY_MILLIS = 86_400_000L

internal fun mistakeReviewIntervalMillis(reviewLevel: Int): Long = when (reviewLevel.coerceIn(0, 4)) {
    0 -> MISTAKE_REVIEW_DAY_MILLIS
    1 -> 3 * MISTAKE_REVIEW_DAY_MILLIS
    2 -> 7 * MISTAKE_REVIEW_DAY_MILLIS
    3 -> 14 * MISTAKE_REVIEW_DAY_MILLIS
    else -> 30 * MISTAKE_REVIEW_DAY_MILLIS
}

internal fun nextMistakeReviewAt(nowEpochMillis: Long, reviewLevel: Int): Long =
    nowEpochMillis + mistakeReviewIntervalMillis(reviewLevel)

internal fun updatedExperiencePoints(current: Int, earned: Int): Int {
    if (earned <= 0) return current.coerceAtLeast(0)
    return (current.coerceAtLeast(0).toLong() + earned.toLong())
        .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}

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
                mistake.chosenAnswer, mistake.lastWrongAtEpochMillis,
                nextMistakeReviewAt(mistake.lastWrongAtEpochMillis, 0)
            )
        }
        database.quizMistakeDao().keepMostRelevant(MAX_MISTAKE_ENTRIES)
    }

    suspend fun resolveMistake(id: Long) {
        database.quizMistakeDao().markResolved(id)
    }

    suspend fun recordCorrectReview(id: Long, nowEpochMillis: Long = System.currentTimeMillis()) {
        val mistake = database.quizMistakeDao().getById(id) ?: return
        if (mistake.isResolved) return
        val nextLevel = (mistake.reviewLevel + 1).coerceAtMost(5)
        val completed = nextLevel >= 5
        database.quizMistakeDao().updateReviewProgress(
            id = id,
            reviewLevel = nextLevel,
            nextReviewAt = if (completed) nowEpochMillis else nextMistakeReviewAt(nowEpochMillis, nextLevel),
            isResolved = completed
        )
    }

    val totalExperience: Flow<Int> = flow {
        migrator.migrateIfNeeded()
        emitAll(database.quizExperienceDao().observePoints("TOTAL").map { it ?: 0 })
    }

    fun experienceForSubject(subject: String): Flow<Int> {
        val key = if (subject.equals("MATH", ignoreCase = true)) "MATH" else "ENGLISH"
        return flow {
            migrator.migrateIfNeeded()
            emitAll(database.quizExperienceDao().observePoints(key).map { it ?: 0 })
        }
    }

    suspend fun addExperience(subject: String, points: Int) {
        if (points <= 0) return
        migrator.migrateIfNeeded()
        val subjectKey = if (subject.equals("MATH", ignoreCase = true)) "MATH" else "ENGLISH"
        database.withTransaction {
            val dao = database.quizExperienceDao()
            val total = updatedExperiencePoints(dao.getPoints("TOTAL") ?: 0, points)
            val subjectTotal = updatedExperiencePoints(dao.getPoints(subjectKey) ?: 0, points)
            dao.save(com.studywithlove.app.v2.data.database.QuizExperienceEntity("TOTAL", total))
            dao.save(com.studywithlove.app.v2.data.database.QuizExperienceEntity(subjectKey, subjectTotal))
        }
    }

    suspend fun addExperience(points: Int) {
        if (points <= 0) return
        migrator.migrateIfNeeded()
        database.withTransaction {
            val dao = database.quizExperienceDao()
            val total = ((dao.getPoints("TOTAL") ?: 0).toLong() + points).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            dao.save(com.studywithlove.app.v2.data.database.QuizExperienceEntity("TOTAL", total))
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
