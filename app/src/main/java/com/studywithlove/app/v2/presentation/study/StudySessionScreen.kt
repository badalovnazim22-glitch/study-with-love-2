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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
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
    var selectedMinutes by remember(context) { mutableIntStateOf(timerSnapshot.defaultMinutes.coerceIn(1, 180)) }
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

    var showTimeDialog by rememberSaveable { mutableStateOf(false) }
    var selectedSummaryInfo by rememberSaveable { mutableStateOf<String?>(null) }
    var editedMinutes by rememberSaveable { mutableStateOf(selectedMinutes.toString()) }
    val minutesBySubjectFlow = remember(database) { database.studySessionDao().observeMinutesBySubject() }
    val minutesBySubject by minutesBySubjectFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val totalSubjectMinutes = minutesBySubject.sumOf { it.totalMinutes }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WaterTimerOrb(
            timeText = timeText,
            progress = elapsedProgress,
            isRunning = isRunning,
            isBreak = isBreak,
            onTimeClick = {
                editedMinutes = (remainingSeconds / 60).coerceAtLeast(1).toString()
                showTimeDialog = true
            },
            onStart = {
                if (!isRunning) {
                    if (remainingSeconds == 0) remainingSeconds = (if (isBreak) focusBreakMinutes(completedPomodoros) else selectedMinutes) * 60
                    endTimeMillis = System.currentTimeMillis() + remainingSeconds * 1_000L
                    isRunning = true
                    FocusTimerService.start(context, remainingSeconds, isBreak, completedPomodoros, selectedMinutes,
                        selectedSubject, selectedTaskId, selectedLessonId)
                }
            },
            onPause = {
                if (isRunning) {
                    remainingSeconds = remainingStudySeconds(endTimeMillis, System.currentTimeMillis())
                    endTimeMillis = 0L
                    isRunning = false
                    FocusTimerService.pause(context)
                }
            },
            onReset = {
                isRunning = false
                endTimeMillis = 0L
                isBreak = false
                remainingSeconds = selectedMinutes * 60
                FocusTimerService.reset(context, selectedMinutes)
            },
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            when {
                isRunning && isBreak -> "Время восстановить силы"
                isRunning -> "Сосредоточься на главном"
                isBreak -> "Перерыв завершён — можно продолжать"
                else -> "Каждая минута приближает к цели"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimerSummaryCard(
                modifier = Modifier.weight(1f),
                label = "Фокус-сессии",
                value = completedPomodoros.toString(),
                accent = MaterialTheme.colorScheme.primary,
                onClick = { selectedSummaryInfo = "Фокус-сессии" }
            )
            TimerSummaryCard(
                modifier = Modifier.weight(1f),
                label = "По предметам",
                value = if (totalSubjectMinutes >= 60) "${totalSubjectMinutes / 60} ч ${totalSubjectMinutes % 60} м" else "${totalSubjectMinutes} мин",
                accent = MaterialTheme.colorScheme.secondary,
                onClick = { selectedSummaryInfo = "По предметам" }
            )
            TimerSummaryCard(
                modifier = Modifier.weight(1f),
                label = "Завершено",
                value = completedSessions.toString(),
                accent = MaterialTheme.colorScheme.tertiary,
                onClick = { selectedSummaryInfo = "Завершено" }
            )
        }
    }

    selectedSummaryInfo?.let { info ->
        val details = when (info) {
            "Фокус-сессии" -> "Завершено циклов фокусировки: $completedPomodoros. Здесь отображается число законченных циклов."
            "По предметам" -> "Всего учебного времени: $totalSubjectMinutes минут. Учитывается время завершённых учебных сессий."
            else -> "Всего завершено учебных сессий: $completedSessions."
        }
        AlertDialog(
            onDismissRequest = { selectedSummaryInfo = null },
            title = { Text(info) },
            text = { Text(details) },
            confirmButton = { TextButton(onClick = { selectedSummaryInfo = null }) { Text("Понятно") } }
        )
    }

    if (showTimeDialog) {
        AlertDialog(
            onDismissRequest = { showTimeDialog = false },
            title = { Text("Время таймера") },
            text = {
                OutlinedTextField(
                    value = editedMinutes,
                    onValueChange = { editedMinutes = it.filter(Char::isDigit).take(3) },
                    label = { Text("Минуты") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = editedMinutes.toIntOrNull()?.coerceIn(1, 180)
                    if (value != null && !isRunning) {
                        selectedMinutes = value
                        remainingSeconds = value * 60
                        isBreak = false
                        endTimeMillis = 0L
                        FocusTimerService.reset(context, value)
                    }
                    showTimeDialog = false
                }, enabled = !isRunning && (editedMinutes.toIntOrNull()?.let { it in 1..180 } == true)) {
                    Text("Сохранить")
                }
            },
            dismissButton = { TextButton(onClick = { showTimeDialog = false }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun WaterTimerOrb(
    timeText: String,
    progress: Float,
    isRunning: Boolean,
    isBreak: Boolean,
    onTimeClick: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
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
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val waterBase = primary.copy(alpha = 1f)
    val waterTop = waterBase
    val waterBottom = primary.copy(alpha = 0.94f)
    val track = primary.copy(alpha = 0.30f)
    val ringBrush = Brush.sweepGradient(
        listOf(primary.copy(alpha = 0.95f), secondary, tertiary, primary.copy(alpha = 0.95f))
    )

    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(3.dp)) {
            val diameter = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = diameter / 2f
            val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height)) }
            drawCircle(ringBrush, radius = radius, center = center)
            drawCircle(track, radius = radius - 4.dp.toPx(), center = center)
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
            }
            drawCircle(primary.copy(alpha = 0.20f), radius = radius - 1.dp.toPx(), center = center,
                style = Stroke(width = 1.5.dp.toPx()))
            drawCircle(Color.White.copy(alpha = 0.42f), radius = radius - 7.dp.toPx(), center = center,
                style = Stroke(width = 1.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (isBreak) "ПЕРЕРЫВ" else "ФОКУС",
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Text(
                timeText,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onTimeClick).padding(horizontal = 8.dp, vertical = 1.dp),
                color = Color.White,
                fontSize = 54.sp,
                lineHeight = 60.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TimerOrbButton(symbol = "▶", description = "Старт", enabled = !isRunning, onClick = onStart)
                TimerOrbButton(symbol = "Ⅱ", description = "Пауза", enabled = isRunning, onClick = onPause)
                TimerOrbButton(symbol = "↺", description = "Сбросить", enabled = true, onClick = onReset)
            }
        }
    }
}

@Composable
private fun TimerOrbButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.size(38.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = Color.White.copy(alpha = if (enabled) 0.22f else 0.10f),
        contentColor = Color.White
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TimerSummaryCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.height(76.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(value, color = accent, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
