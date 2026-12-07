package com.studywithlove.app.v2.presentation.planner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.studywithlove.app.v2.data.planner.PlannerStore
import com.studywithlove.app.v2.data.planner.PlannerTask
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlannerViewModel(application: Application) : AndroidViewModel(application) {
    private val store = PlannerStore(application)

    val tasks: StateFlow<List<PlannerTask>> =
        store.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addTask(title: String, dueAtEpochMillis: Long?, subject: String = "Без предмета", lessonId: Long? = null) {
        viewModelScope.launch { store.addTask(title, dueAtEpochMillis, subject, lessonId) }
    }

    fun updateTask(id: Long, title: String, dueAtEpochMillis: Long?, subject: String = "Без предмета", lessonId: Long? = null) {
        viewModelScope.launch { store.updateTask(id, title, dueAtEpochMillis, subject, lessonId) }
    }

    fun setCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch { store.setCompleted(id, completed) }
    }

    fun deleteTask(id: Long, onDeleted: (PlannerTask?) -> Unit) {
        viewModelScope.launch { onDeleted(store.deleteTask(id)) }
    }

    fun restoreTask(task: PlannerTask) {
        viewModelScope.launch { store.restoreTask(task) }
    }

    fun clearCompleted() {
        viewModelScope.launch { store.clearCompleted() }
    }
}
