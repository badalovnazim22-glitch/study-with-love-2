package com.studywithlove.app.v2.presentation.study

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import kotlin.math.sin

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

    val totalSeconds = if (isBreak) focusBreakMinutes(completedPomodoros).coerceAtLeast(1) * 60 else selectedMinutes * 60
    val elapsedProgress = (1f - remainingSeconds.toFloat() / totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeText = "%02d:%02d".format(minutes, seconds)

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("ВРЕМЯ ДЛЯ СЕБЯ И УЧЁБЫ", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary, letterSpacing = 1.7.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))

        WaterTimerOrb(
            timeText = timeText,
            progress = elapsedProgress,
            isRunning = isRunning,
            isBreak = isBreak,
            modifier = Modifier.fillMaxWidth(0.88f)
        )

        Spacer(Modifier.height(8.dp))
        Text(
            when {
                isRunning && isBreak -> "Время восстановить силы"
                isRunning -> "Сосредоточься на главном"
                isBreak -> "Перерыв завершён — можно продолжать"
                else -> "Каждая минута приближает к цели"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(42.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("◷", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isBreak) "ПЕРЕРЫВ" else "ФОКУС-СЕССИЯ",
                            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(if (selectedSubject == "Без предмета") "Время для важного" else selectedSubject,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Pomodoro · 25/5 · цикл ${(completedPomodoros % 4) + 1}/4",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("✦", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
                }

                OutlinedButton(onClick = { lessonMenuExpanded = true }, modifier = Modifier.fillMaxWidth(), enabled = !isRunning) {
                    Text(selectedLesson?.title ?: "Выбрать предмет или урок", maxLines = 1)
                }
                DropdownMenu(expanded = lessonMenuExpanded, onDismissRequest = { lessonMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Без привязки к уроку") }, onClick = { selectedLessonId = null; lessonMenuExpanded = false })
                    lessons.forEach { lesson ->
                        DropdownMenuItem(text = { Text(lesson.title) }, onClick = {
                            selectedLessonId = lesson.id; selectedTaskId = null; lessonMenuExpanded = false
                        })
                    }
                }
                OutlinedButton(onClick = { taskMenuExpanded = true }, modifier = Modifier.fillMaxWidth(), enabled = !isRunning) {
                    Text(selectedTask?.title ?: "Связать с учебной задачей", maxLines = 1)
                }
                DropdownMenu(expanded = taskMenuExpanded, onDismissRequest = { taskMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Без задачи") }, onClick = { selectedTaskId = null; taskMenuExpanded = false })
                    tasks.filterNot { it.isCompleted }.forEach { task ->
                        DropdownMenuItem(text = { Text("${task.title} · ${task.subject}") }, onClick = {
                            selectedTaskId = task.id; selectedLessonId = task.lessonId; taskMenuExpanded = false
                        })
                    }
                }
                Text("Время будет записано в предмет «$selectedSubject»",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(15, 25, 45).forEach { duration ->
                val selected = selectedMinutes == duration
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isRunning && !isBreak) {
                            selectedMinutes = duration
                            remainingSeconds = duration * 60
                            endTimeMillis = 0L
                            FocusTimerService.reset(context, duration)
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$duration", color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("минут", color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    if (isRunning) {
                        remainingSeconds = remainingStudySeconds(endTimeMillis, System.currentTimeMillis())
                        endTimeMillis = 0L
                        isRunning = false
                        FocusTimerService.pause(context)
                    } else {
                        if (remainingSeconds == 0) remainingSeconds = (if (isBreak) focusBreakMinutes(completedPomodoros) else selectedMinutes) * 60
                        endTimeMillis = System.currentTimeMillis() + remainingSeconds * 1_000L
                        isRunning = true
                        FocusTimerService.start(context, remainingSeconds, isBreak, completedPomodoros, selectedMinutes,
                            selectedSubject, selectedTaskId, selectedLessonId)
                    }
                },
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(if (isRunning) "Пауза" else "Начать фокус", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    isRunning = false; endTimeMillis = 0L; isBreak = false
                    remainingSeconds = selectedMinutes * 60
                    FocusTimerService.reset(context, selectedMinutes)
                },
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(18.dp)
            ) { Text("Сбросить") }
        }
        if (isBreak && !isRunning) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                isBreak = false; remainingSeconds = selectedMinutes * 60
                FocusTimerService.reset(context, selectedMinutes)
            }, modifier = Modifier.fillMaxWidth()) { Text("Пропустить перерыв") }
        }

        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TimerMetric("ЦИКЛЫ", completedPomodoros.toString())
            TimerMetric("СЕССИИ", completedSessions.toString())
            TimerMetric("РЕЖИМ", if (isBreak) "Отдых" else "Фокус")
        }

        Spacer(Modifier.height(18.dp))
        val minutesBySubjectFlow = remember(database) { database.studySessionDao().observeMinutesBySubject() }
        val minutesBySubject by minutesBySubjectFlow.collectAsStateWithLifecycle(initialValue = emptyList())
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Время по предметам", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (minutesBySubject.isEmpty()) {
                    Text("После первой фокус-сессии здесь появится статистика.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                } else minutesBySubject.forEach { item ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.subject, style = MaterialTheme.typography.bodyMedium)
                        Text("${item.totalMinutes / 60} ч ${item.totalMinutes % 60} мин",
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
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
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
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

@Composable
private fun WaterTimerOrb(
    timeText: String,
    progress: Float,
    isRunning: Boolean,
    isBreak: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "water-fill-progress"
    )
    val waveTransition = rememberInfiniteTransition(label = "water-wave")
    val wavePhase by waveTransition.animateFloat(
        initialValue = 0f, targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(if (isRunning) 2600 else 5200, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart),
        label = "water-wave-phase"
    )
    val primary = MaterialTheme.colorScheme.primary
    val waterTop = if (isBreak) Color(0xFF8C83D8) else Color(0xFF56C7D5)
    val waterBottom = if (isBreak) Color(0xFF6255A6) else Color(0xFF269EBC)
    val track = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(3.dp)) {
            val diameter = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = diameter / 2f
            val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height)) }
            drawCircle(track, radius = radius, center = center)
            clipPath(circle) {
                val waterY = size.height * (1f - animatedProgress)
                val amplitude = size.height * if (isRunning) 0.022f else 0.012f
                val path = Path().apply {
                    moveTo(0f, waterY)
                    for (step in 0..48) {
                        val x = size.width * step / 48f
                        val angle = (step / 48f * Math.PI * 2.0).toFloat()
                        val y = waterY + sin(angle + wavePhase).toFloat() * amplitude
                        lineTo(x, y)
                    }
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(path, Brush.verticalGradient(listOf(waterTop, waterBottom), startY = waterY, endY = size.height))
                drawLine(Color.White.copy(alpha = 0.30f), Offset(0f, waterY), Offset(size.width, waterY),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            drawCircle(primary.copy(alpha = 0.20f), radius = radius - 1.dp.toPx(), center = center,
                style = Stroke(width = 1.5.dp.toPx()))
            drawCircle(Color.White.copy(alpha = 0.42f), radius = radius - 7.dp.toPx(), center = center,
                style = Stroke(width = 1.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (isBreak) "BREAK TIME" else "FOCUS TIME",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                style = MaterialTheme.typography.labelMedium, letterSpacing = 2.2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(timeText, color = Color(0xFF30265F), fontSize = 48.sp, lineHeight = 54.sp,
                fontWeight = FontWeight.ExtraBold)
            Text(if (isRunning) "ТАЙМЕР ИДЁТ" else "ВРЕМЯ ДЛЯ ФОКУСА",
                color = Color(0xFF30265F).copy(alpha = 0.78f),
                style = MaterialTheme.typography.labelSmall, letterSpacing = 1.5.sp)
        }
    }
}

@Composable
private fun TimerMetric(label: String, value: String) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.padding(0.dp)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 0.8.sp)
        }
    }
}
