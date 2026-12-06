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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onSessionCompleted: () -> Unit
) {
    val view = LocalView.current
    var selectedMinutes by rememberSaveable(defaultMinutes) {
        mutableIntStateOf(defaultMinutes.coerceIn(15, 45))
    }
    var remainingSeconds by rememberSaveable(defaultMinutes) {
        mutableIntStateOf(defaultMinutes.coerceIn(15, 45) * 60)
    }
    var endTimeMillis by rememberSaveable(defaultMinutes) { mutableLongStateOf(0L) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var isBreak by rememberSaveable { mutableStateOf(false) }
    var completedPomodoros by rememberSaveable { mutableIntStateOf(0) }
    val breakMinutes = 5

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
                        onSessionCompleted()
                        isBreak = true
                        remainingSeconds = breakMinutes * 60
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
                        } else {
                            if (remainingSeconds == 0) {
                                remainingSeconds = (if (isBreak) breakMinutes else selectedMinutes) * 60
                            }
                            endTimeMillis = System.currentTimeMillis() + remainingSeconds * 1_000L
                            isRunning = true
                        }
                    }, modifier = Modifier.weight(1f)) {
                        Text(if (isRunning) "Пауза" else "Старт")
                    }
                    OutlinedButton(onClick = {
                        isRunning = false
                        endTimeMillis = 0L
                        isBreak = false
                        remainingSeconds = selectedMinutes * 60
                    }, modifier = Modifier.weight(1f)) {
                        Text("Сбросить")
                    }
                }
                if (isBreak && !isRunning) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        isBreak = false
                        remainingSeconds = selectedMinutes * 60
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Пропустить перерыв")
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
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
