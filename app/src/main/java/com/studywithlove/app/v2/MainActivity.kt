package com.studywithlove.app.v2

import android.os.Bundle
import androidx.core.view.WindowCompat
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import android.app.TimePickerDialog
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.studywithlove.app.v2.data.settings.StudyReminderScheduler
import com.studywithlove.app.v2.data.update.AppUpdateManager
import android.widget.Toast
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
    override fun onResume() {
        super.onResume()
        AppUpdateManager.resumePendingInstallation(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val settingsStore = remember(context) { SettingsStore(context) }
            val darkTheme by settingsStore.darkTheme.collectAsState(initial = true)
            SideEffect {
                val systemBarColor = if (darkTheme) android.graphics.Color.rgb(9, 11, 18) else android.graphics.Color.rgb(247, 246, 252)
                window.statusBarColor = systemBarColor
                window.navigationBarColor = systemBarColor
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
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
    var updateDownloadInfo by remember(context) { mutableStateOf(AppUpdateManager.getDownloadInfo(context)) }
    LaunchedEffect(settingsOpen) {
        while (settingsOpen) {
            updateDownloadInfo = AppUpdateManager.getDownloadInfo(context)
            delay(500)
        }
    }
    val settingsStore = remember(context) { SettingsStore(context) }
    val darkTheme by settingsStore.darkTheme.collectAsState(initial = true)
    val defaultSessionMinutes by settingsStore.defaultSessionMinutes.collectAsState(initial = 25)
    val selectedModule = StudyModule.entries.firstOrNull { it.name == selectedModuleName }
    val destinationKey = when {
        settingsOpen -> "settings"
        selectedModuleName != null -> selectedModuleName!!
        else -> "home"
    }

    BackHandler(enabled = settingsOpen || selectedModule != null) {
        if (settingsOpen) settingsOpen = false else selectedModuleName = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = destinationKey,
            modifier = Modifier.fillMaxSize().padding(bottom = 78.dp),
            transitionSpec = {
                (fadeIn(animationSpec = tween(190)) +
                    slideInVertically(
                        initialOffsetY = { height -> height / 22 },
                        animationSpec = tween(230)
                    )) togetherWith
                    (fadeOut(animationSpec = tween(140)) +
                        slideOutVertically(
                            targetOffsetY = { height -> -height / 28 },
                            animationSpec = tween(180)
                        ))
            },
            contentAlignment = Alignment.TopStart,
            label = "screen-transition"
        ) { destination ->
            saveableStateHolder.SaveableStateProvider(key = destination) {
                when (destination) {
                    "settings" -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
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
                        onBack = { settingsOpen = false },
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
                        updateDownloadInfo = updateDownloadInfo,
                        onSoundEffectsChange = { enabled ->
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (soundEffectsEnabled) audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                            coroutineScope.launch { settingsStore.setSoundEffectsEnabled(enabled) }
                        },
                        onCheckUpdates = {
                            AppUpdateManager.checkAndDownload(context, BuildConfig.VERSION_CODE) { message ->
                                updateDownloadInfo = AppUpdateManager.getDownloadInfo(context)
                                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                            }
                        },
                        onInstallUpdate = {
                            AppUpdateManager.installDownloadedUpdate(context)
                        }
                    )
                }
                    }
                    "home" -> HomeScreen(
                        onModuleClick = { selectedModuleName = it.name },
                        completedSessions = completedSessions,
                        onSettingsClick = { settingsOpen = true },
                        onExamClick = { selectedModuleName = "EXAM" }
                    )
                    "EXAM" -> Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)
                    ) {
                        Text("Мой экзамен", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(18.dp))
                        PlannerScreen()
                    }
                    "TIMER" -> Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)
                    ) {
                        Text("Таймер", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(18.dp))
                        StudySessionScreen(
                            completedSessions = completedSessions,
                            defaultMinutes = defaultSessionMinutes,
                            onSessionCompleted = { coroutineScope.launch { statsStore.recordCompletedSession() } }
                        )
                    }
                    else -> {
                        val destinationModule = StudyModule.entries.firstOrNull { it.name == destination }
                        if (destinationModule != null) {
                            ModuleDestination(
                                module = destinationModule,
                                onBack = { selectedModuleName = null },
                                completedSessions = completedSessions,
                                defaultSessionMinutes = defaultSessionMinutes,
                                onSessionCompleted = {
                                    coroutineScope.launch { statsStore.recordCompletedSession() }
                                }
                            )
                        }
                    }
                }
            }
        }

        CompactBottomBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            selectedDestination = if (settingsOpen) null else selectedModuleName ?: "home",
            onDestinationSelected = { destination ->
                settingsOpen = false
                selectedModuleName = if (destination == "home") null else destination
            }
        )
    }
}
@Composable
private fun CompactBottomBar(
    modifier: Modifier = Modifier,
    selectedDestination: String?,
    onDestinationSelected: (String) -> Unit
) {
    Surface(
        modifier = modifier
            .widthIn(max = 390.dp)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp, bottom = 16.dp)
            .height(64.dp),
        shape = RoundedCornerShape(36.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        tonalElevation = 3.dp,
        shadowElevation = 14.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        )
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactNavigationItem("home", Icons.Rounded.Home, "Главная", selectedDestination, onDestinationSelected)
            CompactNavigationItem("STUDY", Icons.Rounded.MenuBook, "Уроки", selectedDestination, onDestinationSelected)
            CompactNavigationItem("QUIZ", Icons.Rounded.Article, "Викторина", selectedDestination, onDestinationSelected)
            CompactNavigationItem("EXAM", Icons.Rounded.School, "Мой экзамен", selectedDestination, onDestinationSelected)
            CompactNavigationItem("TIMER", Icons.Rounded.Timer, "Таймер", selectedDestination, onDestinationSelected)
        }
    }
}
@Composable
private fun RowScope.CompactNavigationItem(
    destination: String,
    icon: ImageVector,
    description: String,
    selectedDestination: String?,
    onDestinationSelected: (String) -> Unit
) {
    val selected = selectedDestination == destination
    val tint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "navigation-icon-tint"
    )
    val indicatorScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.86f,
        animationSpec = tween(180),
        label = "navigation-indicator-scale"
    )
    Column(
        modifier = Modifier.weight(1f).fillMaxHeight()
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                role = Role.Tab
            ) { onDestinationSelected(destination) }
            .padding(horizontal = 1.dp, vertical = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .scale(indicatorScale)
                .background(
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                    else androidx.compose.ui.graphics.Color.Transparent,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 13.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = description,
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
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
