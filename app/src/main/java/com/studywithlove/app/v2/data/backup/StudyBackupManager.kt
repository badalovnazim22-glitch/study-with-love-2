package com.studywithlove.app.v2.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import java.io.File
import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.*
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.legacyPlannerTasks
import com.studywithlove.app.v2.data.database.legacyQuizRecords
import com.studywithlove.app.v2.data.database.legacyStudyStats
import com.studywithlove.app.v2.presentation.study.lessonsDataStore
import com.studywithlove.app.v2.data.quiz.quizProgressDataStore
import com.studywithlove.app.v2.data.settings.settingsDataStore
import com.studywithlove.app.v2.data.database.PlannerTaskEntity
import com.studywithlove.app.v2.data.database.QuizRecordEntity
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.database.StudySessionEntity
import com.studywithlove.app.v2.data.database.StudyStatsEntity
import com.studywithlove.app.v2.data.database.StudyActivityDayEntity
import com.studywithlove.app.v2.data.database.QuizHistoryEntity
import com.studywithlove.app.v2.data.database.QuizMistakeEntity
import com.studywithlove.app.v2.data.database.StudyLessonEntity
import com.studywithlove.app.v2.data.database.ExamGoalEntity
import com.studywithlove.app.v2.data.database.ExamTopicEntity
import com.studywithlove.app.v2.data.database.QuizExperienceEntity
import com.studywithlove.app.v2.data.database.MigrationStateEntity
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
        val quizHistory = database.quizHistoryDao().getAllSnapshot()
        val quizMistakes = database.quizMistakeDao().getAllSnapshot()
        val lessons = database.studyLessonDao().observeAll().first()
        val examGoals = database.examGoalDao().observeAll().first()
        val examTopics = database.examTopicDao().observeAll().first()
        val experience = listOf("TOTAL", "MATH", "ENGLISH").mapNotNull { subject ->
            database.quizExperienceDao().getPoints(subject)?.let { QuizExperienceEntity(subject, it) }
        }

        val root = JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("exportedAtEpochMillis", System.currentTimeMillis())
            .put("stats", stats?.let {
                JSONObject()
                    .put("completedSessions", it.completedSessions)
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
                        .put("dueAtEpochMillis", row.dueAtEpochMillis ?: JSONObject.NULL)
                        .put("subject", row.subject).put("lessonId", row.lessonId ?: JSONObject.NULL))
                }
            })
            .put("studySessions", JSONArray().apply {
                sessions.forEach { row ->
                    put(JSONObject()
                        .put("id", row.id)
                        .put("completedAtEpochMillis", row.completedAtEpochMillis)
                        .put("durationMinutes", row.durationMinutes).put("subject", row.subject)
                        .put("taskId", row.taskId ?: JSONObject.NULL).put("lessonId", row.lessonId ?: JSONObject.NULL))
                }
            })
            .put("studyActivityDays", JSONArray().apply {
                activityDays.forEach { row -> put(row.localDate) }
            })
            .put("appData", exportAppData())
            .put("learningData", JSONObject()
                .put("lessons", JSONArray().apply {
                    lessons.forEach { row -> put(JSONObject().put("id", row.id).put("title", row.title).put("topicsJson", row.topicsJson)) }
                })
                .put("examGoals", JSONArray().apply {
                    examGoals.forEach { row -> put(JSONObject().put("id", row.id).put("title", row.title)
                        .put("examDay", row.examDay).put("createdDay", row.createdDay)
                        .put("progress", row.progress.toDouble()).put("isMain", row.isMain)) }
                })
                .put("examTopics", JSONArray().apply {
                    examTopics.forEach { row -> put(JSONObject().put("title", row.title).put("completed", row.completed)) }
                })
                .put("experience", JSONArray().apply {
                    experience.forEach { row -> put(JSONObject().put("subject", row.subject).put("points", row.points)) }
                }))
            .put("quizHistory", JSONArray().apply {
                quizHistory.forEach { row ->
                    put(JSONObject().put("id", row.id).put("subject", row.subject).put("mode", row.mode)
                        .put("difficulty", row.difficulty).put("score", row.score).put("totalQuestions", row.totalQuestions)
                        .put("correctAnswers", row.correctAnswers).put("wrongAnswers", row.wrongAnswers)
                        .put("accuracy", row.accuracy).put("elapsedSeconds", row.elapsedSeconds)
                        .put("completedAtEpochMillis", row.completedAtEpochMillis))
                }
            })
            .put("quizMistakes", JSONArray().apply {
                quizMistakes.forEach { row ->
                    put(JSONObject().put("id", row.id).put("subject", row.subject).put("difficulty", row.difficulty)
                        .put("prompt", row.prompt).put("optionsJson", row.optionsJson).put("correctAnswer", row.correctAnswer)
                        .put("chosenAnswer", row.chosenAnswer).put("wrongCount", row.wrongCount)
                        .put("lastWrongAtEpochMillis", row.lastWrongAtEpochMillis).put("isResolved", row.isResolved)
                        .put("nextReviewAtEpochMillis", row.nextReviewAtEpochMillis).put("reviewLevel", row.reviewLevel))
                }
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
                lastStudyDate = if (it.isNull("lastStudyDate")) null else it.optString("lastStudyDate").take(10)
            )
        } ?: StudyStatsEntity()

        val recordArray = root.getJSONArray("quizRecords")
        val taskArray = root.getJSONArray("plannerTasks")
        val sessionArray = root.getJSONArray("studySessions")
        val historyArray = root.optJSONArray("quizHistory") ?: JSONArray()
        val mistakeArray = root.optJSONArray("quizMistakes") ?: JSONArray()
        require(recordArray.length() <= MAX_ROWS && taskArray.length() <= MAX_ROWS && sessionArray.length() <= MAX_ROWS && historyArray.length() <= MAX_ROWS && mistakeArray.length() <= MAX_ROWS) {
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
                dueAtEpochMillis = if (item.isNull("dueAtEpochMillis")) null else item.getLong("dueAtEpochMillis").coerceAtLeast(0L),
                subject = item.optString("subject", "Без предмета").take(80),
                lessonId = if (item.isNull("lessonId")) null else item.optLong("lessonId").takeIf { it > 0L }
            )
        }
        val sessions = (0 until sessionArray.length()).map { index ->
            val item = sessionArray.getJSONObject(index)
            StudySessionEntity(
                id = 0L,
                completedAtEpochMillis = item.getLong("completedAtEpochMillis").also { require(it > 0L) },
                durationMinutes = item.optInt("durationMinutes", 25).coerceIn(1, 240),
                subject = item.optString("subject", "Без предмета").take(80),
                taskId = if (item.isNull("taskId")) null else item.optLong("taskId").takeIf { it > 0L },
                lessonId = if (item.isNull("lessonId")) null else item.optLong("lessonId").takeIf { it > 0L }
            )
        }
        val history = (0 until historyArray.length()).map { index ->
            val item = historyArray.getJSONObject(index)
            QuizHistoryEntity(
                id = item.optLong("id").coerceAtLeast(0L),
                subject = item.getString("subject").take(80), mode = item.getString("mode").take(80),
                difficulty = item.getString("difficulty").take(80), score = item.getInt("score").coerceIn(0, MAX_COUNT),
                totalQuestions = item.getInt("totalQuestions").coerceIn(0, MAX_COUNT),
                correctAnswers = item.getInt("correctAnswers").coerceIn(0, MAX_COUNT),
                wrongAnswers = item.getInt("wrongAnswers").coerceIn(0, MAX_COUNT),
                accuracy = item.getInt("accuracy").coerceIn(0, 100),
                elapsedSeconds = item.getInt("elapsedSeconds").coerceIn(0, MAX_COUNT),
                completedAtEpochMillis = item.getLong("completedAtEpochMillis").also { require(it > 0L) }
            )
        }
        val mistakes = (0 until mistakeArray.length()).map { index ->
            val item = mistakeArray.getJSONObject(index)
            QuizMistakeEntity(
                id = item.optLong("id").coerceAtLeast(0L), subject = item.getString("subject").take(80),
                difficulty = item.getString("difficulty").take(80), prompt = item.getString("prompt").take(4000),
                optionsJson = item.getString("optionsJson").take(20000), correctAnswer = item.getString("correctAnswer").take(1000),
                chosenAnswer = item.getString("chosenAnswer").take(1000), wrongCount = item.optInt("wrongCount", 1).coerceIn(1, MAX_COUNT),
                lastWrongAtEpochMillis = item.getLong("lastWrongAtEpochMillis").coerceAtLeast(0L),
                isResolved = item.optBoolean("isResolved", false),
                nextReviewAtEpochMillis = item.optLong("nextReviewAtEpochMillis", item.getLong("lastWrongAtEpochMillis") + 86_400_000L).coerceAtLeast(0L),
                reviewLevel = item.optInt("reviewLevel", 0).coerceIn(0, 5)
            )
        }
        val learningData = root.optJSONObject("learningData")
        val learningLessons = learningData?.optJSONArray("lessons")?.let { array ->
            require(array.length() <= MAX_ROWS)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                StudyLessonEntity(item.getLong("id"), item.getString("title").take(500),
                    item.getString("topicsJson").take(100_000))
            }
        } ?: emptyList()
        val learningGoals = learningData?.optJSONArray("examGoals")?.let { array ->
            require(array.length() <= MAX_ROWS)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                ExamGoalEntity(item.getLong("id"), item.getString("title").take(500),
                    item.getLong("examDay"), item.getLong("createdDay"),
                    item.getDouble("progress").toFloat().coerceIn(0f, 1f), item.optBoolean("isMain", false))
            }
        } ?: emptyList()
        val learningTopics = learningData?.optJSONArray("examTopics")?.let { array ->
            require(array.length() <= MAX_ROWS)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                ExamTopicEntity(title = item.getString("title").take(500), completed = item.optBoolean("completed", false))
            }
        } ?: emptyList()
        val learningExperience = learningData?.optJSONArray("experience")?.let { array ->
            require(array.length() <= 3)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                val subject = item.getString("subject")
                require(subject in setOf("TOTAL", "MATH", "ENGLISH"))
                QuizExperienceEntity(subject, item.getInt("points").coerceAtLeast(0))
            }
        } ?: emptyList()

        val activityArray = root.optJSONArray("studyActivityDays")
        val activityDays = if (activityArray != null) {
            require(activityArray.length() <= MAX_ROWS) { "В резервной копии слишком много дат активности." }
            (0 until activityArray.length()).map { index ->
                val value = activityArray.getString(index)
                val parsed = LocalDate.parse(value)
                StudyActivityDayEntity(parsed.toString())
            }.distinctBy { it.localDate }
        } else {
            (sessions.map { session ->
                Instant.ofEpochMilli(session.completedAtEpochMillis)
                    .atZone(ZoneId.systemDefault()).toLocalDate().toString()
            } + history.map { row ->
                Instant.ofEpochMilli(row.completedAtEpochMillis)
                    .atZone(ZoneId.systemDefault()).toLocalDate().toString()
            }).distinct().map(::StudyActivityDayEntity)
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
            database.quizHistoryDao().clearAll()
            database.quizHistoryDao().insertAll(history)
            database.quizMistakeDao().clearAll()
            database.quizMistakeDao().insertAll(mistakes)
            database.studySessionDao().clearActivityDays()
            database.studySessionDao().insertActivityDays(activityDays)
            if (learningData != null) {
                database.studyLessonDao().clearAll()
                database.studyLessonDao().insertAll(learningLessons)
                database.examGoalDao().clearAll()
                database.examGoalDao().insertAll(learningGoals)
                database.examTopicDao().clearAll()
                database.examTopicDao().insertAll(learningTopics)
                learningExperience.forEach { database.quizExperienceDao().save(it) }
                database.migrationStateDao().markComplete(
                    MigrationStateEntity("learning_data_room_v1", System.currentTimeMillis())
                )
            }
        }
        importAppData(root.optJSONObject("appData"))
        // Recreate all outstanding planner alarms from the newly imported tasks.
        PlannerReminderScheduler.restoreAll(appContext)
    }

    private suspend fun exportAppData(): JSONObject {
        val result = JSONObject()
        val stores = JSONObject()
        val dataStores = listOf(
            "app_settings" to appContext.settingsDataStore,
            "study_lessons" to appContext.lessonsDataStore,
            "quiz_progress" to appContext.quizProgressDataStore,
            "study_stats" to appContext.legacyStudyStats,
            "quiz_records" to appContext.legacyQuizRecords,
            "planner_tasks" to appContext.legacyPlannerTasks
        )
        dataStores.forEach { (name, store) ->
            stores.put(name, JSONArray().apply {
                store.data.first().asMap().forEach { (key, value) ->
                    val item = encodePreference(key.name, value)
                    if (item != null) put(item)
                }
            })
        }
        result.put("dataStores", stores)
        val shared = JSONObject()
        File(appContext.applicationInfo.dataDir, "shared_prefs").listFiles()?.filter { it.name.endsWith(".xml") }?.forEach { file ->
            val name = file.name.removeSuffix(".xml")
            shared.put(name, JSONArray().apply {
                appContext.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                    val item = encodePreference(key, value)
                    if (item != null) put(item)
                }
            })
        }
        result.put("sharedPreferences", shared)
        return result
    }

    private fun encodePreference(key: String, value: Any?): JSONObject? = when (value) {
        is Boolean -> JSONObject().put("key", key).put("type", "boolean").put("value", value)
        is Int -> JSONObject().put("key", key).put("type", "int").put("value", value)
        is Long -> JSONObject().put("key", key).put("type", "long").put("value", value)
        is Float -> JSONObject().put("key", key).put("type", "float").put("value", value.toDouble())
        is Double -> JSONObject().put("key", key).put("type", "double").put("value", value)
        is String -> JSONObject().put("key", key).put("type", "string").put("value", value)
        is Set<*> -> JSONObject().put("key", key).put("type", "stringSet").put("value", JSONArray(value.filterIsInstance<String>()))
        else -> null
    }

    private suspend fun importAppData(data: JSONObject?) {
        if (data == null) return
        val stores = data.optJSONObject("dataStores") ?: JSONObject()
        val dataStores = listOf(
            "app_settings" to appContext.settingsDataStore,
            "study_lessons" to appContext.lessonsDataStore,
            "quiz_progress" to appContext.quizProgressDataStore,
            "study_stats" to appContext.legacyStudyStats,
            "quiz_records" to appContext.legacyQuizRecords,
            "planner_tasks" to appContext.legacyPlannerTasks
        )
        dataStores.forEach { (name, store) ->
            val values = stores.optJSONArray(name) ?: return@forEach
            store.edit { prefs ->
                prefs.clear()
                for (index in 0 until values.length()) decodePreference(values.getJSONObject(index), prefs)
            }
        }
        val shared = data.optJSONObject("sharedPreferences") ?: JSONObject()
        val names = shared.keys()
        while (names.hasNext()) {
            val name = names.next()
            val values = shared.getJSONArray(name)
            val editor = appContext.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            for (index in 0 until values.length()) {
                val item = values.getJSONObject(index)
                val key = item.getString("key")
                when (item.getString("type")) {
                    "boolean" -> editor.putBoolean(key, item.getBoolean("value"))
                    "int" -> editor.putInt(key, item.getInt("value"))
                    "long" -> editor.putLong(key, item.getLong("value"))
                    "float" -> editor.putFloat(key, item.getDouble("value").toFloat())
                    "string" -> editor.putString(key, item.getString("value"))
                    "stringSet" -> { val array = item.getJSONArray("value"); editor.putStringSet(key, (0 until array.length()).map { array.getString(it) }.toSet()) }
                }
            }
            editor.apply()
        }
    }

    private fun decodePreference(item: JSONObject, prefs: MutablePreferences) {
        val key = item.getString("key")
        when (item.getString("type")) {
            "boolean" -> prefs[booleanPreferencesKey(key)] = item.getBoolean("value")
            "int" -> prefs[intPreferencesKey(key)] = item.getInt("value")
            "long" -> prefs[longPreferencesKey(key)] = item.getLong("value")
            "float" -> prefs[floatPreferencesKey(key)] = item.getDouble("value").toFloat()
            "double" -> prefs[doublePreferencesKey(key)] = item.getDouble("value")
            "string" -> prefs[stringPreferencesKey(key)] = item.getString("value")
            "stringSet" -> { val array = item.getJSONArray("value"); prefs[stringSetPreferencesKey(key)] = (0 until array.length()).map { array.getString(it) }.toSet() }
        }
    }

    private companion object {
        const val FORMAT = "study-with-love-2-backup"
        const val SCHEMA_VERSION = 1
        const val MAX_ROWS = 100_000
        const val MAX_COUNT = 10_000_000
        const val MAX_BACKUP_CHARS = 20_000_000
    }
}
