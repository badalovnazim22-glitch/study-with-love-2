package com.studywithlove.app.v2.presentation.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private data class OnboardingChoice(val id: String, val title: String, val description: String)

@Composable
fun FirstRunIntroDialog(
    initialAccentTheme: String,
    initialDarkTheme: Boolean,
    onFinish: (
        goal: String,
        subjects: Set<String>,
        dailyMinutes: Int,
        remindersEnabled: Boolean,
        reminderTime: String,
        accentTheme: String,
        darkTheme: Boolean
    ) -> Unit
) {
    var step by rememberSaveable { mutableStateOf(0) }
    var goal by rememberSaveable { mutableStateOf("habit") }
    var subjects by rememberSaveable { mutableStateOf(setOf("math", "english")) }
    var dailyMinutes by rememberSaveable { mutableStateOf(25) }
    var remindersEnabled by rememberSaveable { mutableStateOf(false) }
    var reminderTime by rememberSaveable { mutableStateOf("18:00") }
    var accentTheme by rememberSaveable { mutableStateOf(initialAccentTheme) }
    var darkTheme by rememberSaveable { mutableStateOf(initialDarkTheme) }

    val goals = listOf(
        OnboardingChoice("exam", "Подготовиться к экзаменам", "Повторять темы и следить за сроками"),
        OnboardingChoice("grades", "Улучшить оценки", "Заниматься регулярно и закреплять школьные темы"),
        OnboardingChoice("english", "Выучить английский", "Расширять словарный запас и практиковаться"),
        OnboardingChoice("math", "Прокачать математику", "Решать задачи и видеть свой прогресс"),
        OnboardingChoice("habit", "Выработать привычку", "Выделять время на учёбу каждый день")
    )
    val subjectOptions = listOf(
        OnboardingChoice("math", "Математика", "Задачи, примеры и тренировка"),
        OnboardingChoice("english", "Английский", "Слова, практика и викторины"),
        OnboardingChoice("school", "Другие предметы", "Свои учебные темы и заметки")
    )
    val accentOptions = listOf(
        "blue" to "Голубой",
        "violet" to "Лавандовый",
        "mint" to "Мятный",
        "rose" to "Розовый",
        "gold" to "Золотой"
    )
    val finish = {
        onFinish(goal, subjects, dailyMinutes, remindersEnabled, reminderTime, accentTheme, darkTheme)
    }

    Dialog(onDismissRequest = { }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(0.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Study with Love", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    OutlinedButton(onClick = { finish() }) { Text("Пропустить") }
                }
                Spacer(Modifier.height(18.dp))
                LinearProgressIndicator(
                    progress = { (step + 1) / 4f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(Modifier.height(22.dp))

                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        when (step) { 0 -> "🎯"; 1 -> "📚"; 2 -> "⏰"; else -> "🎨" },
                        style = MaterialTheme.typography.displaySmall,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
                    )
                    Text(
                        when (step) {
                            0 -> "Чего ты хочешь достичь?"
                            1 -> "Что будем изучать?"
                            2 -> "Настроим твой ритм"
                            else -> "Создадим твою атмосферу"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        when (step) {
                            0 -> "Выбери главную цель. Её всегда можно изменить позже."
                            1 -> "Отметь направления, которые тебе интересны."
                            2 -> "Выбери продолжительность занятий и, если хочешь, напоминания."
                            else -> "Выбери оформление. Все параметры можно будет поменять в настройках."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    when (step) {
                        0 -> goals.forEach { option ->
                            ChoiceCard(option.title, option.description, goal == option.id) { goal = option.id }
                        }
                        1 -> subjectOptions.forEach { option ->
                            ChoiceCard(option.title, option.description, option.id in subjects) {
                                subjects = if (option.id in subjects) subjects - option.id else subjects + option.id
                            }
                        }
                        2 -> {
                            Text("Продолжительность одного занятия", fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 25, 45).forEach { minutes ->
                                    FilterChip(dailyMinutes == minutes, { dailyMinutes = minutes }, label = { Text("$minutes мин") })
                                }
                            }
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(20.dp)) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text("Напоминать об учёбе", fontWeight = FontWeight.SemiBold)
                                            Text("Только в выбранное время", style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(checked = remindersEnabled, onCheckedChange = { remindersEnabled = it })
                                    }
                                    if (remindersEnabled) {
                                        Text("Удобное время", fontWeight = FontWeight.Medium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("08:00", "12:00", "18:00", "20:00").forEach { time ->
                                                FilterChip(reminderTime == time, { reminderTime = time }, label = { Text(time) })
                                            }
                                        }
                                        Text("Разрешение Android на уведомления будет запрошено после завершения настройки.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        else -> {
                            Text("Акцентный цвет", fontWeight = FontWeight.SemiBold)
                            accentOptions.chunked(3).forEach { group ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    group.forEach { (id, title) ->
                                        FilterChip(accentTheme == id, { accentTheme = id }, label = { Text(title) })
                                    }
                                }
                            }
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(20.dp)) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("Тёмная тема", fontWeight = FontWeight.SemiBold)
                                        Text("Спокойное оформление для вечера", style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = darkTheme, onCheckedChange = { darkTheme = it })
                                }
                            }
                            Text(
                                "Твоя цель: ${goals.first { it.id == goal }.title.lowercase()}\nЗанятие: $dailyMinutes минут\nНапоминания: ${if (remindersEnabled) reminderTime else "выключены"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (step > 0) {
                        OutlinedButton(onClick = { step -= 1 }, modifier = Modifier.weight(1f)) { Text("Назад") }
                    }
                    Button(onClick = { if (step < 3) step += 1 else finish() },
                        modifier = Modifier.weight(1f), enabled = step != 1 || subjects.isNotEmpty()) {
                        Text(if (step == 3) "Создать мой план" else "Продолжить")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceCard(title: String, description: String, selected: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected)
            MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}
