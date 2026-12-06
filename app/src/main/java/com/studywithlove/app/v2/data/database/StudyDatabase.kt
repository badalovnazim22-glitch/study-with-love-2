package com.studywithlove.app.v2.data.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.time.Instant

@Entity(tableName = "study_stats")
data class StudyStatsEntity(
    @PrimaryKey val id: Int = 1,
    val completedSessions: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastStudyDate: String? = null
)

@Entity(tableName = "quiz_records")
data class QuizRecordEntity(
    @PrimaryKey val recordKey: String,
    val subject: String,
    val difficulty: String,
    val bestScore: Int
)

@Entity(tableName = "migration_state")
data class MigrationStateEntity(
    @PrimaryKey val key: String,
    val completedAtEpochMillis: Long
)

@Dao
interface StudyStatsDao {
    @Query("SELECT * FROM study_stats WHERE id = 1 LIMIT 1")
    fun observeStats(): kotlinx.coroutines.flow.Flow<StudyStatsEntity?>

    @Query("SELECT * FROM study_stats WHERE id = 1 LIMIT 1")
    suspend fun getStats(): StudyStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveStats(stats: StudyStatsEntity)
}

@Dao
interface QuizRecordDao {
    @Query("SELECT * FROM quiz_records ORDER BY bestScore DESC")
    fun observeRecords(): kotlinx.coroutines.flow.Flow<List<QuizRecordEntity>>

    @Query("SELECT bestScore FROM quiz_records WHERE recordKey = :recordKey LIMIT 1")
    fun observeBestScore(recordKey: String): kotlinx.coroutines.flow.Flow<Int?>

    @Query("SELECT * FROM quiz_records WHERE recordKey = :recordKey LIMIT 1")
    suspend fun getRecord(recordKey: String): QuizRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRecord(record: QuizRecordEntity)
}

@Dao
interface MigrationStateDao {
    @Query("SELECT EXISTS(SELECT 1 FROM migration_state WHERE `key` = :key)")
    suspend fun isComplete(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markComplete(state: MigrationStateEntity)
}

@Database(
    entities = [StudyStatsEntity::class, QuizRecordEntity::class, MigrationStateEntity::class],
    version = 1,
    exportSchema = false
)
abstract class StudyDatabase : RoomDatabase() {
    abstract fun studyStatsDao(): StudyStatsDao
    abstract fun quizRecordDao(): QuizRecordDao
    abstract fun migrationStateDao(): MigrationStateDao

    companion object {
        @Volatile private var INSTANCE: StudyDatabase? = null

        fun get(context: Context): StudyDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                StudyDatabase::class.java,
                "study_with_love_v2.db"
            ).build().also { INSTANCE = it }
        }
    }
}

private val Context.legacyStudyStats by preferencesDataStore(name = "study_stats")
private val Context.legacyQuizRecords by preferencesDataStore(name = "quiz_records")

/**
 * Copies the old Preferences DataStore values exactly once.
 * The source stores are intentionally retained: if migration fails, the next launch retries.
 * The completion marker is committed in the same Room transaction as the copied rows.
 */
class LegacyDataStoreMigrator(private val context: Context, private val database: StudyDatabase) {
    suspend fun migrateIfNeeded() {
        val migrationKey = "legacy_datastore_v1"
        if (database.migrationStateDao().isComplete(migrationKey)) return

        val statsPreferences = context.legacyStudyStats.data.first()
        val quizPreferences = context.legacyQuizRecords.data.first()

        database.withTransaction {
            if (database.migrationStateDao().isComplete(migrationKey)) return@withTransaction

            val completed = statsPreferences[intPreferencesKey("completed_sessions")] ?: 0
            val currentStreak = statsPreferences[intPreferencesKey("current_streak")] ?: 0
            val longestStreak = statsPreferences[intPreferencesKey("longest_streak")] ?: 0
            val lastDate = statsPreferences[stringPreferencesKey("last_study_date")]
            database.studyStatsDao().saveStats(
                StudyStatsEntity(
                    completedSessions = completed.coerceAtLeast(0),
                    currentStreak = currentStreak.coerceAtLeast(0),
                    longestStreak = longestStreak.coerceAtLeast(0),
                    lastStudyDate = lastDate
                )
            )

            quizPreferences.asMap().forEach { (key, value) ->
                val name = key.name
                val score = value as? Int ?: return@forEach
                if (!name.startsWith("best_")) return@forEach
                val parts = name.removePrefix("best_").split('_')
                if (parts.size < 2) return@forEach
                val subject = parts.first().uppercase()
                val difficulty = parts.last().uppercase()
                val recordKey = "best_${subject.lowercase()}_${difficulty.lowercase()}"
                database.quizRecordDao().saveRecord(
                    QuizRecordEntity(recordKey, subject, difficulty, score.coerceAtLeast(0))
                )
            }

            database.migrationStateDao().markComplete(
                MigrationStateEntity(migrationKey, Instant.now().toEpochMilli())
            )
        }
    }
}
