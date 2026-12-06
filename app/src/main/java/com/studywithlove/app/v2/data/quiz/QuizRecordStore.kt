package com.studywithlove.app.v2.data.quiz

import android.content.Context
import androidx.room.withTransaction
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.QuizRecordEntity
import com.studywithlove.app.v2.data.database.StudyDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class QuizRecordStore(context: Context) {
    private val database = StudyDatabase.get(context)
    private val migrator = LegacyDataStoreMigrator(context.applicationContext, database)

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
}
