package com.studywithlove.app.v2.presentation.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import android.os.Build
import android.view.View
import androidx.core.view.WindowCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

private const val OnboardingPurple = 0xFF6841B8
private const val OnboardingPurpleDeep = 0xFF4B2A91
private const val OnboardingLilac = 0xFFE9DFFF

private data class OnboardingChoice(val id: String, val title: String, val description: String)

@Composable
fun FirstRunIntroDialog(
    initialAccentTheme: String,
    initialDarkTheme: Boolean,
    onFinish: (
        name: String,
        gender: String,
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
    var welcomeVisible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(120)
        welcomeVisible = true
    }
    var name by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf("") }
    var goalsSelected by rememberSaveable { mutableStateOf(setOf("habit")) }
    var subjects by rememberSaveable { mutableStateOf(setOf("math", "english")) }
    var dailyMinutes by rememberSaveable { mutableStateOf(25) }
    var remindersEnabled by rememberSaveable { mutableStateOf(false) }
    var reminderTime by rememberSaveable { mutableStateOf("18:00") }
    var accentTheme by rememberSaveable { mutableStateOf(initialAccentTheme) }
    var darkTheme by rememberSaveable { mutableStateOf(initialDarkTheme) }

    val goals = remember {
        listOf(
            OnboardingChoice("exam", "Подготовиться к экзаменам", "Повторять темы и следить за сроками"),
            OnboardingChoice("grades", "Улучшить оценки", "Заниматься регулярно и закреплять школьные темы"),
            OnboardingChoice("english", "Выучить английский", "Расширять словарный запас и практиковаться"),
            OnboardingChoice("math", "Прокачать математику", "Решать задачи и видеть свой прогресс"),
            OnboardingChoice("habit", "Выработать привычку", "Выделять время на учёбу каждый день")
        )
    }
    val subjectOptions = remember {
        listOf(
            OnboardingChoice("math", "Математика", "Задачи, примеры и тренировка"),
            OnboardingChoice("english", "Английский", "Слова, практика и викторины"),
            OnboardingChoice("school", "Другие предметы", "Свои учебные темы и заметки")
        )
    }
    val accentOptions = listOf(
        "blue" to "Голубой", "violet" to "Лавандовый", "mint" to "Мятный",
        "rose" to "Розовый", "gold" to "Золотой"
    )
    val finish = {
        onFinish(name.trim(), gender, goalsSelected.joinToString(","), subjects, dailyMinutes, remindersEnabled,
            reminderTime, accentTheme, darkTheme)
    }

    Dialog(onDismissRequest = { }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val dialogView = LocalView.current
        SideEffect {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            dialogWindow?.let { window ->
                // Keep the Android status bar blended with the onboarding's purple surface.
                window.statusBarColor = OnboardingPurple.toInt()
                window.navigationBarColor = OnboardingPurple.toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isStatusBarContrastEnforced = false
                    window.isNavigationBarContrastEnforced = false
                }
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
        Surface(modifier = Modifier.fillMaxSize(), color = if (step == 5) when (accentTheme) { "blue" -> Color(0xFF397FC5); "violet" -> Color(0xFF6841B8); "mint" -> Color(0xFF258E7A); "rose" -> Color(0xFFB94F78); "gold" -> Color(0xFF9A742B); else -> Color(OnboardingPurple) } else Color(OnboardingPurple), shape = RoundedCornerShape(0.dp)) {
            Column(
                modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (step > 0) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Study with Love", color = Color.White, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        Text("Пропустить", color = Color.White.copy(alpha = .8f),
                            modifier = Modifier.clickable { step = (step + 1).coerceAtMost(5) }.padding(8.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { step / 5f }, modifier = Modifier.fillMaxWidth(),
                        color = Color.White, trackColor = Color.White.copy(alpha = .22f)
                    )
                    Spacer(Modifier.height(18.dp))
                }

                AnimatedContent(
                    targetState = step,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        (fadeIn(tween(320)) + slideInHorizontally(tween(360)) { it / 7 }) togetherWith
                            (fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { -it / 10 })
                    },
                    label = "onboarding-page-transition"
                ) { page ->
                    when (page) {
                        0 -> {
                            val alpha by animateFloatAsState(if (welcomeVisible) 1f else 0f, animationSpec = tween(1100), label = "welcome-fade")
                            Box(
                                Modifier.fillMaxSize().clickable { step = 1 }.padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("✨  📚  🌸", color = Color.White.copy(alpha = alpha), fontSize = 34.sp)
                                    Spacer(Modifier.height(14.dp))
                                    Text("Добро пожаловать", color = Color.White.copy(alpha = alpha),
                                        fontSize = 38.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center)
                                    Spacer(Modifier.height(14.dp))
                                    Text("Давай знакомиться", color = Color(OnboardingLilac),
                                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(42.dp))
                                    Text("Нажмите, чтобы продолжить", color = Color.White.copy(alpha = .72f),
                                        style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        1 -> OnboardingPage(title = "Как к тебе обращаться?", subtitle = "Напиши своё имя — мы будем использовать его в приложении.") {
                            OutlinedTextField(
                                value = name, onValueChange = { name = it.take(24) },
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                label = { Text("Твоё имя") },
                                shape = RoundedCornerShape(18.dp)
                            )
                            Spacer(Modifier.height(18.dp))
                            Text("Выбери пол", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GenderChoice("Мужской", gender == "male", Modifier.weight(1f)) { gender = "male" }
                                GenderChoice("Женский", gender == "female", Modifier.weight(1f)) { gender = "female" }
                            }
                        }
                        2 -> OnboardingPage(title = "Чего ты хочешь достичь?", subtitle = "Выбери главную цель. Её всегда можно изменить позже.") {
                            goals.forEach { option ->
                                ChoiceCard(option.title, option.description, option.id in goalsSelected) { goalsSelected = if (option.id in goalsSelected) goalsSelected - option.id else goalsSelected + option.id }
                            }
                        }
                        3 -> OnboardingPage(title = "Что будем изучать?", subtitle = "Отметь интересующие тебя направления.") {
                            subjectOptions.forEach { option ->
                                ChoiceCard(option.title, option.description, option.id in subjects) {
                                    subjects = if (option.id in subjects) subjects - option.id else subjects + option.id
                                }
                            }
                        }
                        4 -> OnboardingPage(title = "Настроим твой ритм", subtitle = "Выбери длительность занятий и настрой напоминания по желанию.") {
                            Text("Продолжительность занятия", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 25, 45).forEach { minutes ->
                                    FilterChip(selected = dailyMinutes == minutes, onClick = { dailyMinutes = minutes },
                                        label = { Text("$minutes мин") })
                                }
                            }
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = .13f)),
                                shape = RoundedCornerShape(20.dp)) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Напоминать об учёбе", color = Color.White, fontWeight = FontWeight.SemiBold)
                                            Text("В выбранное время", color = Color.White.copy(alpha = .72f),
                                                style = MaterialTheme.typography.bodySmall)
                                        }
                                        Switch(checked = remindersEnabled, onCheckedChange = { remindersEnabled = it })
                                    }
                                    if (remindersEnabled) {
                                        Text("Время напоминания", color = Color.White, fontWeight = FontWeight.Medium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("08:00", "12:00", "18:00", "20:00").forEach { time ->
                                                FilterChip(selected = reminderTime == time, onClick = { reminderTime = time },
                                                    label = { Text(time) })
                                            }
                                        }
                                        Text("Разрешение на уведомления запросим после настройки.",
                                            color = Color.White.copy(alpha = .72f), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        else -> OnboardingPage(title = "Создадим твою атмосферу", subtitle = "Выбери оформление приложения.") {
                            Text("Акцентный цвет", color = Color.White, fontWeight = FontWeight.SemiBold)
                            accentOptions.chunked(3).forEach { group ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    group.forEach { (id, title) ->
                                        FilterChip(selected = accentTheme == id, onClick = { accentTheme = id },
                                            label = { Text(title) })
                                    }
                                }
                            }
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = .13f)),
                                shape = RoundedCornerShape(20.dp)) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Тёмная тема", color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text("Можно изменить позже", color = Color.White.copy(alpha = .72f),
                                            style = MaterialTheme.typography.bodySmall)
                                    }
                                    Switch(checked = darkTheme, onCheckedChange = { darkTheme = it })
                                }
                            }
                            Text(
                                "Для тебя, ${name.trim().ifBlank { "друг" }}: занятие $dailyMinutes минут.",
                                color = Color.White.copy(alpha = .82f), style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                if (step > 0) {
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (step > 1) {
                            OutlinedButton(onClick = { step -= 1 }, modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) { Text("Назад") }
                        }
                        Button(
                            onClick = { if (step < 5) step += 1 else finish() },
                            modifier = Modifier.weight(1f),
                            enabled = when (step) { 1 -> name.isNotBlank() && gender.isNotBlank(); 3 -> subjects.isNotEmpty(); else -> true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(OnboardingPurpleDeep))
                        ) { Text(if (step == 5) "Завершить настройку" else "Продолжить", maxLines = 1, softWrap = false, fontSize = if (step == 5) 12.sp else 14.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingPage(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 20.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(title, color = Color.White, style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(subtitle, color = Color.White.copy(alpha = .76f), style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun GenderChoice(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val background = if (selected) Color.White else Color.White.copy(alpha = .13f)
    val foreground = if (selected) Color(OnboardingPurpleDeep) else Color.White
    Surface(modifier = modifier.clickable(onClick = onClick), color = background,
        shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .35f))) {
        Text(label, color = foreground, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 15.dp, horizontal = 8.dp))
    }
}

@Composable
private fun ChoiceCard(title: String, description: String, selected: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected)
            Color.White.copy(alpha = .25f) else Color.White.copy(alpha = .12f))) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(description, color = Color.White.copy(alpha = .72f), style = MaterialTheme.typography.bodySmall)
            }
            if (selected) Text("✓", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
