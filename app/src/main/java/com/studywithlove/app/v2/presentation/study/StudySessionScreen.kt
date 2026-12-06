package com.studywithlove.app.v2.presentation.study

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Returns a ceiling-rounded countdown in seconds. Using an absolute deadline keeps the timer
 * accurate when Android pauses composition while the app is in the background.
 */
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
    var selectedMinutes by rememberSaveable(defaultMinutes) {
        mutableIntStateOf(defaultMinutes.coerceIn(15, 45))
    }
    var remainingSeconds by rememberSaveable(defaultMinutes) {
        mutableIntStateOf(defaultMinutes.coerceIn(15, 45) * 60)
    }
    var endTimeMillis by rememberSaveable(defaultMinutes) {
        mutableLongStateOf(0L)
    }
    var isRunning by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(isRunning, endTimeMillis) {
        if (isRunning && endTimeMillis > 0L) {
            while (true) {
                val remaining = remainingStudySeconds(
                    deadlineMillis = endTimeMillis,
                    nowMillis = System.currentTimeMillis()
                )
                remainingSeconds = remaining
                if (remaining == 0) {
                    isRunning = false
                    endTimeMillis = 0L
                    onSessionCompleted()
                    break
                }

                // Wake only when the displayed second changes instead of recomposing 5 times/second.
                val remainingMillis = (endTimeMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                val untilNextSecond = remainingMillis % 1_000L
                delay(if (untilNextSecond == 0L) 1_000L else untilNextSecond)
            }
        }
    }

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeText = "%02d:%02d".format(minutes, seconds)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(vertical = 28.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isRunning) "СОСРЕДОТОЧЬСЯ" else "ВРЕМЯ ДЛЯ СЕБЯ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isRunning) "Сессия идёт — ты справляешься"
                    else "Выбери длительность и начни заниматься",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 25, 45).forEach { duration ->
                        val selected = selectedMinutes == duration
                        if (selected) {
                            Button(
                                onClick = {
                                    selectedMinutes = duration
                                    remainingSeconds = duration * 60
                                    endTimeMillis = 0L
                                    isRunning = false
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !isRunning,
                                colors = ButtonDefaults.buttonColors()
                            ) {
                                Text("$duration мин")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    selectedMinutes = duration
                                    remainingSeconds = duration * 60
                                    endTimeMillis = 0L
                                    isRunning = false
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !isRunning
                            ) {
                                Text("$duration мин")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (isRunning) {
                                val remaining = remainingStudySeconds(
                                    deadlineMillis = endTimeMillis,
                                    nowMillis = System.currentTimeMillis()
                                )
                                remainingSeconds = remaining
                                endTimeMillis = 0L
                                isRunning = false
                                if (remaining == 0) onSessionCompleted()
                            } else {
                                if (remainingSeconds == 0) {
                                    remainingSeconds = selectedMinutes * 60
                                }
                                endTimeMillis = System.currentTimeMillis() +
                                    remainingSeconds * 1_000L
                                isRunning = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isRunning) "Пауза" else "Старт")
                    }
                    OutlinedButton(
                        onClick = {
                            isRunning = false
                            endTimeMillis = 0L
                            remainingSeconds = selectedMinutes * 60
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Сбросить")
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "Завершённые сессии",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        completedSessions.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    "Учись в своём темпе",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
