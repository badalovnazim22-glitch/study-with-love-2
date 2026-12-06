package com.studywithlove.app.v2.data.planner

import android.content.Context
import androidx.room.withTransaction
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.PlannerTaskEntity
import com.studywithlove.app.v2.data.database.StudyDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

data class PlannerTask(
    val id: Long,
    val title: String,
    val isCompleted: Boolean
)

class PlannerStore(context: Context) {
    private val database = StudyDatabase.get(context)
    private val migrator = LegacyDataStoreMigrator(context.applicationContext, database)

    val tasks: Flow<List<PlannerTask>> = flow {
        migrator.migrateIfNeeded()
        emitAll(database.plannerTaskDao().observeTasks().map { rows ->
            rows.map { PlannerTask(it.id, it.title, it.isCompleted) }
        })
    }

    suspend fun addTask(title: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        migrator.migrateIfNeeded()
        database.plannerTaskDao().saveTask(
            PlannerTaskEntity(System.currentTimeMillis(), cleanTitle, false)
        )
    }

    suspend fun setCompleted(id: Long, completed: Boolean) {
        migrator.migrateIfNeeded()
        database.withTransaction {
            val task = database.plannerTaskDao().observeTasksSnapshot().firstOrNull { it.id == id }
                ?: return@withTransaction
            database.plannerTaskDao().saveTask(task.copy(isCompleted = completed))
        }
    }

    suspend fun clearCompleted() {
        migrator.migrateIfNeeded()
        database.plannerTaskDao().clearCompleted()
    }

    suspend fun deleteTask(id: Long) {
        migrator.migrateIfNeeded()
        database.plannerTaskDao().deleteTask(id)
    }
}
