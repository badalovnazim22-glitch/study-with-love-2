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

    fun addTask(title: String) {
        viewModelScope.launch { store.addTask(title) }
    }

    fun setCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch { store.setCompleted(id, completed) }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { store.deleteTask(id) }
    }

    fun clearCompleted() {
        viewModelScope.launch { store.clearCompleted() }
    }
}
