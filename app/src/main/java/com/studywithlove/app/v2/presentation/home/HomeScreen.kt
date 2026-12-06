package com.studywithlove.app.v2.presentation.home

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
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studywithlove.app.v2.domain.study.StudyModule
import com.studywithlove.app.v2.domain.study.StudyModuleCatalog
import com.studywithlove.app.v2.ui.theme.IceBlue
import com.studywithlove.app.v2.ui.theme.SurfaceDark
import com.studywithlove.app.v2.ui.theme.SurfaceElevated
import com.studywithlove.app.v2.ui.theme.TextSecondary
import com.studywithlove.app.v2.ui.theme.Violet

@Composable
fun HomeScreen(onModuleClick: (StudyModule) -> Unit = {}, completedSessions: Int = 0, onSettingsClick: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("✿", color = Violet, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(9.dp))
                Text(
                    "STUDY WITH LOVE",
                    color = IceBlue,
                    style = MaterialTheme.typography.labelLarge,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(shape = CircleShape, color = SurfaceElevated, modifier = Modifier.size(42.dp).clickable(onClick = onSettingsClick)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("⚙", color = Violet, fontSize = 21.sp)
                }
            }
        }

        Spacer(Modifier.height(25.dp))
        Text(
            "Добро пожаловать!",
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Начни с малого и двигайся к своей цели в удобном темпе.",
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(22.dp))
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onModuleClick(StudyModule.STUDY) },
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "ТВОЙ ПРОГРЕСС",
                        color = IceBlue,
                        style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Учебные сессии",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "Завершено занятий: $completedSessions",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Открыть таймер  ›",
                        color = Violet,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(shape = CircleShape, color = Violet.copy(alpha = 0.14f)) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = Violet,
                        modifier = Modifier.padding(15.dp).size(34.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryCard("🔥", completedSessions.toString(), "занятий", Modifier.weight(1f))
            SummaryCard("📚", "5", "разделов", Modifier.weight(1f))
            SummaryCard("🏆", "—", "рекорды", Modifier.weight(1f))
        }

        Spacer(Modifier.height(26.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "БЫСТРЫЙ ДОСТУП",
                color = TextSecondary,
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text("Все разделы", color = IceBlue, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(13.dp))

        StudyModuleCatalog.modules.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun SummaryCard(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceElevated)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp, horizontal = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 23.sp)
            Spacer(Modifier.height(5.dp))
            Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(label, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun QuickAccessTile(
    module: StudyModule,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val (icon, tint) = when (module) {
        StudyModule.QUIZ -> Icons.Rounded.Psychology to Violet
        StudyModule.PLANNER -> Icons.Rounded.CalendarMonth to IceBlue
        StudyModule.ACHIEVEMENTS -> Icons.Rounded.EmojiEvents to Violet
        StudyModule.ATMOSPHERE -> Icons.Rounded.Headphones to IceBlue
        StudyModule.STUDY -> Icons.Rounded.AutoStories to Violet
    }
    Card(
        modifier = modifier.height(112.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceElevated)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(15.dp), color = tint.copy(alpha = 0.14f)) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(10.dp).size(25.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column {
                Text(
                    module.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    module.shortDescription,
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
