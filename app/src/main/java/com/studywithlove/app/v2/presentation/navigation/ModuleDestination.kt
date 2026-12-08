package com.studywithlove.app.v2.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studywithlove.app.v2.domain.study.StudyModule
import com.studywithlove.app.v2.presentation.atmosphere.AtmosphereScreen
import com.studywithlove.app.v2.presentation.exam.ExamScreen
import com.studywithlove.app.v2.presentation.planner.PlannerScreen
import com.studywithlove.app.v2.presentation.progress.ProgressScreen
import com.studywithlove.app.v2.presentation.progress.UsageStatsScreen
import com.studywithlove.app.v2.presentation.quiz.QuizScreen
import com.studywithlove.app.v2.presentation.study.LessonsScreen
import com.studywithlove.app.v2.presentation.navigation.LocalBottomBarPadding

@Composable
fun ModuleDestination(
    module: StudyModule,
    onBack: () -> Unit,
    completedSessions: Int,
    bestQuizScore: Int,
    currentStreak: Int,
    longestStreak: Int,
    weeklyActivity: List<com.studywithlove.app.v2.data.study.WeeklyStudyDay>,
    defaultSessionMinutes: Int,
    onSessionCompleted: () -> Unit,
    onQuizResultScreenChange: (Boolean) -> Unit,
    onQuizModePickerScreenChange: (Boolean) -> Unit,
    soundEffectsEnabled: Boolean
) {
    val contentHorizontalPadding = 8.dp
    val scrolls = module == StudyModule.PROGRESS || module == StudyModule.ACHIEVEMENTS ||
        module == StudyModule.ATMOSPHERE || module == StudyModule.EXAM || module == StudyModule.STUDY
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Keep the scroll viewport behind the floating bottom navigation.
            // A bottom spacer below the screen content provides the scrollable clearance.
            .then(
                if (scrolls) {
                    Modifier.verticalScroll(rememberScrollState())
                } else Modifier
            )
            .padding(
                horizontal = if (module == StudyModule.QUIZ) 0.dp else contentHorizontalPadding,
                vertical = if (module == StudyModule.QUIZ) 0.dp else 18.dp
            ),
        verticalArrangement = Arrangement.Top
    ) {
        if (module != StudyModule.QUIZ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Назад",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = module.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(Modifier.height(if (module == StudyModule.STUDY) 12.dp else 18.dp))
        }
        if (module == StudyModule.PROGRESS) {
            UsageStatsScreen(
                completedSessions = completedSessions,
                currentStreak = currentStreak,
                longestStreak = longestStreak,
                weeklyActivity = weeklyActivity
            )
        } else if (module == StudyModule.ACHIEVEMENTS) {
            ProgressScreen(completedSessions = completedSessions, bestQuizScore = bestQuizScore,
                currentStreak = currentStreak, longestStreak = longestStreak)
        } else if (module == StudyModule.QUIZ) {
            QuizScreen(onResultScreenChange = onQuizResultScreenChange, onModePickerScreenChange = onQuizModePickerScreenChange, onExit = onBack, soundEffectsEnabled = soundEffectsEnabled)
        } else if (module == StudyModule.PLANNER) {
            PlannerScreen()
        } else if (module == StudyModule.STUDY) {
            LessonsScreen()
        } else if (module == StudyModule.EXAM) {
            ExamScreen()
        } else if (module == StudyModule.ATMOSPHERE) {
            AtmosphereScreen()
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = module.shortDescription,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = moduleDescription(module),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Раздел уже подключён к навигации. Его функциональность будет добавляться отдельными этапами.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (module != StudyModule.QUIZ && module != StudyModule.STUDY) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onBack) {
                Text("На главную")
            }
        }
        if (scrolls) Spacer(Modifier.height(LocalBottomBarPadding.current))
    }
}

private fun moduleDescription(module: StudyModule): String = when (module) {
    StudyModule.QUIZ -> "Математика и английский язык. Здесь появятся уровни сложности, игровые сессии, таймер и результаты."
    StudyModule.PLANNER -> "Планирование учебных задач, расписание и отметки о выполнении."
    StudyModule.PROGRESS -> "Уровень, XP и твой учебный рост."
    StudyModule.ACHIEVEMENTS -> "История прогресса, серии занятий, личные рекорды и награды."
    StudyModule.ATMOSPHERE -> "Фоновые звуки и настройки атмосферы для спокойной концентрации."
    StudyModule.STUDY -> "Список уроков: добавляй темы и отмечай изученное."
    StudyModule.EXAM -> "Добавь дату экзамена и следи, сколько дней осталось."
}
