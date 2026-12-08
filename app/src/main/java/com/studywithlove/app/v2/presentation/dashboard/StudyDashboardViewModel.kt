package com.studywithlove.app.v2.presentation.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.studywithlove.app.v2.data.database.QuizHistoryEntity
import com.studywithlove.app.v2.data.database.QuizMistakeEntity
import com.studywithlove.app.v2.data.quiz.QuizRecordStore
import com.studywithlove.app.v2.data.study.StudyStatsStore
import com.studywithlove.app.v2.data.study.WeeklyStudyDay
import com.studywithlove.app.v2.data.study.DailyStudyActivity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudyDashboardUiState(
    val completedSessions: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val bestQuizScore: Int = 0,
    val weeklyActivity: List<WeeklyStudyDay> = emptyList(),
    val studyDays: Int = 0,
    val heatmapActivity: List<DailyStudyActivity> = emptyList()
)

class StudyDashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val statsStore = StudyStatsStore(application)
    private val quizRecordStore = QuizRecordStore(application)

    private val baseUiState = combine(
        statsStore.completedSessions,
        statsStore.activitySummary,
        quizRecordStore.bestOverallScore
    ) { sessions, activity, quizBest ->
        StudyDashboardUiState(
            completedSessions = sessions,
            currentStreak = activity.currentStreak,
            longestStreak = activity.longestStreak,
            bestQuizScore = quizBest,
            weeklyActivity = activity.weeklyActivity,
            studyDays = activity.studyDays,
            heatmapActivity = activity.heatmapActivity
        )
    }

    val uiState: StateFlow<StudyDashboardUiState> = baseUiState.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        StudyDashboardUiState()
    )

    fun recordCompletedSession(durationMinutes: Int = 25, subject: String = "Без предмета", taskId: Long? = null, lessonId: Long? = null) {
        viewModelScope.launch { statsStore.recordCompletedSession(durationMinutes, subject, taskId, lessonId) }
    }

    val quizExperience = quizRecordStore.totalExperience
    val recentQuizHistory = quizRecordStore.recentHistory
    fun quizMistakes(subject: String) = quizRecordStore.mistakesForSubject(subject)
    fun saveQuizMistake(mistake: QuizMistakeEntity) {
        viewModelScope.launch { quizRecordStore.saveMistake(mistake) }
    }
    fun resolveQuizMistake(id: Long) {
        viewModelScope.launch { quizRecordStore.resolveMistake(id) }
    }
    fun recordCorrectMistakeReview(id: Long) {
        viewModelScope.launch { quizRecordStore.recordCorrectReview(id) }
    }
    fun saveQuizHistory(history: QuizHistoryEntity) { viewModelScope.launch { quizRecordStore.saveHistory(history) } }

    fun quizExperience(subject: String) = quizRecordStore.experienceForSubject(subject)

    fun addQuizExperience(subject: String, points: Int) {
        viewModelScope.launch { quizRecordStore.addExperience(subject, points) }
    }

    fun bestScore(subject: String, difficulty: String) =
        quizRecordStore.bestScore(subject, difficulty)

    fun saveBestScore(subject: String, difficulty: String, score: Int) {
        viewModelScope.launch { quizRecordStore.saveBestScore(subject, difficulty, score) }
    }
}
