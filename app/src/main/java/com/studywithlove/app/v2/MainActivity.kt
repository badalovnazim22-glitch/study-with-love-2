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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateTopPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.toArgb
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studywithlove.app.v2.domain.study.StudyModule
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
                val systemBarColor = MaterialTheme.colorScheme.background.toArgb()
                SideEffect {
                    // Keep Android system bars on the same surface as the active app theme.
                    // Draw the app surface behind Android's system bars.
                    // The root Box paints the background; the floating pill must not.
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    // Keep the Android navigation/gesture area transparent so the app
                    // content remains visible behind the floating bottom navigation.
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        window.navigationBarDividerColor = android.graphics.Color.TRANSPARENT
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                        window.isStatusBarContrastEnforced = false
                    }
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !darkTheme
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
    var introStep by rememberSaveable { mutableStateOf(0) }
    var updateDownloadInfo by remember(context) { mutableStateOf(AppUpdateManager.getDownloadInfo(context)) }
    val backupScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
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
    LaunchedEffect(settingsOpen) {
        while (settingsOpen) {
            updateDownloadInfo = AppUpdateManager.getDownloadInfo(context)
            delay(500)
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
    val bottomBarVisible = selectedModuleName != "QUIZ" || (!quizResultFullScreen && !quizModePickerFullScreen)

    BackHandler(enabled = settingsOpen || selectedModuleName != null) {
        if (settingsOpen) settingsOpen = false else selectedModuleName = null
    }

    Box(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (bottomBarVisible) {
                    CompactBottomBar(
                        selectedDestination = if (settingsOpen) null else selectedModuleName ?: "home",
                        onDestinationSelected = { destination ->
                            settingsOpen = false
                            if (destination == "QUIZ") {
                                quizEntryVersion += 1
                                quizResultFullScreen = false
                            }
                            selectedModuleName = if (destination == "home") null else destination
                        }
                    )
                }
            }
        ) { innerPadding ->
        AnimatedContent(
            targetState = destinationKey,
            modifier = Modifier.fillMaxSize().statusBarsPadding().imePadding()
                // Draw the page beneath the floating navigation bar.
                // Scrollable destinations add their own bottom spacer below.
                .padding(
                    start = innerPadding.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
                ),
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
            saveableStateHolder.SaveableStateProvider(
                key = if (destination == "QUIZ") "QUIZ-$quizEntryVersion" else destination
            ) {
                when (destination) {
                    "settings" -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
                    val view = LocalView.current
                    val audioManager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
                    val remindersEnabled by settingsViewModel.studyReminders.collectAsStateWithLifecycle()
                    val reminderHour by settingsViewModel.reminderHour.collectAsStateWithLifecycle()
                    val reminderMinute by settingsViewModel.reminderMinute.collectAsStateWithLifecycle()
                    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                        if (granted) {
                            if (remindersEnabled) StudyReminderScheduler.schedule(context, reminderHour, reminderMinute, reminderDays)
                        } else {
                            settingsViewModel.setStudyReminders(false)
                            StudyReminderScheduler.cancel(context)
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
                        onStudyRemindersChange = { enabled ->
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (soundEffectsEnabled) audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK)
                            settingsViewModel.setStudyReminders(enabled)
                            if (enabled) {
                                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                    notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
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
                        onModuleClick = { selectedModuleName = it.name },
                        completedSessions = completedSessions,
                        currentStreak = currentStreak,
                        studyDays = studyDays,
                        bestQuizScore = bestQuizScore,
                        onSettingsClick = { settingsEntryKey += 1; settingsOpen = true },
                        onTimerClick = { selectedModuleName = "TIMER" }
                    )
                    "EXAM" -> Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)
                    ) {
                        Text("Мой экзамен", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(18.dp))
                        ExamScreen()
                    }
                    "TIMER" -> Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)
                    ) {
                        Text("Таймер", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(18.dp))
                        StudySessionScreen(
                            completedSessions = completedSessions,
                            defaultMinutes = defaultSessionMinutes,
                            onSessionCompleted = { dashboardViewModel.recordCompletedSession() }
                        )
                    }
                    else -> {
                        val destinationModule = StudyModule.entries.firstOrNull { it.name == destination }
                        if (destinationModule != null) {
                            ModuleDestination(
                                module = destinationModule,
                                onBack = { selectedModuleName = null },
                                completedSessions = completedSessions,
                                bestQuizScore = bestQuizScore,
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

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = if (bottomBarVisible) 82.dp else 18.dp)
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
            AlertDialog(
                onDismissRequest = { showNoInternetDialog = false },
                title = { Text("Нет интернета", fontWeight = FontWeight.Bold) },
                text = { Text("Проверь подключение и попробуй снова.") },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = { showNoInternetDialog = false }) {
                        Text("Понятно")
                    }
                },
                shape = RoundedCornerShape(22.dp),
                containerColor = MaterialTheme.colorScheme.surface
            )
        }

        if (showFirstRunIntro) {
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
                        Text(page.third, color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        if (introStep < introPages.lastIndex) introStep += 1
                        else {
                            introPreferences.edit().putBoolean("completed", true).apply()
                            showFirstRunIntro = false
                        }
                    }) { Text(if (introStep < introPages.lastIndex) "Далее" else "Начать") }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        introPreferences.edit().putBoolean("completed", true).apply()
                        showFirstRunIntro = false
                    }) { Text("Пропустить") }
                }
            )
        }
    }
}
@Composable
private fun CompactBottomBar(
    modifier: Modifier = Modifier,
    selectedDestination: String?,
    onDestinationSelected: (String) -> Unit
) {
    // Scaffold owns the bottom-bar slot; this surface is fully opaque.
    Box(
        modifier = modifier.navigationBarsPadding().imePadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 8.dp, bottom = 18.dp)
                .height(64.dp),
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 1f),
            tonalElevation = 0.dp,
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
                CompactNavigationItem("QUIZ", Icons.Rounded.Quiz, "Викторина", selectedDestination, onDestinationSelected)
                CompactNavigationItem("EXAM", Icons.Rounded.School, "Мой экзамен", selectedDestination, onDestinationSelected)
                CompactNavigationItem("TIMER", Icons.Rounded.Timer, "Таймер", selectedDestination, onDestinationSelected)
            }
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
    val interaction = remember(destination) { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val indicatorScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else if (selected) 1.04f else 0.94f,
        animationSpec = tween(150),
        label = "navigation-indicator-scale"
    )
    Column(
        modifier = Modifier.weight(1f).fillMaxHeight()
            .clickable(
                interactionSource = interaction,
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
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = tint,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun ModuleDestination(
    module: StudyModule,
    onBack: () -> Unit,
    completedSessions: Int,
    bestQuizScore: Int,
    weeklyActivity: List<com.studywithlove.app.v2.data.study.WeeklyStudyDay>,
    defaultSessionMinutes: Int,
    onSessionCompleted: () -> Unit,
    onQuizResultScreenChange: (Boolean) -> Unit,
    onQuizModePickerScreenChange: (Boolean) -> Unit,
    soundEffectsEnabled: Boolean
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val contentHorizontalPadding = when {
        screenWidthDp < 360 -> 14.dp
        screenWidthDp >= 600 -> 32.dp
        else -> 22.dp
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                horizontal = if (module == StudyModule.QUIZ) 0.dp else contentHorizontalPadding,
                vertical = if (module == StudyModule.QUIZ) 0.dp else 18.dp
            )
            .then(
                if (module == StudyModule.PROGRESS || module == StudyModule.ACHIEVEMENTS || module == StudyModule.ATMOSPHERE || module == StudyModule.EXAM || module == StudyModule.STUDY) {
                    Modifier.verticalScroll(rememberScrollState())
                } else Modifier
            ),
        verticalArrangement = Arrangement.Top
    ) {
        if (module != StudyModule.QUIZ) {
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
        }
        if (module == StudyModule.PROGRESS || module == StudyModule.ACHIEVEMENTS) {
            ProgressScreen(completedSessions = completedSessions, bestQuizScore = bestQuizScore)
        } else if (module == StudyModule.QUIZ) {
            QuizScreen(onResultScreenChange = onQuizResultScreenChange, onModePickerScreenChange = onQuizModePickerScreenChange, onExit = onBack, soundEffectsEnabled = soundEffectsEnabled)
        } else if (module == StudyModule.PLANNER) {
            PlannerScreen()
        } else if (module == StudyModule.STUDY) {
            LessonsScreen()
        } else if (module == StudyModule.EXAM) {
            ExamScreen()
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
        if (module != StudyModule.QUIZ && module != StudyModule.STUDY) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onBack) {
                Text("На главную")
            }
        }
        // Reserve scrollable space for the floating navigation without a black backing strip.
        Spacer(Modifier.height(104.dp))
    }
}

private fun moduleDescription(module: StudyModule): String = when (module) {
    StudyModule.QUIZ -> "Математика и английский язык. Здесь появятся уровни сложности, игровые сессии, таймер и результаты."
    StudyModule.PLANNER -> "Планирование учебных задач, расписание и отметки о выполнении."
    StudyModule.PROGRESS -> "Уровень, XP и твой учебный рост."
    StudyModule.ACHIEVEMENTS -> "История прогресса, серии занятий, личные рекорды и награды."
    StudyModule.ATMOSPHERE -> "Фоновые звуки и настройки атмосферы для спокойной концентрации."
    StudyModule.STUDY -> "Список уроков: добавляй темы и отмечай изученное."
    StudyModule.EXAM -> "Добавь дату экзамена и следи, сколько дней осталось."
}
