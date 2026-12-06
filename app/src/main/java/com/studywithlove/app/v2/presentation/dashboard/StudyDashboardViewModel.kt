package com.studywithlove.app.v2.presentation.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.studywithlove.app.v2.data.quiz.QuizRecordStore
import com.studywithlove.app.v2.data.study.StudyStatsStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudyDashboardUiState(
    val completedSessions: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val bestQuizScore: Int = 0
)

class StudyDashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val statsStore = StudyStatsStore(application)
    private val quizRecordStore = QuizRecordStore(application)

    val uiState: StateFlow<StudyDashboardUiState> = combine(
        statsStore.completedSessions,
        statsStore.currentStreak,
        statsStore.longestStreak,
        quizRecordStore.bestOverallScore
    ) { sessions, streak, longest, quizBest ->
        StudyDashboardUiState(sessions, streak, longest, quizBest)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StudyDashboardUiState())

    fun recordCompletedSession() {
        viewModelScope.launch { statsStore.recordCompletedSession() }
    }

    fun bestScore(subject: String, difficulty: String) =
        quizRecordStore.bestScore(subject, difficulty)

    fun saveBestScore(subject: String, difficulty: String, score: Int) {
        viewModelScope.launch { quizRecordStore.saveBestScore(subject, difficulty, score) }
    }
}
