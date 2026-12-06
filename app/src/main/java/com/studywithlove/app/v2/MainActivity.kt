package com.studywithlove.app.v2

import android.os.Bundle
import android.app.TimePickerDialog
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.studywithlove.app.v2.data.settings.StudyReminderScheduler
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.studywithlove.app.v2.data.study.StudyStatsStore
import com.studywithlove.app.v2.data.settings.SettingsStore
import com.studywithlove.app.v2.presentation.settings.SettingsScreen
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studywithlove.app.v2.domain.study.StudyModule
import com.studywithlove.app.v2.presentation.home.HomeScreen
import com.studywithlove.app.v2.presentation.study.StudySessionScreen
import com.studywithlove.app.v2.presentation.quiz.QuizScreen
import com.studywithlove.app.v2.presentation.planner.PlannerScreen
import com.studywithlove.app.v2.presentation.progress.ProgressScreen
import com.studywithlove.app.v2.presentation.atmosphere.AtmosphereScreen
import com.studywithlove.app.v2.ui.theme.StudyWithLoveTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val settingsStore = remember(context) { SettingsStore(context) }
            val darkTheme by settingsStore.darkTheme.collectAsState(initial = true)
            val scope = rememberCoroutineScope()
            StudyWithLoveTheme(darkTheme = darkTheme) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    StudyWithLoveApp()
                }
            }
        }
    }
}

@Composable
private fun StudyWithLoveApp() {
    val context = LocalContext.current
    val statsStore = remember(context) { StudyStatsStore(context) }
    val completedSessions by statsStore.completedSessions.collectAsState(initial = 0)
    val coroutineScope = rememberCoroutineScope()
    val saveableStateHolder = rememberSaveableStateHolder()
    var selectedModuleName by rememberSaveable { mutableStateOf<String?>(null) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val settingsStore = remember(context) { SettingsStore(context) }
    val darkTheme by settingsStore.darkTheme.collectAsState(initial = true)
    val defaultSessionMinutes by settingsStore.defaultSessionMinutes.collectAsState(initial = 25)
    val selectedModule = StudyModule.entries.firstOrNull { it.name == selectedModuleName }

    BackHandler(enabled = settingsOpen || selectedModule != null) {
        if (settingsOpen) settingsOpen = false else selectedModuleName = null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
            if (settingsOpen) {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { settingsOpen = false }) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад") }
                        Text("Настройки", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
                    val view = LocalView.current
                    val audioManager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
                    val remindersEnabled by settingsStore.studyReminders.collectAsState(initial = false)
                    val reminderHour by settingsStore.reminderHour.collectAsState(initial = 18)
                    val reminderMinute by settingsStore.reminderMinute.collectAsState(initial = 0)
                    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                        val reminderCache = context.getSharedPreferences("app_settings_cache", android.content.Context.MODE_PRIVATE)
                        if (granted) {
                            reminderCache.edit().putBoolean("enabled", true).putInt("hour", reminderHour).putInt("minute", reminderMinute).apply()
                            StudyReminderScheduler.schedule(context, reminderHour, reminderMinute)
                        } else {
                            // Keep the toggle and persisted setting in sync when permission is denied.
                            coroutineScope.launch { settingsStore.setStudyReminders(false) }
                            reminderCache.edit().putBoolean("enabled", false).apply()
                            StudyReminderScheduler.cancel(context)
                        }
                    }
                    val hapticsEnabled by settingsStore.hapticsEnabled.collectAsState(initial = true)
                    val soundEffectsEnabled by settingsStore.soundEffectsEnabled.collectAsState(initial = true)
                    SettingsScreen(
                        darkTheme = darkTheme,
                        onDarkThemeChange = { enabled ->
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (soundEffectsEnabled) audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                            coroutineScope.launch { settingsStore.setDarkTheme(enabled) }
                        },
                        studyReminders = remindersEnabled,
                        reminderTime = "%02d:%02d".format(reminderHour, reminderMinute),
                        onReminderTimeClick = {
                            TimePickerDialog(context, { _, hour, minute ->
                                coroutineScope.launch { settingsStore.setReminderTime(hour, minute) }
                                context.getSharedPreferences("app_settings_cache", android.content.Context.MODE_PRIVATE).edit().putInt("hour", hour).putInt("minute", minute).apply()
                                if (remindersEnabled) StudyReminderScheduler.schedule(context, hour, minute)
                            }, reminderHour, reminderMinute, true).show()
                        },
                        onStudyRemindersChange = { enabled ->
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (soundEffectsEnabled) audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                            coroutineScope.launch { settingsStore.setStudyReminders(enabled) }
                            context.getSharedPreferences("app_settings_cache", android.content.Context.MODE_PRIVATE).edit().putBoolean("enabled", enabled).putInt("hour", reminderHour).putInt("minute", reminderMinute).apply()
                            if (enabled) {
                                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                    notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else StudyReminderScheduler.schedule(context, reminderHour, reminderMinute)
                            } else StudyReminderScheduler.cancel(context)
                        },
                        hapticsEnabled = hapticsEnabled,
                        onHapticsChange = { enabled ->
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (soundEffectsEnabled) audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                            coroutineScope.launch { settingsStore.setHapticsEnabled(enabled) }
                        },
                        soundEffectsEnabled = soundEffectsEnabled,
                        defaultSessionMinutes = defaultSessionMinutes,
                        onDefaultSessionMinutesChange = { minutes -> coroutineScope.launch { settingsStore.setDefaultSessionMinutes(minutes) } },
                        onSoundEffectsChange = { enabled ->
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (soundEffectsEnabled) audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                            coroutineScope.launch { settingsStore.setSoundEffectsEnabled(enabled) }
                        }
                    )
                }
            } else if (selectedModule == null) {
                HomeScreen(
                    onModuleClick = { selectedModuleName = it.name },
                    completedSessions = completedSessions,
                    onSettingsClick = { settingsOpen = true }
                )
            } else {
                saveableStateHolder.SaveableStateProvider(key = selectedModule.name) {
                    ModuleDestination(
                        module = selectedModule,
                        onBack = { selectedModuleName = null },
                        completedSessions = completedSessions,
                        defaultSessionMinutes = defaultSessionMinutes,
                        onSessionCompleted = { coroutineScope.launch { statsStore.recordCompletedSession() } }
                    )
                }
            }
        }
        Surface(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
        NavigationBar(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            NavigationBarItem(
                selected = selectedModule == null && !settingsOpen,
                onClick = { selectedModuleName = null },
                icon = { Icon(Icons.Rounded.Home, contentDescription = "Главная") },
                label = null
            )
            NavigationBarItem(
                selected = selectedModule == StudyModule.STUDY,
                onClick = { selectedModuleName = StudyModule.STUDY.name },
                icon = { Icon(Icons.Rounded.MenuBook, contentDescription = "Учёба") },
                label = null
            )
            NavigationBarItem(
                selected = selectedModule == StudyModule.ACHIEVEMENTS,
                onClick = { selectedModuleName = StudyModule.ACHIEVEMENTS.name },
                icon = { Icon(Icons.Rounded.TrendingUp, contentDescription = "Прогресс") },
                label = null
            )
            NavigationBarItem(
                selected = selectedModule == StudyModule.PLANNER,
                onClick = { selectedModuleName = StudyModule.PLANNER.name },
                icon = { Icon(Icons.Rounded.Checklist, contentDescription = "План") },
                label = null
            )
            NavigationBarItem(
                selected = selectedModule == StudyModule.QUIZ,
                onClick = { selectedModuleName = StudyModule.QUIZ.name },
                icon = { Icon(Icons.Rounded.Article, contentDescription = "Викторина") },
                label = null
            )
            NavigationBarItem(
                selected = selectedModule == StudyModule.ATMOSPHERE,
                onClick = { selectedModuleName = StudyModule.ATMOSPHERE.name },
                icon = { Icon(Icons.Rounded.Headphones, contentDescription = "Атмосфера") },
                label = null
            )
        }
        }
    }
}

@Composable
private fun ModuleDestination(
    module: StudyModule,
    onBack: () -> Unit,
    completedSessions: Int,
    defaultSessionMinutes: Int,
    onSessionCompleted: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Назад",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = module.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(24.dp))
        if (module == StudyModule.ACHIEVEMENTS) {
            ProgressScreen(completedSessions = completedSessions)
        } else if (module == StudyModule.QUIZ) {
            QuizScreen()
        } else if (module == StudyModule.PLANNER) {
            PlannerScreen()
        } else if (module == StudyModule.STUDY) {
            StudySessionScreen(
                completedSessions = completedSessions,
                defaultMinutes = defaultSessionMinutes,
                onSessionCompleted = onSessionCompleted
            )
        } else if (module == StudyModule.ATMOSPHERE) {
            AtmosphereScreen()
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = module.shortDescription,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = moduleDescription(module),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Раздел уже подключён к навигации. Его функциональность будет добавляться отдельными этапами.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) {
            Text("На главную")
        }
    }
}

private fun moduleDescription(module: StudyModule): String = when (module) {
    StudyModule.QUIZ -> "Математика и английский язык. Здесь появятся уровни сложности, игровые сессии, таймер и результаты."
    StudyModule.PLANNER -> "Планирование учебных задач, расписание и отметки о выполнении."
    StudyModule.ACHIEVEMENTS -> "История прогресса, серии занятий, личные рекорды и награды."
    StudyModule.ATMOSPHERE -> "Фоновые звуки и настройки атмосферы для спокойной концентрации."
    StudyModule.STUDY -> "Учебные сессии, заметки и материалы для занятий."
}
