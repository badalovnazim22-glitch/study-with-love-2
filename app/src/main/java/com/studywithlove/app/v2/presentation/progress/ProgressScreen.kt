package com.studywithlove.app.v2.presentation.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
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

@Composable
fun ProgressScreen(completedSessions: Int, bestQuizScore: Int = 0) {
    val colors = MaterialTheme.colorScheme
    val xp = completedSessions.coerceAtLeast(0) * 25
    val xpPerLevel = 250
    val level = xp / xpPerLevel + 1
    val xpInLevel = xp % xpPerLevel
    val levelProgress = xpInLevel / xpPerLevel.toFloat()
    val xpRemaining = xpPerLevel - xpInLevel
    data class Reward(val emoji: String, val title: String, val description: String, val target: Int)
    val rewards = listOf(
        Reward("🌱", "Первый шаг", "Заверши первое занятие", 1),
        Reward("🔥", "В ритме", "Заверши 3 занятия", 3),
        Reward("⭐", "Уверенный старт", "Заверши 5 занятий", 5),
        Reward("📚", "Любознательный", "Заверши 10 занятий", 10),
        Reward("🎯", "Фокус", "Заверши 15 занятий", 15),
        Reward("🏅", "Настойчивость", "Заверши 20 занятий", 20),
        Reward("💎", "Мастер фокуса", "Заверши 30 занятий", 30),
        Reward("🧠", "Эрудит", "Заверши 40 занятий", 40),
        Reward("🚀", "На подъёме", "Заверши 50 занятий", 50),
        Reward("🌟", "Постоянство", "Заверши 75 занятий", 75),
        Reward("👑", "Легенда учёбы", "Заверши 100 занятий", 100),
        Reward("🏆", "Гранд-мастер", "Заверши 150 занятий", 150)
    )
    val nextReward = rewards.firstOrNull { completedSessions < it.target }

    Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Column {
            Text("ТВОЙ ПУТЬ", color = colors.primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("Достижения", style = MaterialTheme.typography.headlineSmall, color = colors.onBackground, fontWeight = FontWeight.Bold)
            Text("Зарабатывай XP за занятия, повышай уровень и открывай награды.",
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = colors.primaryContainer)) {
            Column(Modifier.padding(19.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ТВОЙ УРОВЕНЬ", color = colors.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Уровень $level", color = colors.onPrimaryContainer,
                            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("✦", color = colors.primary, style = MaterialTheme.typography.displaySmall)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$xp XP", color = colors.onPrimaryContainer, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("$xpRemaining XP до уровня " + (level + 1), color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelMedium)
                }
                LinearProgressIndicator(progress = { levelProgress }, modifier = Modifier.fillMaxWidth(),
                    color = colors.primary, trackColor = colors.onPrimaryContainer.copy(alpha = 0.12f))
                Text("За каждое завершённое занятие начисляется 25 XP.",
                    color = colors.onPrimaryContainer.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("СЛЕДУЮЩАЯ НАГРАДА", color = colors.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(nextReward?.title ?: "Все награды открыты!", color = colors.onSurface,
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(nextReward?.let { "Ещё " + (it.target - completedSessions) + " занятий" }
                        ?: "Ты достиг максимальной цели — 150 занятий.",
                        color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Text(nextReward?.emoji ?: "🏆", style = MaterialTheme.typography.headlineLarge)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ТВОИ ДОСТИЖЕНИЯ", modifier = Modifier.weight(1f), color = colors.primary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(rewards.count { completedSessions >= it.target }.toString() + "/" + rewards.size,
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
        rewards.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { reward ->
                    val unlocked = completedSessions >= reward.target
                    val progress = (completedSessions.toFloat() / reward.target).coerceIn(0f, 1f)
                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor =
                            if (unlocked) colors.primary.copy(alpha = 0.12f) else colors.surface)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(reward.emoji, style = MaterialTheme.typography.titleLarge)
                            Text(reward.title, color = colors.onSurface, fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall)
                            Text(reward.description, color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall, minLines = 2)
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(4.dp),
                                color = if (unlocked) colors.primary else colors.secondary, trackColor = colors.surfaceVariant)
                            Text(if (unlocked) "Открыто" else completedSessions.toString() + "/" + reward.target,
                                color = if (unlocked) colors.primary else colors.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (bestQuizScore > 0) {
            Text("Лучший результат викторины: $bestQuizScore баллов",
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}
