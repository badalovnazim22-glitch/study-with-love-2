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
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
fun HomeScreen(onModuleClick: (StudyModule) -> Unit = {}, completedSessions: Int = 0) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "STUDY WITH LOVE",
                    color = IceBlue,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.2.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "Твой фокус.\nТвой темп.",
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 36.sp
                )
            }
            Surface(
                shape = CircleShape,
                color = SurfaceElevated,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("SL", color = Violet, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        FocusCard(onStart = { onModuleClick(StudyModule.STUDY) })
        Spacer(Modifier.height(25.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "ТВОЯ УЧЁБА",
                color = TextSecondary,
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.8.sp,
                modifier = Modifier.weight(1f)
            )
            Text("Все направления", color = IceBlue, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(13.dp))

        val modules = StudyModuleCatalog.modules
        modules.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { module ->
                    ModuleTile(
                        module = module,
                        modifier = Modifier.weight(1f),
                        onClick = { onModuleClick(module) }
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "ТВОЯ СТАТИСТИКА",
            color = TextSecondary,
            style = MaterialTheme.typography.labelMedium,
            letterSpacing = 1.8.sp
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("0", "дней серии", Modifier.weight(1f))
            MetricCard(completedSessions.toString(), "занятий", Modifier.weight(1f))
            MetricCard("0", "достижений", Modifier.weight(1f))
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FocusCard(onStart: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF24213D), Color(0xFF171D2C), SurfaceDark)
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Violet.copy(alpha = 0.16f), shape = CircleShape) {
                        Icon(
                            Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = Violet,
                            modifier = Modifier.padding(9.dp).size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(
                        "СЕССИЯ ФОКУСА",
                        color = IceBlue,
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.4.sp
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "Каждый шаг\\nприближает к цели",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 29.sp
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    "Выбери направление и начни короткую учебную сессию.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Violet,
                        contentColor = Color(0xFF11111A)
                    )
                ) {
                    Text("Начать занятие", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun ModuleTile(module: StudyModule, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val icon = when (module) {
        StudyModule.QUIZ -> Icons.Rounded.Psychology
        StudyModule.PLANNER -> Icons.Rounded.CalendarMonth
        StudyModule.ACHIEVEMENTS -> Icons.Rounded.EmojiEvents
        StudyModule.ATMOSPHERE -> Icons.Rounded.Headphones
        StudyModule.STUDY -> Icons.Rounded.AutoStories
    }
    Card(
        modifier = modifier.height(126.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceElevated)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(15.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = null, tint = if (module == StudyModule.QUIZ) Violet else IceBlue)
            Column {
                Text(
                    module.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    module.shortDescription,
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun MetricCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(Modifier.padding(horizontal = 13.dp, vertical = 15.dp)) {
            Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(label, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
        }
    }
}
