package com.studywithlove.app.v2.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.studywithlove.app.v2.domain.study.StudyModule
import com.studywithlove.app.v2.domain.study.StudyModuleCatalog

@Composable
fun HomeScreen(
    onModuleClick: (StudyModule) -> Unit = {},
    completedSessions: Int = 0,
    currentStreak: Int = 0,
    bestQuizScore: Int = 0,
    onSettingsClick: () -> Unit = {},
    onTimerClick: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = colors.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        "✿",
                        color = colors.primary,
                        fontSize = 22.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "STUDY WITH LOVE",
                    color = Color(0xFF83BFEA),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.2.sp
                )
            }
            Surface(
                shape = CircleShape,
                color = colors.primary.copy(alpha = 0.12f),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                IconButton(onClick = onSettingsClick, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = "Настройки",
                        tint = colors.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Добро пожаловать!",
            color = colors.onBackground,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(7.dp))
        Text(
            "Начни с малого и двигайся к своей цели в удобном темпе.",
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(18.dp))
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(420)) + slideInVertically(
                initialOffsetY = { it / 5 },
                animationSpec = tween(420)
            )
        ) {
            ProgressHeroCard(completedSessions, onTimerClick)
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            SummaryCard(
                Icons.Rounded.Timer,
                completedSessions.toString(),
                "занятий",
                Modifier.weight(1f)
            )
            SummaryCard(
                Icons.Rounded.AutoStories,
                currentStreak.toString(),
                "дней подряд",
                Modifier.weight(1f)
            )
            SummaryCard(
                Icons.Rounded.EmojiEvents,
                bestQuizScore.toString(),
                "рекорд викторины",
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))
        HomeProgressCard(completedSessions, currentStreak, bestQuizScore)

        Spacer(Modifier.height(13.dp))
        AiAssistantHomeCard()

        Spacer(Modifier.height(25.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Твои разделы",
                modifier = Modifier.weight(1f),
                color = colors.onBackground,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "${StudyModuleCatalog.modules.size} разделов",
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium
            )
        }
        Spacer(Modifier.height(12.dp))

        StudyModuleCatalog.modules.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                pair.forEach { module ->
                    QuickAccessTile(
                        module = module,
                        modifier = Modifier.weight(1f),
                        onClick = { onModuleClick(module) }
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(11.dp))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ProgressHeroCard(completedSessions: Int, onTimerClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().heightIn(min = 176.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 176.dp).padding(horizontal = 18.dp, vertical = 16.dp)) {
            Column(Modifier.fillMaxWidth(0.72f).align(Alignment.CenterStart), verticalArrangement = Arrangement.Center) {
                Text("ТВОЙ ПРОГРЕСС", color = colors.primary, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(12.dp))
                Text("Учебные сессии", color = colors.onPrimaryContainer,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(9.dp))
                Text("Завершено занятий: $completedSessions", color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.clickable(onClick = onTimerClick), verticalAlignment = Alignment.CenterVertically) {
                    Text("Открыть таймер", color = colors.primary, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(9.dp))
                    Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                }
            }
            Surface(modifier = Modifier.align(Alignment.CenterEnd).size(76.dp), shape = CircleShape,
                color = colors.primary.copy(alpha = 0.12f)) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = colors.primary,
                    modifier = Modifier.padding(20.dp).size(36.dp))
            }
        }
    }
}

@Composable
private fun HomeProgressCard(completedSessions: Int, currentStreak: Int, bestQuizScore: Int) {
    val colors = MaterialTheme.colorScheme
    val xp = completedSessions.coerceAtLeast(0) * 25
    val level = xp / 250 + 1
    val xpInLevel = xp % 250
    val progress = xpInLevel / 250f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ПРОГРЕСС", color = colors.primary,
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("Твой учебный рост", color = colors.onSurface,
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Surface(shape = CircleShape, color = colors.primary.copy(alpha = 0.10f)) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = colors.primary,
                        modifier = Modifier.padding(10.dp).size(23.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Уровень \$level", color = colors.onSurface,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("\$xp XP · 25 XP за занятие", color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
                Text("\${250 - xpInLevel} XP до уровня \${level + 1}",
                    color = colors.primary, style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold)
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(7.dp),
                color = colors.primary,
                trackColor = colors.surfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeProgressMetric("Занятия", completedSessions.toString(), Modifier.weight(1f))
                HomeProgressMetric("Серия", "\$currentStreak дн.", Modifier.weight(1f))
                HomeProgressMetric("Рекорд", bestQuizScore.toString(), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HomeProgressMetric(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = modifier, shape = RoundedCornerShape(13.dp), color = colors.primary.copy(alpha = 0.07f)) {
        Column(Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
            Text(value, color = colors.onSurface, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun SummaryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier.heightIn(min = 70.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = colors.primary.copy(alpha = 0.10f)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.padding(7.dp).size(18.dp)
                )
            }
            Spacer(Modifier.width(7.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    value,
                    color = colors.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    label,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    module: StudyModule,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val (icon, tint) = when (module) {
        StudyModule.QUIZ -> Icons.Rounded.EmojiEvents to colors.primary
        StudyModule.PLANNER -> Icons.Rounded.CalendarMonth to colors.secondary
        StudyModule.ACHIEVEMENTS -> Icons.Rounded.EmojiEvents to colors.primary
        StudyModule.ATMOSPHERE -> Icons.Rounded.Headphones to colors.secondary
        StudyModule.STUDY -> Icons.Rounded.AutoStories to colors.primary
        StudyModule.EXAM -> Icons.Rounded.CalendarMonth to colors.secondary
    }
    Card(
        modifier = modifier.heightIn(min = 100.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp).padding(start = 14.dp, end = 11.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    module.title,
                    color = colors.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    module.shortDescription,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(7.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tint.copy(alpha = 0.11f)
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}


@Composable
private fun AiAssistantHomeCard() {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.primary.copy(alpha = 0.08f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = colors.primary.copy(alpha = 0.14f)) {
                Text("✦", modifier = Modifier.padding(13.dp), color = colors.primary, fontSize = 25.sp)
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("ИИ-помощник", color = colors.onSurface,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Помощь с учёбой и объяснение сложных тем",
                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
