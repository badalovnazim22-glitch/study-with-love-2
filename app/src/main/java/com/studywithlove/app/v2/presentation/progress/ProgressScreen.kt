package com.studywithlove.app.v2.presentation.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studywithlove.app.v2.data.study.WeeklyStudyDay

@Composable
fun ProgressScreen(completedSessions: Int, bestQuizScore: Int = 0, weeklyActivity: List<WeeklyStudyDay> = emptyList()) {
    val milestones = listOf(1, 5, 10, 25, 50, 100)
    val next = milestones.firstOrNull { completedSessions < it } ?: 100
    val previous = milestones.lastOrNull { completedSessions >= it } ?: 0
    val progress = if (next == previous) 1f else
        ((completedSessions - previous).toFloat() / (next - previous).toFloat()).coerceIn(0f, 1f)

    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text("ТВОЙ ПУТЬ", color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("Прогресс и достижения", style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
            Text("Каждое занятие приближает тебя к цели.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium)
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ЗАВЕРШЁННЫЕ ЗАНЯТИЯ", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(completedSessions.toString(), color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                    Text(" занятий", color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 9.dp))
                }
                Text(if (completedSessions == 0) "Начни с первой учебной сессии"
                    else "Отличная работа. Продолжай в своём темпе.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                Text(if (completedSessions >= 100) "Все основные рубежи пройдены!"
                    else "Следующая цель: $next занятий",
                    color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("АКТИВНОСТЬ ЗА 7 ДНЕЙ", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (weeklyActivity.isEmpty()) {
                    Text("История занятий появится после первой завершённой сессии.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                } else {
                    val maxSessions = (weeklyActivity.maxOfOrNull { it.sessions } ?: 0).coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        weeklyActivity.forEach { day ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(if (day.sessions > 0) day.sessions.toString() else " ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(5.dp))
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier.fillMaxWidth().height(72.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier.fillMaxWidth(0.72f)
                                            .height((72f * day.sessions / maxSessions).coerceAtLeast(if (day.sessions > 0) 8f else 3f).dp)
                                            .background(
                                                if (day.sessions > 0) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant,
                                                RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp)
                                            )
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(day.label, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Text("Занятий за неделю: ${weeklyActivity.sumOf { it.sessions }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (bestQuizScore > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surface
            )
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("РЕЗУЛЬТАТЫ ВИКТОРИНЫ", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(if (bestQuizScore > 0) "Лучший результат: $bestQuizScore баллов"
                    else "Пройди первую викторину, чтобы открыть это достижение.",
                    color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                Text(if (bestQuizScore >= 8) "Награда открыта: Знаток викторин"
                    else "Цель: набрать 8 баллов в одном раунде",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        Text("ТВОИ НАГРАДЫ", color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        data class Reward(val emoji: String, val title: String, val description: String, val target: Int)
        val rewards = listOf(
            Reward("🌱", "Первый шаг", "Заверши первое занятие", 1),
            Reward("🔥", "В ритме", "Заверши 5 занятий", 5),
            Reward("⭐", "Уверенный старт", "Заверши 10 занятий", 10),
            Reward("🏅", "Настойчивость", "Заверши 25 занятий", 25),
            Reward("💎", "Мастер фокуса", "Заверши 50 занятий", 50),
            Reward("👑", "Легенда учёбы", "Заверши 100 занятий", 100)
        )
        rewards.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { reward ->
                    val unlocked = completedSessions >= reward.target
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                            else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(reward.emoji, style = MaterialTheme.typography.headlineMedium)
                            Text(reward.title, color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(reward.description, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall)
                            Text(if (unlocked) "Открыто" else "Пока закрыто",
                                color = if (unlocked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
