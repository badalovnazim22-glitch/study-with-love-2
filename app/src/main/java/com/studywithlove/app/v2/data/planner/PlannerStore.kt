package com.studywithlove.app.v2.data.planner

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.plannerDataStore: DataStore<Preferences> by preferencesDataStore(name = "planner_tasks")
private val TASKS_KEY = stringPreferencesKey("tasks")

data class PlannerTask(
    val id: Long,
    val title: String,
    val isCompleted: Boolean
)

class PlannerStore(private val context: Context) {
    val tasks: Flow<List<PlannerTask>> = context.plannerDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences -> decode(preferences[TASKS_KEY].orEmpty()) }

    suspend fun addTask(title: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        context.plannerDataStore.edit { preferences ->
            val current = decode(preferences[TASKS_KEY].orEmpty())
            val next = current + PlannerTask(System.currentTimeMillis(), cleanTitle, false)
            preferences[TASKS_KEY] = encode(next)
        }
    }

    suspend fun setCompleted(id: Long, completed: Boolean) {
        context.plannerDataStore.edit { preferences ->
            val updated = decode(preferences[TASKS_KEY].orEmpty()).map { task ->
                if (task.id == id) task.copy(isCompleted = completed) else task
            }
            preferences[TASKS_KEY] = encode(updated)
        }
    }

    suspend fun clearCompleted() {\n        context.plannerDataStore.edit { preferences ->\n            preferences[TASKS_KEY] = encode(decode(preferences[TASKS_KEY].orEmpty()).filterNot { it.isCompleted })\n        }\n    }\n\n    suspend fun deleteTask(id: Long) {
        context.plannerDataStore.edit { preferences ->
            preferences[TASKS_KEY] = encode(decode(preferences[TASKS_KEY].orEmpty()).filterNot { it.id == id })
        }
    }

    private fun encode(tasks: List<PlannerTask>): String = tasks.joinToString("\n") { task ->
        val title = Base64.encodeToString(task.title.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        "${task.id}\t${task.isCompleted}\t$title"
    }

    private fun decode(raw: String): List<PlannerTask> = raw.lineSequence().mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size != 3) return@mapNotNull null
        val id = parts[0].toLongOrNull() ?: return@mapNotNull null
        val completed = parts[1].toBooleanStrictOrNull() ?: return@mapNotNull null
        val title = runCatching {
            String(Base64.decode(parts[2], Base64.NO_WRAP), Charsets.UTF_8)
        }.getOrNull() ?: return@mapNotNull null
        PlannerTask(id, title, completed)
    }.toList()
}
