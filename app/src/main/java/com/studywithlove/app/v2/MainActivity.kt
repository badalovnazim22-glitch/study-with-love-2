package com.studywithlove.app.v2

import com.studywithlove.app.v2.presentation.common.NetworkUnavailableDialog
import com.studywithlove.app.v2.presentation.onboarding.FirstRunIntroDialog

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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.size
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
import com.studywithlove.app.v2.data.backup.StudyBackupManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import com.studywithlove.app.v2.presentation.settings.SettingsScreen
import com.studywithlove.app.v2.presentation.settings.SettingsViewModel
import com.studywithlove.app.v2.presentation.dashboard.StudyDashboardViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studywithlove.app.v2.domain.study.StudyModule
import com.studywithlove.app.v2.presentation.navigation.ModuleDestination
import com.studywithlove.app.v2.presentation.navigation.LocalBottomBarPadding
import com.studywithlove.app.v2.presentation.home.HomeScreen
import com.studywithlove.app.v2.presentation.study.StudySessionScreen
import com.studywithlove.app.v2.presentation.study.LessonsScreen
import com.studywithlove.app.v2.presentation.quiz.QuizScreen
import com.studywithlove.app.v2.presentation.planner.PlannerScreen
import com.studywithlove.app.v2.presentation.exam.ExamScreen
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
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            val context = LocalContext.current
            val settingsViewModel: SettingsViewModel = viewModel()
            val darkTheme by settingsViewModel.darkTheme.collectAsStateWithLifecycle()
            val accentTheme by settingsViewModel.accentTheme.collectAsStateWithLifecycle()
            StudyWithLoveTheme(darkTheme = darkTheme, accentTheme = accentTheme) {
                val systemBarColor = MaterialTheme.colorScheme.background
                SideEffect {
                    // Keep the Android status bar in the current app surface color on every destination.
                    window.statusBarColor = systemBarColor.toArgb()
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        window.navigationBarDividerColor = android.graphics.Color.TRANSPARENT
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.navigationBarColor = android.graphics.Color.TRANSPARENT
                        window.isNavigationBarContrastEnforced = false
                        window.isStatusBarContrastEnforced = false
                    }
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = systemBarColor.luminance() > 0.5f
                        isAppearanceLightNavigationBars = !darkTheme
                    }
                }
                Surface(color = MaterialTheme.colorScheme.background) {
                    StudyWithLoveApp(settingsViewModel)
                }
            }
        }
    }

}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyWithLoveApp(settingsViewModel: SettingsViewModel) {
    val context = LocalContext.current
    val dashboardViewModel: StudyDashboardViewModel = viewModel()
    val dashboardState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val completedSessions = dashboardState.completedSessions
    val currentStreak = dashboardState.currentStreak
    val studyDays = dashboardState.studyDays
    val bestQuizScore = dashboardState.bestQuizScore
    val saveableStateHolder = rememberSaveableStateHolder()
    var quizEntryVersion by rememberSaveable { mutableStateOf(0) }
    var quizResultFullScreen by rememberSaveable { mutableStateOf(false) }
    var quizModePickerFullScreen by rememberSaveable { mutableStateOf(false) }
    var selectedModuleName by rememberSaveable { mutableStateOf<String?>(null) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var settingsEntryKey by rememberSaveable { mutableStateOf(0) }
    var showNoInternetDialog by rememberSaveable { mutableStateOf(false) }
    val introPreferences = remember(context) {
        context.getSharedPreferences("study_with_love_intro", android.content.Context.MODE_PRIVATE)
    }
    var showFirstRunIntro by rememberSaveable {
        mutableStateOf(!introPreferences.getBoolean("completed", false))
    }
    var onboardingReminderHour by rememberSaveable { mutableStateOf(18) }
    var onboardingReminderMinute by rememberSaveable { mutableStateOf(0) }
    val onboardingNotificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            settingsViewModel.setStudyReminders(true)
            StudyReminderScheduler.schedule(
                context,
                onboardingReminderHour,
                onboardingReminderMinute,
                setOf(1, 2, 3, 4, 5, 6, 7)
            )
        } else {
            settingsViewModel.setStudyReminders(false)
            StudyReminderScheduler.cancel(context)
            introPreferences.edit().putBoolean("reminders_enabled", false).apply()
        }
    }
    var updateDownloadInfo by remember(context) { mutableStateOf(AppUpdateManager.getDownloadInfo(context)) }
    val backupScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val density = LocalDensity.current
    var barHeight by remember { mutableStateOf(0.dp) }
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) backupScope.launch {
            runCatching { StudyBackupManager(context).export(uri) }
                .onSuccess { backupScope.launch { snackbarHostState.showSnackbar("Резервная копия сохранена") } }
                .onFailure { error ->
                    backupScope.launch { snackbarHostState.showSnackbar("Не удалось сохранить копию: ${error.message ?: "ошибка файла"}") }
                }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) backupScope.launch {
            runCatching { StudyBackupManager(context).import(uri) }
                .onSuccess { backupScope.launch { snackbarHostState.showSnackbar("Прогресс восстановлен") } }
                .onFailure { error ->
                    backupScope.launch { snackbarHostState.showSnackbar("Не удалось восстановить копию: ${error.message ?: "неверный файл"}") }
                }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(settingsOpen, lifecycleOwner) {
        if (settingsOpen) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    val latestInfo = withContext(Dispatchers.IO) {
                        AppUpdateManager.getDownloadInfo(context)
                    }
                    if (latestInfo != updateDownloadInfo) {
                        updateDownloadInfo = latestInfo
                    }
                    delay(1_000)
                }
            }
        }
    }
    val darkTheme by settingsViewModel.darkTheme.collectAsStateWithLifecycle()
    val accentTheme by settingsViewModel.accentTheme.collectAsStateWithLifecycle()
    val reminderDays by settingsViewModel.reminderDays.collectAsStateWithLifecycle()
    val soundEffectsEnabled by settingsViewModel.soundEffectsEnabled.collectAsStateWithLifecycle()
    val defaultSessionMinutes by settingsViewModel.defaultSessionMinutes.collectAsStateWithLifecycle()
    val selectedModule = StudyModule.entries.firstOrNull { it.name == selectedModuleName }
    val destinationKey = when {
        settingsOpen -> "settings"
        selectedModuleName != null -> selectedModuleName!!
        else -> "home"
    }
    val imeVisible = WindowInsets.isImeVisible
    val bottomBarVisible = !imeVisible && (selectedModuleName != "QUIZ" ||
        (!quizResultFullScreen && !quizModePickerFullScreen))
    val systemNavInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    BackHandler(enabled = settingsOpen || selectedModuleName != null) {
        if (settingsOpen) settingsOpen = false else selectedModuleName = null
    }

    Box(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
        AnimatedContent(
            targetState = destinationKey,
            modifier = Modifier.fillMaxSize().statusBarsPadding().imePadding()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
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
            CompositionLocalProvider(
                LocalBottomBarPadding provides (if (bottomBarVisible) barHeight else 0.dp)
            ) {
            saveableStateHolder.SaveableStateProvider(
                key = if (destination == "QUIZ") "QUIZ-$quizEntryVersion" else destination
            ) {
                when (destination) {
                    "settings" -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 18.dp)) {
                    val view = LocalView.current
                    val audioManager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
                    val remindersEnabled by settingsViewModel.studyReminders.collectAsStateWithLifecycle()
                    val reminderHour by settingsViewModel.reminderHour.collectAsStateWithLifecycle()
                    val reminderMinute by settingsViewModel.reminderMinute.collectAsStateWithLifecycle()
                    val deadlineReminderHour by settingsViewModel.deadlineReminderHour.collectAsStateWithLifecycle()
                    val deadlineReminderMinute by settingsViewModel.deadlineReminderMinute.collectAsStateWithLifecycle()
                    val deadlineRemindersEnabled by settingsViewModel.deadlineRemindersEnabled.collectAsStateWithLifecycle()
                    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                        if (granted) {
                            if (remindersEnabled) StudyReminderScheduler.schedule(context, reminderHour, reminderMinute, reminderDays)
                        } else {
                            settingsViewModel.setStudyReminders(false)
                            StudyReminderScheduler.cancel(context)
                        }
                    }
                    val exactAlarmSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            (context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms()
                        ) {
                            if (remindersEnabled) StudyReminderScheduler.schedule(context, reminderHour, reminderMinute, reminderDays)
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                com.studywithlove.app.v2.data.planner.PlannerReminderScheduler.restoreAll(context.applicationContext)
                            }
                        }
                    }
                    val hapticsEnabled by settingsViewModel.hapticsEnabled.collectAsStateWithLifecycle()
                    SettingsScreen(
                        onBack = { settingsOpen = false },
                        entryKey = settingsEntryKey,
                        darkTheme = darkTheme,
                        accentTheme = accentTheme,
                        onAccentThemeChange = { settingsViewModel.setAccentTheme(it) },
                        onDarkThemeChange = { enabled ->
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (soundEffectsEnabled) audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                            settingsViewModel.setDarkTheme(enabled)
                        },
                        studyReminders = remindersEnabled,
                        reminderTime = "%02d:%02d".format(reminderHour, reminderMinute),
                        selectedReminderDays = reminderDays,
                        onReminderDaysChange = { days ->
                            settingsViewModel.setReminderDays(days)
                            if (remindersEnabled) StudyReminderScheduler.schedule(context, reminderHour, reminderMinute, days)
                        },
                        onReminderTimeClick = {
                            TimePickerDialog(context, { _, hour, minute ->
                                settingsViewModel.setReminderTime(hour, minute)
                                if (remindersEnabled) StudyReminderScheduler.schedule(context, hour, minute, reminderDays)
                            }, reminderHour, reminderMinute, true).show()
                        },
                        deadlineRemindersEnabled = deadlineRemindersEnabled,
                        onDeadlineRemindersEnabledChange = { enabled ->
                            settingsViewModel.setDeadlineRemindersEnabled(enabled)
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                !(context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms()
                            ) {
                                exactAlarmSettings.launch(
                                    android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                        .setData(android.net.Uri.parse("package:${context.packageName}"))
                                )
                            } else {
                                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                    com.studywithlove.app.v2.data.planner.PlannerReminderScheduler.restoreAll(context.applicationContext)
                                }
                            }
                        },
                        deadlineReminderTime = "%02d:%02d".format(deadlineReminderHour, deadlineReminderMinute),
                        onDeadlineReminderTimeClick = {
                            TimePickerDialog(context, { _, hour, minute ->
                                settingsViewModel.setDeadlineReminderTime(hour, minute)
                                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                    com.studywithlove.app.v2.data.planner.PlannerReminderScheduler.restoreAll(context.applicationContext)
                                }
                            }, deadlineReminderHour, deadlineReminderMinute, true).show()
                        },
                        onStudyRemindersChange = { enabled ->
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (soundEffectsEnabled) audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                            settingsViewModel.setStudyReminders(enabled)
                            if (enabled) {
                                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                    notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                    !(context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms()
                                ) {
                                    exactAlarmSettings.launch(
                                        android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                            .setData(android.net.Uri.parse("package:${context.packageName}"))
                                    )
                                } else StudyReminderScheduler.schedule(context, reminderHour, reminderMinute, reminderDays)
                            } else StudyReminderScheduler.cancel(context)
                        },
                        hapticsEnabled = hapticsEnabled,
                        onHapticsChange = { enabled ->
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (soundEffectsEnabled) audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                            settingsViewModel.setHapticsEnabled(enabled)
                        },
                        soundEffectsEnabled = soundEffectsEnabled,
                        defaultSessionMinutes = defaultSessionMinutes,
                        onDefaultSessionMinutesChange = { minutes -> settingsViewModel.setDefaultSessionMinutes(minutes) },
                        updateDownloadInfo = updateDownloadInfo,
                        onSoundEffectsChange = { enabled ->
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                            settingsViewModel.setSoundEffectsEnabled(enabled)
                        },
                        onCheckUpdates = {
                            val connectivity = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                            val network = connectivity.activeNetwork
                            val capabilities = network?.let { connectivity.getNetworkCapabilities(it) }
                            if (capabilities == null || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                                showNoInternetDialog = true
                            } else {
                                AppUpdateManager.checkAndDownload(context, BuildConfig.VERSION_CODE) { message ->
                                    updateDownloadInfo = AppUpdateManager.getDownloadInfo(context)
                                    backupScope.launch { snackbarHostState.showSnackbar(message) }
                                }
                            }
                        },
                        onInstallUpdate = {
                            AppUpdateManager.installDownloadedUpdate(context)
                        },
                        onExportBackup = {
                            exportBackupLauncher.launch("study-with-love-backup.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
                        }
                    )
                }
                    }
                    "home" -> HomeScreen(
                        onModuleClick = {
                            if (it.name == "QUIZ" && selectedModuleName != "QUIZ") {
                                quizEntryVersion += 1
                                quizResultFullScreen = false
                                quizModePickerFullScreen = false
                            }
                            selectedModuleName = it.name
                        },
                        completedSessions = completedSessions,
                        currentStreak = currentStreak,
                        studyDays = studyDays,
                        bestQuizScore = bestQuizScore,
                        onSettingsClick = { settingsEntryKey += 1; settingsOpen = true },
                        onTimerClick = { selectedModuleName = "TIMER" }
                    )
                    "EXAM" -> Column(
                        modifier = Modifier.fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = { selectedModuleName = null }) {
                                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
                            }
                            Text("Мой экзамен", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(18.dp))
                        ExamScreen()
                        Spacer(Modifier.height(LocalBottomBarPadding.current))
                    }
                    "TIMER" -> Column(
                        modifier = Modifier.fillMaxSize()
                            .verticalScroll(rememberScrollState())
                             .padding(horizontal = 12.dp, vertical = 18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = { selectedModuleName = null }) {
                                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
                            }
                            Text("Таймер", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(18.dp))
                        StudySessionScreen(
                            completedSessions = completedSessions,
                            defaultMinutes = defaultSessionMinutes
                        )
                        Spacer(Modifier.height(LocalBottomBarPadding.current))
                    }
                    else -> {
                        val destinationModule = StudyModule.entries.firstOrNull { it.name == destination }
                        if (destinationModule != null) {
                            ModuleDestination(
                                module = destinationModule,
                                onBack = { selectedModuleName = null },
                                completedSessions = completedSessions,
                                bestQuizScore = bestQuizScore,
                                currentStreak = dashboardState.currentStreak,
                                longestStreak = dashboardState.longestStreak,
                                weeklyActivity = dashboardState.weeklyActivity,
                                defaultSessionMinutes = defaultSessionMinutes,
                                onSessionCompleted = {
                                    dashboardViewModel.recordCompletedSession()
                                },
                                onQuizResultScreenChange = { quizResultFullScreen = it },
                                onQuizModePickerScreenChange = { quizModePickerFullScreen = it },
                                soundEffectsEnabled = soundEffectsEnabled
                            )
                        }
                    }
                }
            }
            }
        }

        }

        // Draw navigation as a floating overlay; it must not reserve a Scaffold bottom-bar slot.
        if (bottomBarVisible) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter
            ) {
                // Fade the content into the floating bar instead of cutting cards off.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight + 28.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(
                                    androidx.compose.ui.graphics.Color.Transparent,
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Box(modifier = Modifier.onSizeChanged { barHeight = with(density) { it.height.toDp() } }) {
                    CleanBottomNavigation(
                        selectedDestination = if (settingsOpen) "SETTINGS" else selectedModuleName ?: "home",
                        onDestinationSelected = { destination ->
                            settingsOpen = destination == "SETTINGS"
                            if (destination == "QUIZ" && selectedModuleName != "QUIZ") {
                                quizEntryVersion += 1
                                quizResultFullScreen = false
                                quizModePickerFullScreen = false
                            }
                            selectedModuleName = if (destination == "home" || destination == "SETTINGS") null else destination
                        }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = if (bottomBarVisible) (barHeight - systemNavInset + 4.dp).coerceAtLeast(18.dp) else 18.dp)
        ) { data ->
            Snackbar(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                actionContentColor = MaterialTheme.colorScheme.primary,
                dismissActionContentColor = MaterialTheme.colorScheme.primary
            ) {
                Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (showNoInternetDialog) {
            NetworkUnavailableDialog(onDismiss = { showNoInternetDialog = false })
        }

        if (showFirstRunIntro) {
            FirstRunIntroDialog(
                initialAccentTheme = accentTheme,
                initialDarkTheme = darkTheme,
                onFinish = { userName, userGender, goal, subjects, dailyMinutes, remindersEnabled, reminderTime, selectedAccent, selectedDarkTheme ->
                    val timeParts = reminderTime.split(":")
                    onboardingReminderHour = timeParts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 18
                    onboardingReminderMinute = timeParts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0

                    introPreferences.edit()
                        .putBoolean("completed", true)
                        .putString("user_name", userName)
                        .putString("user_gender", userGender)
                        .putString("primary_goal", goal)
                        .putStringSet("study_subjects", subjects.toSet())
                        .putInt("daily_study_minutes", dailyMinutes)
                        .putBoolean("reminders_enabled", remindersEnabled)
                        .putString("reminder_time", reminderTime)
                        .putString("accent_theme", selectedAccent)
                        .putBoolean("dark_theme", selectedDarkTheme)
                        .apply()

                    settingsViewModel.setDefaultSessionMinutes(dailyMinutes)
                    settingsViewModel.setAccentTheme(selectedAccent)
                    settingsViewModel.setDarkTheme(selectedDarkTheme)
                    settingsViewModel.setReminderTime(onboardingReminderHour, onboardingReminderMinute)
                    settingsViewModel.setReminderDays(setOf(1, 2, 3, 4, 5, 6, 7))

                    if (remindersEnabled) {
                        if (Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            onboardingNotificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            settingsViewModel.setStudyReminders(true)
                            StudyReminderScheduler.schedule(
                                context,
                                onboardingReminderHour,
                                onboardingReminderMinute,
                                setOf(1, 2, 3, 4, 5, 6, 7)
                            )
                        }
                    } else {
                        settingsViewModel.setStudyReminders(false)
                        StudyReminderScheduler.cancel(context)
                    }
                    showFirstRunIntro = false
                }
            )
        }
    }
}


@Composable
private fun CleanBottomNavigation(
    selectedDestination: String?,
    onDestinationSelected: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shadowElevation = 16.dp,
            tonalElevation = 3.dp,
            border = androidx.compose.foundation.BorderStroke(
                1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CleanNavigationItem("home", Icons.Rounded.Home, "Главная", selectedDestination, onDestinationSelected)
                CleanNavigationItem("STUDY", Icons.Rounded.MenuBook, "Уроки", selectedDestination, onDestinationSelected)
                CleanNavigationItem("QUIZ", Icons.Rounded.Quiz, "Викторина", selectedDestination, onDestinationSelected)
                CleanNavigationItem("EXAM", Icons.Rounded.School, "Экзамен", selectedDestination, onDestinationSelected)
                CleanNavigationItem("TIMER", Icons.Rounded.Timer, "Таймер", selectedDestination, onDestinationSelected)
                CleanNavigationItem("SETTINGS", Icons.Rounded.Settings, "Настройки", selectedDestination, onDestinationSelected)
            }
        }
    }
}

@Composable
private fun RowScope.CleanNavigationItem(
    destination: String,
    icon: ImageVector,
    label: String,
    selectedDestination: String?,
    onDestinationSelected: (String) -> Unit
) {
    val selected = selectedDestination == destination
    val interaction = remember(destination) { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.90f)
        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
        animationSpec = tween(220),
        label = "bottom-navigation-icon-tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.88f
            selected -> 1.06f
            else -> 0.96f
        },
        animationSpec = tween(180),
        label = "bottom-navigation-icon-scale"
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(220),
        label = "bottom-navigation-indicator-alpha"
    )

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab
            ) { onDestinationSelected(destination) },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(width = 48.dp, height = 42.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = indicatorAlpha),
            content = {}
        )
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp).scale(iconScale)
        )
    }
}
