package com.studywithlove.app.v2.presentation.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Composable
fun ProgressScreen(completedSessions: Int, bestQuizScore: Int = 0) {
    val colors = MaterialTheme.colorScheme
    val completed = completedSessions.coerceAtLeast(0)
    val xp = completed * 25
    val xpPerLevel = 250
    val level = xp / xpPerLevel + 1
    val xpInLevel = xp % xpPerLevel
    val levelProgress = xpInLevel / xpPerLevel.toFloat()
    val xpRemaining = xpPerLevel - xpInLevel
    data class Reward(val icon: String, val title: String, val description: String, val target: Int)
    val rewards = listOf(
        Reward("🌱", "Первый шаг", "Заверши 1 занятие", 1),
        Reward("🔥", "В ритме", "Заверши 3 занятия", 3),
        Reward("⭐", "Уверенный старт", "Заверши 5 занятий", 5),
        Reward("📚", "Книголюб", "Заверши 10 занятий", 10),
        Reward("🎯", "Фокус", "Заверши 15 занятий", 15),
        Reward("🏅", "Настойчивость", "Заверши 20 занятий", 20),
        Reward("💎", "Мастер фокуса", "Заверши 30 занятий", 30),
        Reward("🧠", "Эрудит", "Заверши 40 занятий", 40),
        Reward("🚀", "На подъёме", "Заверши 50 занятий", 50),
        Reward("🌟", "Постоянство", "Заверши 75 занятий", 75),
        Reward("👑", "Легенда учёбы", "Заверши 100 занятий", 100),
        Reward("🏆", "Гранд-мастер", "Заверши 150 занятий", 150),
        Reward("🧭", "Исследователь", "Заверши 175 занятий", 175),
        Reward("🪄", "Вдохновение", "Заверши 200 занятий", 200),
        Reward("🛡️", "Стальная воля", "Заверши 225 занятий", 225),
        Reward("🦉", "Мудрец", "Заверши 250 занятий", 250),
        Reward("⚡", "Молниеносный", "Заверши 275 занятий", 275),
        Reward("🪐", "Покоритель", "Заверши 300 занятий", 300),
        Reward("🎨", "Творец знаний", "Заверши 350 занятий", 350),
        Reward("🧩", "Стратег", "Заверши 400 занятий", 400),
        Reward("🦋", "Перерождение", "Заверши 450 занятий", 450),
        Reward("🔭", "Первопроходец", "Заверши 500 занятий", 500),
        Reward("💫", "Сверхновая", "Заверши 600 занятий", 600),
        Reward("🏰", "Хранитель знаний", "Заверши 750 занятий", 750),
        Reward("🌌", "Вершина мастерства", "Заверши 1000 занятий", 1000)
    )
    val nextReward = rewards.firstOrNull { completed < it.target }

    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = colors.primaryContainer)
        ) {
            Column(Modifier.padding(19.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ТВОЙ УРОВЕНЬ", color = colors.primary,
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Уровень $level", color = colors.onPrimaryContainer,
                            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("✦", color = colors.primary, style = MaterialTheme.typography.displaySmall)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$xp XP", color = colors.onPrimaryContainer,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("$xpRemaining XP до уровня ${level + 1}",
                        color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelMedium)
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    LinearProgressIndicator(progress = { levelProgress }, modifier = Modifier.fillMaxWidth(),
                        color = colors.primary, trackColor = colors.onPrimaryContainer.copy(alpha = 0.12f))
                }
                Text("За каждое завершённое занятие начисляется 25 XP.",
                    color = colors.onPrimaryContainer.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface)
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("СЛЕДУЮЩАЯ НАГРАДА", color = colors.primary,
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(nextReward?.title ?: "Все награды открыты!", color = colors.onSurface,
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(nextReward?.let { "Ещё ${it.target - completed} занятий" }
                        ?: "Открыты все 25 достижений",
                        color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }
                Text(nextReward?.icon ?: "🏆", style = MaterialTheme.typography.headlineMedium)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ТВОИ ДОСТИЖЕНИЯ", modifier = Modifier.weight(1f), color = colors.primary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text("${rewards.count { completed >= it.target }}/25",
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
        val achievementColors = listOf(
            Color(0xFFFFB74D), Color(0xFFFF7043), Color(0xFFFFCA28),
            Color(0xFF64B5F6), Color(0xFF4DB6AC), Color(0xFF9575CD),
            Color(0xFF7986CB), Color(0xFF4FC3F7), Color(0xFF81C784),
            Color(0xFFF06292), Color(0xFFBA68C8), Color(0xFFFF8A65)
        )
        rewards.chunked(3).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { columnIndex, reward ->
                    val accent = achievementColors[(rowIndex * 3 + columnIndex) % achievementColors.size]
                    val unlocked = completed >= reward.target
                    val progress = (completed.toFloat() / reward.target).coerceIn(0f, 1f)
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor =
                            accent.copy(alpha = if (unlocked) 0.27f else 0.13f))
                    ) {
                        Box(Modifier.fillMaxWidth()) {
                            Text(
                                reward.icon,
                                modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer { alpha = 0.16f },
                                fontSize = 58.sp
                            )
                            Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(reward.title, color = colors.onSurface, fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(reward.description, color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall, minLines = 2)
                                Spacer(Modifier.height(2.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    LinearProgressIndicator(progress = { progress },
                                        modifier = Modifier.fillMaxWidth().height(5.dp),
                                        color = accent,
                                        trackColor = colors.surfaceVariant)
                                }
                                Text(if (unlocked) "Открыто" else "$completed/${reward.target}",
                                    color = if (unlocked) accent else colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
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
