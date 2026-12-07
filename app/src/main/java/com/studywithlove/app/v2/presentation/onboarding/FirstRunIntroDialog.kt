package com.studywithlove.app.v2.presentation.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun FirstRunIntroDialog(
    introStep: Int,
    onIntroStepChange: (Int) -> Unit,
    onFinish: () -> Unit
) {
    val introPages = listOf(
        Triple("✨ XP — опыт за обучение", "За завершённые викторины начисляется XP. Чем активнее занимаешься, тем выше твой общий опыт.", "01 / 03"),
        Triple("🏆 Личные рекорды", "Лучшие результаты сохраняются отдельно для математики и английского. Новый результат обновит рекорд, если окажется выше.", "02 / 03"),
        Triple("🎮 Игровые режимы", "Выбирай классическую игру, ежедневный вызов или испытания на скорость, выживание и марафон. У каждого режима свои правила.", "03 / 03")
    )
    val page = introPages[introStep.coerceIn(0, introPages.lastIndex)]
    AlertDialog(
        onDismissRequest = { },
        title = { Text(page.first, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(page.second, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    page.third,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (introStep < introPages.lastIndex) onIntroStepChange(introStep + 1)
                else onFinish()
            }) {
                Text(if (introStep < introPages.lastIndex) "Далее" else "Начать")
            }
        },
        dismissButton = {
            TextButton(onClick = onFinish) { Text("Пропустить") }
        }
    )
}
