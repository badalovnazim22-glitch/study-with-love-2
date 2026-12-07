package com.studywithlove.app.v2.data.planner

import android.content.Context
import androidx.room.withTransaction
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.PlannerTaskEntity
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.settings.SettingsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

data class PlannerTask(
    val id: Long,
    val title: String,
    val isCompleted: Boolean,
    val dueAtEpochMillis: Long? = null,
    val subject: String = "Без предмета",
    val lessonId: Long? = null
)

class PlannerStore(context: Context) {
    private val appContext = context.applicationContext
    private val database = StudyDatabase.get(appContext)
    private val migrator = LegacyDataStoreMigrator(appContext, database)

    val tasks: Flow<List<PlannerTask>> = flow {
        migrator.migrateIfNeeded()
        emitAll(database.plannerTaskDao().observeTasks().map { rows ->
            rows.map { PlannerTask(it.id, it.title, it.isCompleted, it.dueAtEpochMillis, it.subject, it.lessonId) }
        })
    }

    suspend fun addTask(title: String, dueAtEpochMillis: Long?, subject: String = "Без предмета", lessonId: Long? = null) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        migrator.migrateIfNeeded()
        val id = System.currentTimeMillis()
        database.plannerTaskDao().saveTask(PlannerTaskEntity(id, cleanTitle, false, dueAtEpochMillis, subject.trim().ifBlank { "Без предмета" }, lessonId))
        val settings = SettingsStore(appContext)
        if (settings.readDeadlineRemindersEnabled()) {
            val reminderTime = settings.readDeadlineReminderTime()
            PlannerReminderScheduler.schedule(appContext, id, cleanTitle, dueAtEpochMillis, reminderTime.first, reminderTime.second)
        } else PlannerReminderScheduler.cancel(appContext, id)
    }

    suspend fun updateTask(id: Long, title: String, dueAtEpochMillis: Long?, subject: String = "Без предмета", lessonId: Long? = null) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        migrator.migrateIfNeeded()
        database.withTransaction {
            val task = database.plannerTaskDao().observeTasksSnapshot().firstOrNull { it.id == id }
                ?: return@withTransaction
            database.plannerTaskDao().saveTask(task.copy(title = cleanTitle, dueAtEpochMillis = dueAtEpochMillis, subject = subject.trim().ifBlank { "Без предмета" }, lessonId = lessonId))
        }
        val settings = SettingsStore(appContext)
        if (settings.readDeadlineRemindersEnabled()) {
            val reminderTime = settings.readDeadlineReminderTime()
            PlannerReminderScheduler.schedule(appContext, id, cleanTitle, dueAtEpochMillis, reminderTime.first, reminderTime.second)
        } else PlannerReminderScheduler.cancel(appContext, id)
    }

    suspend fun setCompleted(id: Long, completed: Boolean) {
        migrator.migrateIfNeeded()
        database.withTransaction {
            val task = database.plannerTaskDao().observeTasksSnapshot().firstOrNull { it.id == id }
                ?: return@withTransaction
            database.plannerTaskDao().saveTask(task.copy(isCompleted = completed))
            if (completed) PlannerReminderScheduler.cancel(appContext, id)
            else {
                val settings = SettingsStore(appContext)
                if (settings.readDeadlineRemindersEnabled()) {
                    val reminderTime = settings.readDeadlineReminderTime()
                    PlannerReminderScheduler.schedule(appContext, id, task.title, task.dueAtEpochMillis, reminderTime.first, reminderTime.second)
                } else PlannerReminderScheduler.cancel(appContext, id)
            }
        }
    }

    suspend fun clearCompleted() {
        migrator.migrateIfNeeded()
        val completed = database.plannerTaskDao().observeTasksSnapshot().filter { it.isCompleted }
        completed.forEach { PlannerReminderScheduler.cancel(appContext, it.id) }
        database.plannerTaskDao().clearCompleted()
    }

    suspend fun deleteTask(id: Long): PlannerTask? {
        migrator.migrateIfNeeded()
        val entity = database.plannerTaskDao().observeTasksSnapshot().firstOrNull { it.id == id } ?: return null
        database.plannerTaskDao().deleteTask(id)
        PlannerReminderScheduler.cancel(appContext, id)
        return PlannerTask(entity.id, entity.title, entity.isCompleted, entity.dueAtEpochMillis, entity.subject, entity.lessonId)
    }

    suspend fun restoreTask(task: PlannerTask) {
        migrator.migrateIfNeeded()
        database.plannerTaskDao().saveTask(
            PlannerTaskEntity(task.id, task.title, task.isCompleted, task.dueAtEpochMillis, task.subject, task.lessonId)
        )
        if (!task.isCompleted) {
            val settings = SettingsStore(appContext)
            if (settings.readDeadlineRemindersEnabled()) {
                val reminderTime = settings.readDeadlineReminderTime()
                PlannerReminderScheduler.schedule(appContext, task.id, task.title, task.dueAtEpochMillis, reminderTime.first, reminderTime.second)
            } else PlannerReminderScheduler.cancel(appContext, task.id)
        }
    }
}
