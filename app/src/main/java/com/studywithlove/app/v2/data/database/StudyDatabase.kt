package com.studywithlove.app.v2.data.database

import android.content.Context
import androidx.room.Dao
import androidx.room.ColumnInfo
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Index
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.withTransaction
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.studywithlove.app.v2.data.quiz.quizProgressDataStore
import com.studywithlove.app.v2.presentation.study.lessonsDataStore
import org.json.JSONArray
import android.util.Base64
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.time.Instant

@Entity(tableName = "study_stats")
data class StudyStatsEntity(
    @PrimaryKey val id: Int = 1,
    val completedSessions: Int = 0,
    val lastStudyDate: String? = null
)

@Entity(tableName = "quiz_records")
data class QuizRecordEntity(
    @PrimaryKey val recordKey: String,
    val subject: String,
    val difficulty: String,
    val bestScore: Int
)

@Entity(tableName = "planner_tasks")
data class PlannerTaskEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val isCompleted: Boolean,
    val dueAtEpochMillis: Long? = null,
    val subject: String = "Без предмета",
    val lessonId: Long? = null
)

@Entity(tableName = "study_activity_days")
data class StudyActivityDayEntity(@PrimaryKey val localDate: String)

@Entity(tableName = "study_sessions", indices = [Index(value = ["completedAtEpochMillis"])])
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val completedAtEpochMillis: Long,
    val durationMinutes: Int = 25,
    val subject: String = "Без предмета",
    val taskId: Long? = null,
    val lessonId: Long? = null
)

@Entity(tableName = "quiz_history", indices = [Index(value = ["completedAtEpochMillis"])])
data class QuizHistoryEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val subject: String, val mode: String, val difficulty: String, val score: Int, val totalQuestions: Int, val correctAnswers: Int, val wrongAnswers: Int, val accuracy: Int, val elapsedSeconds: Int, val completedAtEpochMillis: Long)

@Entity(
    tableName = "quiz_mistakes",
    indices = [Index(value = ["subject", "difficulty", "prompt"], unique = true)]
)
data class QuizMistakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val difficulty: String,
    val prompt: String,
    val optionsJson: String,
    val correctAnswer: String,
    val chosenAnswer: String,
    val wrongCount: Int = 1,
    val lastWrongAtEpochMillis: Long,
    val isResolved: Boolean = false,
    @ColumnInfo(defaultValue = "0") val nextReviewAtEpochMillis: Long = lastWrongAtEpochMillis + 86_400_000L,
    @ColumnInfo(defaultValue = "0") val reviewLevel: Int = 0
)


@Entity(tableName = "study_lessons")
data class StudyLessonEntity(@PrimaryKey val id: Long, val title: String, val topicsJson: String)

@Entity(tableName = "exam_goals")
data class ExamGoalEntity(
    @PrimaryKey val id: Long, val title: String, val examDay: Long,
    val createdDay: Long, val progress: Float, val isMain: Boolean
)

@Entity(tableName = "exam_topics")
data class ExamTopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String, val completed: Boolean
)

@Entity(tableName = "quiz_experience")
data class QuizExperienceEntity(@PrimaryKey val subject: String, val points: Int)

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

    @Query("DELETE FROM study_stats")
    suspend fun clear()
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

    @Query("SELECT * FROM quiz_records ORDER BY recordKey ASC")
    suspend fun getAllSnapshot(): List<QuizRecordEntity>

    @Query("DELETE FROM quiz_records")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<QuizRecordEntity>)
}

@Dao
interface PlannerTaskDao {
    @Query("SELECT * FROM planner_tasks ORDER BY id ASC")
    fun observeTasks(): kotlinx.coroutines.flow.Flow<List<PlannerTaskEntity>>

    @Query("SELECT * FROM planner_tasks ORDER BY id ASC")
    suspend fun observeTasksSnapshot(): List<PlannerTaskEntity>

    @Query("SELECT * FROM planner_tasks WHERE isCompleted = 0 ORDER BY dueAtEpochMillis ASC, id ASC")
    fun observeOpenTasks(): kotlinx.coroutines.flow.Flow<List<PlannerTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTask(task: PlannerTaskEntity)

    @Query("DELETE FROM planner_tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("DELETE FROM planner_tasks WHERE isCompleted = 1")
    suspend fun clearCompleted()

    @Query("DELETE FROM planner_tasks")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<PlannerTaskEntity>)
}

data class SubjectStudyMinutes(val subject: String, val totalMinutes: Int)

@Dao
interface StudySessionDao {
    @Query("SELECT completedAtEpochMillis FROM study_sessions WHERE completedAtEpochMillis >= :sinceEpochMillis ORDER BY completedAtEpochMillis ASC")
    fun observeSince(sinceEpochMillis: Long): kotlinx.coroutines.flow.Flow<List<Long>>

    @Insert
    suspend fun insert(session: StudySessionEntity)

    @Query("SELECT localDate FROM study_activity_days ORDER BY localDate ASC")
    fun observeAllStudyActivity(): kotlinx.coroutines.flow.Flow<List<String>>

    @Query("SELECT * FROM study_activity_days ORDER BY localDate ASC")
    suspend fun getAllActivityDays(): List<StudyActivityDayEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun recordActivityDay(day: StudyActivityDayEntity)

    @Query("DELETE FROM study_activity_days")
    suspend fun clearActivityDays()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertActivityDays(days: List<StudyActivityDayEntity>)

    @Query("SELECT * FROM study_sessions ORDER BY completedAtEpochMillis ASC")
    suspend fun getAllSnapshot(): List<StudySessionEntity>

    @Query("SELECT subject, SUM(durationMinutes) AS totalMinutes FROM study_sessions GROUP BY subject ORDER BY totalMinutes DESC")
    fun observeMinutesBySubject(): kotlinx.coroutines.flow.Flow<List<SubjectStudyMinutes>>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM study_sessions WHERE subject = :subject")
    fun observeMinutesForSubject(subject: String): kotlinx.coroutines.flow.Flow<Int>

    @Query("DELETE FROM study_sessions")
    suspend fun clearAll()

    @Insert
    suspend fun insertAll(sessions: List<StudySessionEntity>)
}

@Dao
interface QuizHistoryDao {
    @Query("SELECT * FROM quiz_history ORDER BY completedAtEpochMillis DESC LIMIT 10")
    fun observeRecent(): kotlinx.coroutines.flow.Flow<List<QuizHistoryEntity>>
    @Query("SELECT * FROM quiz_history ORDER BY completedAtEpochMillis ASC")
    suspend fun getAllSnapshot(): List<QuizHistoryEntity>
    @Insert suspend fun insert(history: QuizHistoryEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<QuizHistoryEntity>)
    @Query("DELETE FROM quiz_history")
    suspend fun clearAll()
    @Query("DELETE FROM quiz_history WHERE id NOT IN (SELECT id FROM quiz_history ORDER BY completedAtEpochMillis DESC, id DESC LIMIT :keepCount)")
    suspend fun keepNewest(keepCount: Int)
}

@Dao
interface QuizMistakeDao {
    @Query("SELECT * FROM quiz_mistakes WHERE subject = :subject AND isResolved = 0 ORDER BY wrongCount DESC, lastWrongAtEpochMillis DESC")
    fun observeOpenBySubject(subject: String): kotlinx.coroutines.flow.Flow<List<QuizMistakeEntity>>

    @Query("SELECT * FROM quiz_mistakes ORDER BY lastWrongAtEpochMillis ASC")
    suspend fun getAllSnapshot(): List<QuizMistakeEntity>

    @Query("SELECT * FROM quiz_mistakes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): QuizMistakeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<QuizMistakeEntity>)

    @Query("DELETE FROM quiz_mistakes")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM quiz_mistakes WHERE subject = :subject AND isResolved = 0")
    fun observeOpenCount(subject: String): kotlinx.coroutines.flow.Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(mistake: QuizMistakeEntity): Long

    @Query("UPDATE quiz_mistakes SET wrongCount = wrongCount + 1, chosenAnswer = :chosenAnswer, lastWrongAtEpochMillis = :timestamp, nextReviewAtEpochMillis = :nextReviewAt, reviewLevel = 0, isResolved = 0 WHERE subject = :subject AND difficulty = :difficulty AND prompt = :prompt")
    suspend fun incrementExisting(subject: String, difficulty: String, prompt: String, chosenAnswer: String, timestamp: Long, nextReviewAt: Long)

    @Query("UPDATE quiz_mistakes SET reviewLevel = :reviewLevel, nextReviewAtEpochMillis = :nextReviewAt, isResolved = :isResolved WHERE id = :id")
    suspend fun updateReviewProgress(id: Long, reviewLevel: Int, nextReviewAt: Long, isResolved: Boolean)

    @Query("UPDATE quiz_mistakes SET isResolved = 1 WHERE id = :id")
    suspend fun markResolved(id: Long)

    @Query("DELETE FROM quiz_mistakes WHERE id NOT IN (SELECT id FROM quiz_mistakes ORDER BY isResolved ASC, lastWrongAtEpochMillis DESC, id DESC LIMIT :keepCount)")
    suspend fun keepMostRelevant(keepCount: Int)
}


@Dao
interface StudyLessonDao {
    @Query("SELECT * FROM study_lessons ORDER BY id ASC")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<StudyLessonEntity>>
    @Query("DELETE FROM study_lessons")
    suspend fun clearAll()
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StudyLessonEntity>)
}

@Dao
interface ExamGoalDao {
    @Query("SELECT * FROM exam_goals ORDER BY id ASC")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<ExamGoalEntity>>
    @Query("DELETE FROM exam_goals")
    suspend fun clearAll()
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ExamGoalEntity>)
}

@Dao
interface ExamTopicDao {
    @Query("SELECT * FROM exam_topics ORDER BY id ASC")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<ExamTopicEntity>>
    @Query("DELETE FROM exam_topics")
    suspend fun clearAll()
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ExamTopicEntity>)
}

@Dao
interface QuizExperienceDao {
    @Query("SELECT points FROM quiz_experience WHERE subject = :subject LIMIT 1")
    fun observePoints(subject: String): kotlinx.coroutines.flow.Flow<Int?>
    @Query("SELECT points FROM quiz_experience WHERE subject = :subject LIMIT 1")
    suspend fun getPoints(subject: String): Int?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(item: QuizExperienceEntity)
}

@Dao
interface MigrationStateDao {
    @Query("SELECT EXISTS(SELECT 1 FROM migration_state WHERE `key` = :key)")
    suspend fun isComplete(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markComplete(state: MigrationStateEntity)
}

@Database(
    entities = [StudyStatsEntity::class, QuizRecordEntity::class, PlannerTaskEntity::class, StudySessionEntity::class, MigrationStateEntity::class, QuizHistoryEntity::class, QuizMistakeEntity::class, StudyActivityDayEntity::class, StudyLessonEntity::class, ExamGoalEntity::class, ExamTopicEntity::class, QuizExperienceEntity::class],
    version = 11,
    exportSchema = true
)
abstract class StudyDatabase : RoomDatabase() {
    abstract fun studyStatsDao(): StudyStatsDao
    abstract fun quizRecordDao(): QuizRecordDao
    abstract fun plannerTaskDao(): PlannerTaskDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun migrationStateDao(): MigrationStateDao
    abstract fun quizHistoryDao(): QuizHistoryDao
    abstract fun quizMistakeDao(): QuizMistakeDao
    abstract fun studyLessonDao(): StudyLessonDao
    abstract fun examGoalDao(): ExamGoalDao
    abstract fun examTopicDao(): ExamTopicDao
    abstract fun quizExperienceDao(): QuizExperienceDao

    companion object {
        @Volatile private var INSTANCE: StudyDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS study_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, completedAtEpochMillis INTEGER NOT NULL)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_study_sessions_completedAtEpochMillis ON study_sessions(completedAtEpochMillis)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE planner_tasks ADD COLUMN dueAtEpochMillis INTEGER")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS quiz_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, subject TEXT NOT NULL, mode TEXT NOT NULL, difficulty TEXT NOT NULL, score INTEGER NOT NULL, totalQuestions INTEGER NOT NULL, correctAnswers INTEGER NOT NULL, wrongAnswers INTEGER NOT NULL, accuracy INTEGER NOT NULL, elapsedSeconds INTEGER NOT NULL, completedAtEpochMillis INTEGER NOT NULL)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_quiz_history_completedAtEpochMillis ON quiz_history(completedAtEpochMillis)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS quiz_mistakes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, subject TEXT NOT NULL, difficulty TEXT NOT NULL, prompt TEXT NOT NULL, optionsJson TEXT NOT NULL, correctAnswer TEXT NOT NULL, chosenAnswer TEXT NOT NULL, wrongCount INTEGER NOT NULL, lastWrongAtEpochMillis INTEGER NOT NULL, isResolved INTEGER NOT NULL)")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_quiz_mistakes_subject_difficulty_prompt ON quiz_mistakes(subject, difficulty, prompt)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS study_activity_days (localDate TEXT NOT NULL PRIMARY KEY)")
                // Preserve all activity dates still available in legacy tables before future
                // quiz-history compaction can remove individual quiz rows.
                database.execSQL("INSERT OR IGNORE INTO study_activity_days(localDate) SELECT date(completedAtEpochMillis / 1000, 'unixepoch', 'localtime') FROM study_sessions")
                database.execSQL("INSERT OR IGNORE INTO study_activity_days(localDate) SELECT date(completedAtEpochMillis / 1000, 'unixepoch', 'localtime') FROM quiz_history")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Capture every quiz-only activity day before this migration trims old history rows.
                database.execSQL("CREATE TABLE IF NOT EXISTS study_activity_days (localDate TEXT NOT NULL PRIMARY KEY)")
                database.execSQL("INSERT OR IGNORE INTO study_activity_days(localDate) SELECT date(completedAtEpochMillis / 1000, 'unixepoch', 'localtime') FROM study_sessions")
                database.execSQL("INSERT OR IGNORE INTO study_activity_days(localDate) SELECT date(completedAtEpochMillis / 1000, 'unixepoch', 'localtime') FROM quiz_history")
                database.execSQL("DELETE FROM quiz_history WHERE id NOT IN (SELECT id FROM quiz_history ORDER BY completedAtEpochMillis DESC, id DESC LIMIT 100)")
                database.execSQL("DELETE FROM quiz_mistakes WHERE id NOT IN (SELECT id FROM quiz_mistakes ORDER BY isResolved ASC, lastWrongAtEpochMillis DESC, id DESC LIMIT 200)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE study_stats_new (id INTEGER NOT NULL PRIMARY KEY, completedSessions INTEGER NOT NULL, lastStudyDate TEXT)")
                database.execSQL("INSERT INTO study_stats_new (id, completedSessions, lastStudyDate) SELECT id, completedSessions, lastStudyDate FROM study_stats")
                database.execSQL("DROP TABLE study_stats")
                database.execSQL("ALTER TABLE study_stats_new RENAME TO study_stats")
            }
        }


        internal val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS study_lessons (id INTEGER NOT NULL PRIMARY KEY, title TEXT NOT NULL, topicsJson TEXT NOT NULL)")
                database.execSQL("CREATE TABLE IF NOT EXISTS exam_goals (id INTEGER NOT NULL PRIMARY KEY, title TEXT NOT NULL, examDay INTEGER NOT NULL, createdDay INTEGER NOT NULL, progress REAL NOT NULL, isMain INTEGER NOT NULL)")
                database.execSQL("CREATE TABLE IF NOT EXISTS exam_topics (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, completed INTEGER NOT NULL)")
                database.execSQL("CREATE TABLE IF NOT EXISTS quiz_experience (subject TEXT NOT NULL PRIMARY KEY, points INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE quiz_mistakes ADD COLUMN nextReviewAtEpochMillis INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE quiz_mistakes ADD COLUMN reviewLevel INTEGER NOT NULL DEFAULT 0")
                database.execSQL("UPDATE quiz_mistakes SET nextReviewAtEpochMillis = lastWrongAtEpochMillis + 86400000 WHERE nextReviewAtEpochMillis = 0")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE planner_tasks ADD COLUMN subject TEXT NOT NULL DEFAULT 'Без предмета'")
                database.execSQL("ALTER TABLE planner_tasks ADD COLUMN lessonId INTEGER")
                database.execSQL("ALTER TABLE study_sessions ADD COLUMN durationMinutes INTEGER NOT NULL DEFAULT 25")
                database.execSQL("ALTER TABLE study_sessions ADD COLUMN subject TEXT NOT NULL DEFAULT 'Без предмета'")
                database.execSQL("ALTER TABLE study_sessions ADD COLUMN taskId INTEGER")
                database.execSQL("ALTER TABLE study_sessions ADD COLUMN lessonId INTEGER")
            }
        }

        fun get(context: Context): StudyDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                StudyDatabase::class.java,
                "study_with_love_v2.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onOpen(database: SupportSQLiteDatabase) {
                        super.onOpen(database)
                        val preferences = context.applicationContext.getSharedPreferences("database_maintenance", Context.MODE_PRIVATE)
                        if (!preferences.getBoolean("quiz_storage_compacted_v1", false)) {
                            runCatching {
                                database.execSQL("PRAGMA wal_checkpoint(TRUNCATE)")
                                database.execSQL("VACUUM")
                                preferences.edit().putBoolean("quiz_storage_compacted_v1", true).apply()
                            }
                        }
                    }
                })
                .build().also { INSTANCE = it }
        }
    }
}

internal val Context.legacyStudyStats by preferencesDataStore(name = "study_stats")
internal val Context.legacyQuizRecords by preferencesDataStore(name = "quiz_records")
internal val Context.legacyPlannerTasks by preferencesDataStore(name = "planner_tasks")

/**
 * Copies the old Preferences DataStore values exactly once.
 * The source stores are intentionally retained: if migration fails, the next launch retries.
 * The completion marker is committed in the same Room transaction as the copied rows.
 */
class LegacyDataStoreMigrator(private val context: Context, private val database: StudyDatabase) {
    suspend fun migrateIfNeeded() {
        val migrationKey = "legacy_datastore_v1"
        if (database.migrationStateDao().isComplete(migrationKey)) {
            migrateLearningDataIfNeeded()
            return
        }

        val statsPreferences = context.legacyStudyStats.data.first()
        val quizPreferences = context.legacyQuizRecords.data.first()
        val plannerPreferences = context.legacyPlannerTasks.data.first()

        database.withTransaction {
            if (database.migrationStateDao().isComplete(migrationKey)) return@withTransaction

            val completed = statsPreferences[intPreferencesKey("completed_sessions")] ?: 0
            val lastDate = statsPreferences[stringPreferencesKey("last_study_date")]
            database.studyStatsDao().saveStats(
                StudyStatsEntity(
                    completedSessions = completed.coerceAtLeast(0),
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

            val legacyTasks = plannerPreferences[stringPreferencesKey("tasks")].orEmpty()
            legacyTasks.lineSequence().forEach { line ->
                val parts = line.split('\t')
                if (parts.size != 3) return@forEach
                val id = parts[0].toLongOrNull() ?: return@forEach
                val completedFlag = parts[1].toBooleanStrictOrNull() ?: return@forEach
                val title = runCatching {
                    String(Base64.decode(parts[2], Base64.NO_WRAP), Charsets.UTF_8)
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@forEach
                database.plannerTaskDao().saveTask(PlannerTaskEntity(id, title, completedFlag))
            }

            database.migrationStateDao().markComplete(
                MigrationStateEntity(migrationKey, Instant.now().toEpochMilli())
            )
        }
        migrateLearningDataIfNeeded()
    }

    private suspend fun migrateLearningDataIfNeeded() {
        val migrationKey = "learning_data_room_v1"
        if (database.migrationStateDao().isComplete(migrationKey)) return
        val xp = context.quizProgressDataStore.data.first()
        val lessons = context.lessonsDataStore.data.first()
        val examPreferences = context.getSharedPreferences("exam_settings", Context.MODE_PRIVATE)
        val lessonRows = lessons[stringPreferencesKey("lessons_v1")].orEmpty().lineSequence().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size != 3) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            val title = runCatching { String(Base64.decode(parts[1], Base64.NO_WRAP), Charsets.UTF_8) }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val topicArray = JSONArray()
            parts[2].split(",").filter { it.isNotBlank() }.forEach { encoded ->
                runCatching { String(Base64.decode(encoded, Base64.NO_WRAP), Charsets.UTF_8) }
                    .getOrNull()?.let { topicArray.put(it) }
            }
            StudyLessonEntity(id, title, topicArray.toString())
        }.toList()
        val goals = runCatching {
            val array = JSONArray(examPreferences.getString("exam_goals_v2", null) ?: "[]")
            val mainId = examPreferences.getLong("exam_main_goal_v2", -1L)
                .takeIf { it != -1L } ?: if (array.length() > 0) array.getJSONObject(0).optLong("id") else -1L
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                ExamGoalEntity(item.getLong("id"), item.getString("title"), item.getLong("examDay"),
                    item.getLong("createdDay"), item.optDouble("progress", 0.0).toFloat().coerceIn(0f, 1f),
                    item.getLong("id") == mainId)
            }
        }.getOrDefault(emptyList())
        val topics = runCatching {
            val array = JSONArray(examPreferences.getString("exam_topics_v2", null) ?: "[]")
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                ExamTopicEntity(title = item.getString("title"), completed = item.optBoolean("completed", false))
            }
        }.getOrDefault(emptyList())
        database.withTransaction {
            if (database.migrationStateDao().isComplete(migrationKey)) return@withTransaction
            val experience = database.quizExperienceDao()
            experience.save(QuizExperienceEntity("TOTAL", (xp[intPreferencesKey("total_experience")] ?: 0).coerceAtLeast(0)))
            experience.save(QuizExperienceEntity("MATH", (xp[intPreferencesKey("math_experience")] ?: 0).coerceAtLeast(0)))
            experience.save(QuizExperienceEntity("ENGLISH", (xp[intPreferencesKey("english_experience")] ?: 0).coerceAtLeast(0)))
            if (lessonRows.isNotEmpty()) {
                database.studyLessonDao().clearAll()
                database.studyLessonDao().insertAll(lessonRows)
            }
            if (goals.isNotEmpty()) {
                database.examGoalDao().clearAll()
                database.examGoalDao().insertAll(goals)
            }
            if (topics.isNotEmpty()) {
                database.examTopicDao().clearAll()
                database.examTopicDao().insertAll(topics)
            }
            database.migrationStateDao().markComplete(MigrationStateEntity(migrationKey, Instant.now().toEpochMilli()))
        }
    }
}
