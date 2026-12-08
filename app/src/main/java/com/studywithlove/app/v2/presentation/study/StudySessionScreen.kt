package com.studywithlove.app.v2.presentation.study

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.study.FocusTimerService
import com.studywithlove.app.v2.data.study.focusBreakMinutes
import com.studywithlove.app.v2.presentation.planner.PlannerViewModel
import kotlinx.coroutines.delay

internal fun remainingStudySeconds(deadlineMillis: Long, nowMillis: Long): Int {
    val remainingMillis = (deadlineMillis - nowMillis).coerceAtLeast(0L)
    return ((remainingMillis + 999L) / 1_000L)
        .coerceAtMost(Int.MAX_VALUE.toLong())
        .toInt()
}

@Composable
fun StudySessionScreen(
    completedSessions: Int,
    defaultMinutes: Int = 25,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val plannerViewModel: PlannerViewModel = viewModel()
    val tasks by plannerViewModel.tasks.collectAsStateWithLifecycle()
    val database = remember(context) { StudyDatabase.get(context) }
    val migrator = remember(context) { LegacyDataStoreMigrator(context.applicationContext, database) }
    val lessonsFlow = remember(database) { database.studyLessonDao().observeAll() }
    val lessons by lessonsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    LaunchedEffect(migrator) { migrator.migrateIfNeeded() }
    var selectedLessonId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var lessonMenuExpanded by remember { mutableStateOf(false) }
    var taskMenuExpanded by remember { mutableStateOf(false) }
    val selectedLesson = lessons.firstOrNull { it.id == selectedLessonId }
    val selectedTask = tasks.firstOrNull { it.id == selectedTaskId }
    val selectedSubject = selectedLesson?.title ?: selectedTask?.subject ?: "Без предмета"
    val timerSnapshot = remember(context) { FocusTimerService.readSnapshot(context) }
    var selectedMinutes by remember(context) { mutableIntStateOf(timerSnapshot.defaultMinutes.coerceIn(15, 45)) }
    var remainingSeconds by remember(context) { mutableIntStateOf(timerSnapshot.remainingSeconds) }
    var endTimeMillis by remember(context) { mutableLongStateOf(timerSnapshot.deadlineMillis) }
    var isRunning by remember(context) { mutableStateOf(timerSnapshot.isRunning) }
    var isBreak by remember(context) { mutableStateOf(timerSnapshot.isBreak) }
    var completedPomodoros by remember(context) { mutableIntStateOf(timerSnapshot.completedCycles) }

    DisposableEffect(view, isRunning) {
        view.keepScreenOn = isRunning
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(isRunning, endTimeMillis) {
        if (isRunning && endTimeMillis > 0L) {
            while (true) {
                val remaining = remainingStudySeconds(endTimeMillis, System.currentTimeMillis())
                remainingSeconds = remaining
                if (remaining == 0) {
                    isRunning = false
                    endTimeMillis = 0L
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    if (!isBreak) {
                        completedPomodoros += 1
                        isBreak = true
                        remainingSeconds = focusBreakMinutes(completedPomodoros) * 60
                    } else {
                        isBreak = false
                        remainingSeconds = selectedMinutes * 60
                    }
                    break
                }
                val remainingMillis = (endTimeMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                val untilNextSecond = remainingMillis % 1_000L
                delay(if (untilNextSecond == 0L) 1_000L else untilNextSecond)
            }
        }
    }

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeText = "%02d:%02d".format(minutes, seconds)

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Связать занятие", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = { lessonMenuExpanded = true }, modifier = Modifier.fillMaxWidth(), enabled = !isRunning) {
                    Text(selectedLesson?.title ?: "Предмет / урок: $selectedSubject")
                }
                DropdownMenu(expanded = lessonMenuExpanded, onDismissRequest = { lessonMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Без привязки к уроку") }, onClick = { selectedLessonId = null; lessonMenuExpanded = false })
                    lessons.forEach { lesson -> DropdownMenuItem(text = { Text(lesson.title) }, onClick = { selectedLessonId = lesson.id; selectedTaskId = null; lessonMenuExpanded = false }) }
                }
                OutlinedButton(onClick = { taskMenuExpanded = true }, modifier = Modifier.fillMaxWidth(), enabled = !isRunning) {
                    Text(selectedTask?.title ?: "Учебная задача: не выбрана")
                }
                DropdownMenu(expanded = taskMenuExpanded, onDismissRequest = { taskMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Без задачи") }, onClick = { selectedTaskId = null; taskMenuExpanded = false })
                    tasks.filterNot { it.isCompleted }.forEach { task ->
                        DropdownMenuItem(text = { Text("${task.title} · ${task.subject}") }, onClick = {
                            selectedTaskId = task.id
                            selectedLessonId = task.lessonId
                            taskMenuExpanded = false
                        })
                    }
                }
                Text("Время будет записано в предмет «$selectedSubject»", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 26.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when {
                        isRunning && isBreak -> "ВРЕМЯ ОТДОХНУТЬ"
                        isRunning -> "РЕЖИМ ФОКУСА"
                        isBreak -> "ПЕРЕРЫВ"
                        else -> "POMODORO"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.height(14.dp))
                Text(timeText, style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Text(
                    when {
                        isRunning && isBreak -> "Отдохни перед следующим циклом"
                        isRunning -> "Убери отвлекающие факторы и сосредоточься"
                        isBreak -> "Перерыв завершён — можно продолжать"
                        else -> "Чередуй фокус и короткие перерывы"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(22.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45).forEach { duration ->
                        val selected = selectedMinutes == duration
                        if (selected) {
                            Button(onClick = {
                                selectedMinutes = duration
                                if (!isBreak) remainingSeconds = duration * 60
                                endTimeMillis = 0L
                                isRunning = false
                                FocusTimerService.reset(context, duration)
                                FocusTimerService.reset(context, duration)
                            }, modifier = Modifier.weight(1f), enabled = !isRunning && !isBreak) {
                                Text("$duration мин")
                            }
                        } else {
                            OutlinedButton(onClick = {
                                selectedMinutes = duration
                                if (!isBreak) remainingSeconds = duration * 60
                                endTimeMillis = 0L
                                isRunning = false
                            }, modifier = Modifier.weight(1f), enabled = !isRunning && !isBreak) {
                                Text("$duration мин")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Завершено циклов: $completedPomodoros",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = {
                        if (isRunning) {
                            remainingSeconds = remainingStudySeconds(endTimeMillis, System.currentTimeMillis())
                            endTimeMillis = 0L
                            isRunning = false
                            FocusTimerService.pause(context)
                        } else {
                            if (remainingSeconds == 0) {
                                remainingSeconds = (if (isBreak) focusBreakMinutes(completedPomodoros) else selectedMinutes) * 60
                            }
                            endTimeMillis = System.currentTimeMillis() + remainingSeconds * 1_000L
                            isRunning = true
                            FocusTimerService.start(context, remainingSeconds, isBreak, completedPomodoros, selectedMinutes, selectedSubject, selectedTaskId, selectedLessonId)
                        }
                    }, modifier = Modifier.weight(1f)) {
                        Text(if (isRunning) "Пауза" else "Старт")
                    }
                    OutlinedButton(onClick = {
                        isRunning = false
                        endTimeMillis = 0L
                        isBreak = false
                        remainingSeconds = selectedMinutes * 60
                        FocusTimerService.reset(context, selectedMinutes)
                    }, modifier = Modifier.weight(1f)) {
                        Text("Сбросить")
                    }
                }
                if (isBreak && !isRunning) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        isBreak = false
                        remainingSeconds = selectedMinutes * 60
                        FocusTimerService.reset(context, selectedMinutes)
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Пропустить перерыв")
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        val minutesBySubjectFlow = remember(database) { database.studySessionDao().observeMinutesBySubject() }
        val minutesBySubject by minutesBySubjectFlow.collectAsStateWithLifecycle(initialValue = emptyList())
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Время по предметам", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (minutesBySubject.isEmpty()) Text("После первой фокус-сессии здесь появится статистика.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                else minutesBySubject.forEach { item ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.subject, style = MaterialTheme.typography.bodyMedium)
                        Text("${item.totalMinutes / 60} ч ${item.totalMinutes % 60} мин", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Завершённые сессии", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(completedSessions.toString(), style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
                Text("Учись в своём темпе", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
