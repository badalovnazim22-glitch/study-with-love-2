package com.studywithlove.app.v2.presentation.progress

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class AchievementMetric { SESSIONS, STREAK, QUIZ }

private data class Achievement(
    val icon: String,
    val title: String,
    val description: String,
    val target: Int,
    val metric: AchievementMetric,
    val bonusXp: Int = 15
)

private fun russianSessions(count: Int): String {
    val value = count % 100
    val last = count % 10
    val noun = when {
        value in 11..14 -> "занятий"
        last == 1 -> "занятие"
        last in 2..4 -> "занятия"
        else -> "занятий"
    }
    return "$count $noun"
}

@Composable
fun ProgressScreen(
    completedSessions: Int,
    bestQuizScore: Int = 0,
    currentStreak: Int = 0,
    longestStreak: Int = 0
) {
    val colors = MaterialTheme.colorScheme
    val completed = completedSessions.coerceAtLeast(0)
    val streak = maxOf(currentStreak, 0)
    val bestStreak = maxOf(longestStreak, streak)
    val rewards = listOf(
        Achievement("🌱", "Первый шаг", "Заверши 1 занятие", 1, AchievementMetric.SESSIONS),
        Achievement("🔥", "В ритме", "Заверши 3 занятия", 3, AchievementMetric.SESSIONS),
        Achievement("⭐", "Первые успехи", "Заверши 5 занятий", 5, AchievementMetric.SESSIONS),
        Achievement("📚", "Книголюб", "Заверши 10 занятий", 10, AchievementMetric.SESSIONS),
        Achievement("🎯", "Фокус", "Заверши 15 занятий", 15, AchievementMetric.SESSIONS),
        Achievement("🏅", "Настойчивость", "Заверши 20 занятий", 20, AchievementMetric.SESSIONS),
        Achievement("💎", "Мастер фокуса", "Заверши 30 занятий", 30, AchievementMetric.SESSIONS),
        Achievement("🧠", "Эрудит", "Заверши 40 занятий", 40, AchievementMetric.SESSIONS),
        Achievement("🚀", "На подъёме", "Заверши 50 занятий", 50, AchievementMetric.SESSIONS),
        Achievement("🌟", "Постоянство", "Заверши 75 занятий", 75, AchievementMetric.SESSIONS),
        Achievement("👑", "Легенда учёбы", "Заверши 100 занятий", 100, AchievementMetric.SESSIONS),
        Achievement("🏆", "Гранд-мастер", "Заверши 150 занятий", 150, AchievementMetric.SESSIONS),
        Achievement("🧭", "Исследователь", "Заверши 200 занятий", 200, AchievementMetric.SESSIONS),
        Achievement("🪄", "Вдохновение", "Заверши 300 занятий", 300, AchievementMetric.SESSIONS),
        Achievement("🌌", "Вершина мастерства", "Заверши 500 занятий", 500, AchievementMetric.SESSIONS),
        Achievement("⚡", "Три дня в деле", "Занимайся 3 дня подряд", 3, AchievementMetric.STREAK, 25),
        Achievement("🌿", "Неделя привычки", "Занимайся 7 дней подряд", 7, AchievementMetric.STREAK, 40),
        Achievement("🛡️", "Стальная воля", "Занимайся 14 дней подряд", 14, AchievementMetric.STREAK, 60),
        Achievement("🌞", "Три недели ритма", "Занимайся 21 день подряд", 21, AchievementMetric.STREAK, 75),
        Achievement("🏔️", "Несгибаемый", "Занимайся 30 дней подряд", 30, AchievementMetric.STREAK, 100),
        Achievement("📝", "Первая проверка", "Набери 20 баллов в викторине", 20, AchievementMetric.QUIZ),
        Achievement("💡", "Хороший ответ", "Набери 50 баллов в викторине", 50, AchievementMetric.QUIZ),
        Achievement("🎓", "Знаток", "Набери 100 баллов в викторине", 100, AchievementMetric.QUIZ),
        Achievement("🧩", "Решатель", "Набери 200 баллов в викторине", 200, AchievementMetric.QUIZ),
        Achievement("🏵️", "Викторина покорена", "Набери 400 баллов в викторине", 400, AchievementMetric.QUIZ)
    )
    fun valueFor(reward: Achievement) = when (reward.metric) {
        AchievementMetric.SESSIONS -> completed
        AchievementMetric.STREAK -> bestStreak
        AchievementMetric.QUIZ -> bestQuizScore.coerceAtLeast(0)
    }
    fun progressFor(reward: Achievement) =
        (valueFor(reward).toFloat() / reward.target).coerceIn(0f, 1f)
    val unlockedCount = rewards.count { valueFor(it) >= it.target }
    val bonusXp = rewards.filter { valueFor(it) >= it.target }.sumOf { it.bonusXp }
    val xp = completed * 25 + bonusXp
    val xpPerLevel = 250
    val level = xp / xpPerLevel + 1
    val xpInLevel = xp % xpPerLevel
    val levelProgress = xpInLevel / xpPerLevel.toFloat()
    val xpRemaining = xpPerLevel - xpInLevel
    val nextReward = rewards.filter { valueFor(it) < it.target }
        .maxByOrNull { progressFor(it) }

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
                Text("За занятие — 25 XP. За открытие достижений — дополнительные XP.",
                    color = colors.onPrimaryContainer.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface)
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("СЛЕДУЮЩАЯ НАГРАДА", color = colors.primary,
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(nextReward?.title ?: "Все награды открыты!", color = colors.onSurface,
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(nextReward?.let {
                        val remaining = (it.target - valueFor(it)).coerceAtLeast(0)
                        when (it.metric) {
                            AchievementMetric.SESSIONS -> "Ещё ${russianSessions(remaining)}"
                            AchievementMetric.STREAK -> "Текущая серия: $streak из ${it.target} дней"
                            AchievementMetric.QUIZ -> "Лучший результат: $bestQuizScore из ${it.target} баллов"
                        }
                    } ?: "Открыты все 25 достижений",
                        color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    if (nextReward != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                LinearProgressIndicator(
                                    progress = { progressFor(nextReward) },
                                    modifier = Modifier.weight(1f).height(5.dp),
                                    color = colors.primary,
                                    trackColor = colors.surfaceVariant
                                )
                            }
                            Text(
                                "  ${valueFor(nextReward)}/${nextReward.target}  ·  +${nextReward.bonusXp} XP",
                                color = colors.primary, style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Text(nextReward?.icon ?: "🏆", style = MaterialTheme.typography.headlineMedium)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ТВОИ ДОСТИЖЕНИЯ", modifier = Modifier.weight(1f), color = colors.primary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text("$unlockedCount/25", color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium)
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
                    val value = valueFor(reward)
                    val unlocked = value >= reward.target
                    val progress = progressFor(reward)
                    val nearlyReady = !unlocked && progress >= 0.75f
                    val background = when {
                        unlocked -> accent.copy(alpha = 0.20f)
                        nearlyReady -> accent.copy(alpha = 0.12f)
                        else -> colors.surfaceVariant.copy(alpha = 0.42f)
                    }
                    val borderColor = when {
                        unlocked -> accent.copy(alpha = 0.65f)
                        nearlyReady -> accent.copy(alpha = 0.48f)
                        else -> colors.outline.copy(alpha = 0.20f)
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = background),
                        border = BorderStroke(if (unlocked || nearlyReady) 1.2.dp else 0.7.dp, borderColor)
                    ) {
                        Box(Modifier.fillMaxWidth()) {
                            Text(
                                reward.icon,
                                modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer {
                                    alpha = when {
                                        unlocked -> 0.95f
                                        nearlyReady -> 0.40f
                                        else -> 0.15f
                                    }
                                },
                                fontSize = 54.sp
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
                                        color = if (unlocked || nearlyReady) accent else colors.outline.copy(alpha = 0.55f),
                                        trackColor = colors.surface.copy(alpha = 0.75f))
                                }
                                Text(
                                    when {
                                        unlocked -> "Открыто  ·  +${reward.bonusXp} XP"
                                        reward.metric == AchievementMetric.STREAK -> "$value/${reward.target} дней"
                                        reward.metric == AchievementMetric.QUIZ -> "$value/${reward.target} баллов"
                                        else -> "$value/${reward.target}"
                                    },
                                    color = if (unlocked || nearlyReady) accent else colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                if (row.size < 3) repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (bestQuizScore > 0) {
            Text("Лучший результат викторины: $bestQuizScore баллов",
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}
