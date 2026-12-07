package com.studywithlove.app.v2.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.PlannerTaskEntity
import com.studywithlove.app.v2.data.database.QuizRecordEntity
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.database.StudySessionEntity
import com.studywithlove.app.v2.data.database.StudyStatsEntity
import com.studywithlove.app.v2.data.database.StudyActivityDayEntity
import com.studywithlove.app.v2.data.planner.PlannerReminderScheduler
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline backup format. Import is validated before a single Room transaction replaces data.
 */
class StudyBackupManager(context: Context) {
    private val appContext = context.applicationContext
    private val database = StudyDatabase.get(appContext)
    private val migrator = LegacyDataStoreMigrator(appContext, database)

    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        migrator.migrateIfNeeded()
        val stats = database.studyStatsDao().getStats()
        val records = database.quizRecordDao().getAllSnapshot()
        val tasks = database.plannerTaskDao().observeTasksSnapshot()
        val sessions = database.studySessionDao().getAllSnapshot()
        val activityDays = database.studySessionDao().getAllActivityDays()

        val root = JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("exportedAtEpochMillis", System.currentTimeMillis())
            .put("stats", stats?.let {
                JSONObject()
                    .put("completedSessions", it.completedSessions)
                    .put("currentStreak", it.currentStreak)
                    .put("longestStreak", it.longestStreak)
                    .put("lastStudyDate", it.lastStudyDate ?: JSONObject.NULL)
            } ?: JSONObject.NULL)
            .put("quizRecords", JSONArray().apply {
                records.forEach { row ->
                    put(JSONObject()
                        .put("recordKey", row.recordKey)
                        .put("subject", row.subject)
                        .put("difficulty", row.difficulty)
                        .put("bestScore", row.bestScore))
                }
            })
            .put("plannerTasks", JSONArray().apply {
                tasks.forEach { row ->
                    put(JSONObject()
                        .put("id", row.id)
                        .put("title", row.title)
                        .put("isCompleted", row.isCompleted)
                        .put("dueAtEpochMillis", row.dueAtEpochMillis ?: JSONObject.NULL))
                }
            })
            .put("studySessions", JSONArray().apply {
                sessions.forEach { row ->
                    put(JSONObject()
                        .put("id", row.id)
                        .put("completedAtEpochMillis", row.completedAtEpochMillis))
                }
            })
            .put("studyActivityDays", JSONArray().apply {
                activityDays.forEach { row -> put(row.localDate) }
            })

        val output = appContext.contentResolver.openOutputStream(uri, "wt")
            ?: error("Не удалось открыть файл для записи.")
        output.bufferedWriter(Charsets.UTF_8).use { it.write(root.toString(2)) }
    }

    suspend fun import(uri: Uri) = withContext(Dispatchers.IO) {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: error("Не удалось открыть выбранный файл.")
        val raw = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
        require(raw.length <= MAX_BACKUP_CHARS) { "Файл резервной копии слишком большой." }
        val root = JSONObject(raw)
        require(root.optString("format") == FORMAT) { "Это не резервная копия Study with Love 2." }
        require(root.optInt("schemaVersion", -1) == SCHEMA_VERSION) {
            "Версия резервной копии не поддерживается."
        }

        val statsJson = root.optJSONObject("stats")
        val stats = statsJson?.let {
            StudyStatsEntity(
                completedSessions = it.optInt("completedSessions").coerceIn(0, MAX_COUNT),
                currentStreak = it.optInt("currentStreak").coerceIn(0, MAX_COUNT),
                longestStreak = it.optInt("longestStreak").coerceIn(0, MAX_COUNT),
                lastStudyDate = if (it.isNull("lastStudyDate")) null else it.optString("lastStudyDate").take(10)
            )
        } ?: StudyStatsEntity()

        val recordArray = root.getJSONArray("quizRecords")
        val taskArray = root.getJSONArray("plannerTasks")
        val sessionArray = root.getJSONArray("studySessions")
        require(recordArray.length() <= MAX_ROWS && taskArray.length() <= MAX_ROWS && sessionArray.length() <= MAX_ROWS) {
            "В резервной копии слишком много записей."
        }

        val records = (0 until recordArray.length()).map { index ->
            val item = recordArray.getJSONObject(index)
            val key = item.getString("recordKey").take(160)
            require(key.isNotBlank()) { "В файле найден пустой ключ рекорда." }
            QuizRecordEntity(
                recordKey = key,
                subject = item.getString("subject").take(80),
                difficulty = item.getString("difficulty").take(80),
                bestScore = item.getInt("bestScore").coerceIn(0, MAX_COUNT)
            )
        }
        val tasks = (0 until taskArray.length()).map { index ->
            val item = taskArray.getJSONObject(index)
            val title = item.getString("title").trim().take(500)
            require(title.isNotBlank()) { "В файле найдена задача без названия." }
            PlannerTaskEntity(
                id = item.getLong("id").also { require(it > 0L) },
                title = title,
                isCompleted = item.getBoolean("isCompleted"),
                dueAtEpochMillis = if (item.isNull("dueAtEpochMillis")) null else item.getLong("dueAtEpochMillis").coerceAtLeast(0L)
            )
        }
        val sessions = (0 until sessionArray.length()).map { index ->
            val item = sessionArray.getJSONObject(index)
            StudySessionEntity(
                id = 0L,
                completedAtEpochMillis = item.getLong("completedAtEpochMillis").also { require(it > 0L) }
            )
        }
        val activityArray = root.optJSONArray("studyActivityDays")
        val activityDays = if (activityArray != null) {
            require(activityArray.length() <= MAX_ROWS) { "В резервной копии слишком много дат активности." }
            (0 until activityArray.length()).map { index ->
                val value = activityArray.getString(index)
                val parsed = LocalDate.parse(value)
                StudyActivityDayEntity(parsed.toString())
            }.distinctBy { it.localDate }
        } else {
            sessions.map { session ->
                StudyActivityDayEntity(
                    Instant.ofEpochMilli(session.completedAtEpochMillis)
                        .atZone(ZoneId.systemDefault()).toLocalDate().toString()
                )
            }.distinctBy { it.localDate }
        }

        // Cancel alarms for old tasks before replacing the task table from backup.
        database.plannerTaskDao().observeTasksSnapshot().forEach { task ->
            PlannerReminderScheduler.cancel(appContext, task.id)
        }
        database.withTransaction {
            database.studyStatsDao().clear()
            database.studyStatsDao().saveStats(stats)
            database.quizRecordDao().clearAll()
            database.quizRecordDao().insertAll(records)
            database.plannerTaskDao().clearAll()
            database.plannerTaskDao().insertAll(tasks)
            database.studySessionDao().clearAll()
            database.studySessionDao().insertAll(sessions)
            database.studySessionDao().clearActivityDays()
            database.studySessionDao().insertActivityDays(activityDays)
        }
        // Recreate all outstanding planner alarms from the newly imported tasks.
        PlannerReminderScheduler.restoreAll(appContext)
    }

    private companion object {
        const val FORMAT = "study-with-love-2-backup"
        const val SCHEMA_VERSION = 1
        const val MAX_ROWS = 100_000
        const val MAX_COUNT = 10_000_000
        const val MAX_BACKUP_CHARS = 20_000_000
    }
}
