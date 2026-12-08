package com.studywithlove.app.v2.presentation.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studywithlove.app.v2.data.study.WeeklyStudyDay

@Composable
fun UsageStatsScreen(
    completedSessions: Int,
    currentStreak: Int,
    longestStreak: Int,
    weeklyActivity: List<WeeklyStudyDay>
) {
    val colors = MaterialTheme.colorScheme
    val weekTotal = weeklyActivity.sumOf { it.sessions }
    val maxDay = weeklyActivity.maxOfOrNull { it.sessions }?.coerceAtLeast(1) ?: 1
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("СТАТИСТИКА ИСПОЛЬЗОВАНИЯ", color = colors.primary,
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UsageMetricCard("Занятий всего", completedSessions.toString(), Modifier.weight(1f))
            UsageMetricCard("За неделю", weekTotal.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UsageMetricCard("Текущая серия", "$currentStreak дн.", Modifier.weight(1f))
            UsageMetricCard("Личный максимум", "$longestStreak дн.", Modifier.weight(1f))
        }
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Активность за неделю", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = colors.onSurface)
                Row(modifier = Modifier.fillMaxWidth().height(126.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    weeklyActivity.forEach { day ->
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom) {
                            Text(day.sessions.toString(), style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant)
                            Spacer(Modifier.height(5.dp))
                            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) {
                                Box(modifier = Modifier.fillMaxWidth(0.72f)
                                    .height((day.sessions.toFloat() / maxDay * 78f).coerceAtLeast(5f).dp)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(colors.primary))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(day.label, style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant)
                        }
                    }
                }
                Text("Учитываются завершённые учебные сессии. Данные остаются на этом устройстве.",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun UsageMetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
        }
    }
}
