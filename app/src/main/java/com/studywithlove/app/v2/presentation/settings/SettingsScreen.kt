package com.studywithlove.app.v2.presentation.settings

import androidx.activity.compose.BackHandler
import androidx.compose.ui.window.Dialog
import com.studywithlove.app.v2.BuildConfig
import com.studywithlove.app.v2.data.update.UpdateDownloadInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import com.studywithlove.app.v2.ui.theme.StudyWithLoveTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    accentTheme: String,
    onAccentThemeChange: (String) -> Unit,
    studyReminders: Boolean,
    onStudyRemindersChange: (Boolean) -> Unit,
    reminderTime: String,
    onReminderTimeClick: () -> Unit,
    deadlineRemindersEnabled: Boolean,
    onDeadlineRemindersEnabledChange: (Boolean) -> Unit,
    deadlineReminderTime: String,
    onDeadlineReminderTimeClick: () -> Unit,
    selectedReminderDays: Set<Int>,
    onReminderDaysChange: (Set<Int>) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    soundEffectsEnabled: Boolean,
    onSoundEffectsChange: (Boolean) -> Unit,
    defaultSessionMinutes: Int,
    onDefaultSessionMinutesChange: (Int) -> Unit,
    updateDownloadInfo: UpdateDownloadInfo?,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    entryKey: Int = 0
) {
    var selectedCategory by rememberSaveable(entryKey) { mutableStateOf<String?>(null) }
    var settingsEntered by rememberSaveable(entryKey) { mutableStateOf(false) }
    LaunchedEffect(entryKey) { settingsEntered = true }
    val entryScale by animateFloatAsState(if (settingsEntered) 1f else 0.965f, tween(260), label = "settings-entry-scale")
    val entryAlpha by animateFloatAsState(if (settingsEntered) 1f else 0f, tween(260), label = "settings-entry-alpha")
    BackHandler(enabled = selectedCategory != null) { selectedCategory = null }
    val categories = listOf(
        Triple("appearance", "Внешний вид", "Тема и оформление"),
        Triple("study", "Учёба", "Занятия, звук и управление"),
        Triple("reminders", "Напоминания", "Расписание уведомлений"),
        Triple("data", "Данные", "Резервная копия и восстановление"),
        Triple("about", "О приложении", "Версия и обновления")
    )
    Column(
        modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = entryScale, scaleY = entryScale, alpha = entryAlpha).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.IconButton(
                onClick = { if (selectedCategory == null) onBack() else selectedCategory = null }
            ) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад") }
            Text(
                text = if (selectedCategory == null) "Настройки" else if (selectedCategory == "palette") "Цветовая палитра" else categories.first { it.first == selectedCategory }.second,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Crossfade(
            targetState = selectedCategory,
            animationSpec = tween(220),
            label = "settings-category-transition"
        ) { category ->
            if (category == null) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("РАЗДЕЛЫ НАСТРОЕК", modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                categories.forEach { (key, title, subtitle) ->
                val icon: @Composable () -> Unit = {
                    when (key) {
                        "appearance" -> Icon(Icons.Rounded.Palette, contentDescription = "Внешний вид")
                        "study" -> Icon(Icons.Rounded.School, contentDescription = "Учёба")
                        "reminders" -> Icon(Icons.Rounded.NotificationsActive, contentDescription = "Напоминания")
                        "data" -> Icon(Icons.Rounded.Storage, contentDescription = "Резервная копия и данные")
                        else -> Icon(Icons.Rounded.Info, contentDescription = "О приложении")
                    }
                }
                SettingsCategoryEntry(icon, title, subtitle) { selectedCategory = key }
                }
            }
            } else {
            when (category) {
                "appearance" -> SettingsGroup {
                    SettingSwitch("Тёмная тема", "Комфортное оформление при слабом освещении", darkTheme, onDarkThemeChange)
                    SettingsDivider()
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        shape = RoundedCornerShape(17.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        onClick = { selectedCategory = "palette" }
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Цветовая палитра", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Предпросмотр главного экрана и выбор темы", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Rounded.ArrowForwardIos, contentDescription = "Открыть цветовую палитру", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                    SettingsDivider()
                    SettingInfo("Оформление карточек", "Скругления и отступы сохраняют единый стиль во всех разделах.")
                    SettingsDivider()
                    SettingInfo("Цвет текста и значков", "Контраст автоматически подстраивается под светлую или тёмную тему.")
                }
                "palette" -> PaletteSettingsScreen(darkTheme, accentTheme, onAccentThemeChange)
                "study" -> SettingsGroup {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Длительность занятия", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Выбери время для нового занятия", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 25, 45).forEach { minutes ->
                                val selected = defaultSessionMinutes == minutes
                                val interaction = remember(minutes) { MutableInteractionSource() }
                                val pressed by interaction.collectIsPressedAsState()
                                val pressScale by animateFloatAsState(if (pressed) 0.94f else 1f, tween(130), label = "duration-press-$minutes")
                                Card(
                                    modifier = Modifier.weight(1f).scale(pressScale).clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = { onDefaultSessionMinutesChange(minutes) }
                                    ),
                                    shape = RoundedCornerShape(15.dp),
                                    border = if (selected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                    colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant),
                                    elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 2.dp else 0.dp)
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(vertical = 13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$minutes", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                        Text("минут", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (selected) Text("Выбрано", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    SettingsDivider()
                    SettingSwitch("Звуковые эффекты", "Звуки нажатий и действий в приложении и викторине", soundEffectsEnabled, onSoundEffectsChange)
                    SettingsDivider()
                    SettingSwitch("Виброотклик", "Лёгкая тактильная обратная связь", hapticsEnabled, onHapticsChange)
                }
                "reminders" -> SettingsGroup {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingSwitch("Напоминания", "Уведомлять о времени занятий", studyReminders, onStudyRemindersChange)
                        Column(
                            modifier = Modifier.fillMaxWidth().graphicsLayer(alpha = if (studyReminders) 1f else 0.38f),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Время напоминания", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Когда присылать уведомление", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = onReminderTimeClick, enabled = studyReminders) { Text(reminderTime) }
                            }
                            SettingsDivider()
                            SettingSwitch("Напоминания о сроках", "Уведомлять за день до срока и в день выполнения", deadlineRemindersEnabled, onDeadlineRemindersEnabledChange)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Время напоминания о сроках", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Одинаковое время для всех задач", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = onDeadlineReminderTimeClick, enabled = deadlineRemindersEnabled) { Text(deadlineReminderTime) }
                            }
                            SettingsDivider()
                            Text("Дни уведомлений", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Выбери дни, когда напоминать об учёбе", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val days = listOf(2 to "Пн", 3 to "Вт", 4 to "Ср", 5 to "Чт", 6 to "Пт", 7 to "Сб", 1 to "Вс")
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                days.forEach { (day, label) ->
                                    FilterChip(
                                        modifier = Modifier.weight(1f),
                                        selected = day in selectedReminderDays,
                                        enabled = studyReminders,
                                        onClick = {
                                            val updated = if (day in selectedReminderDays) selectedReminderDays - day else selectedReminderDays + day
                                            if (updated.isNotEmpty()) onReminderDaysChange(updated)
                                        },
                                        label = { Text(label, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
                "about" -> UpdateSettingsCard(info = updateDownloadInfo, onCheckUpdates = onCheckUpdates, onInstall = onInstallUpdate)
                "data" -> BackupSettingsCard(onExport = onExportBackup, onImport = onImportBackup)
            }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (updateDownloadInfo?.isDownloading == true) {
        Dialog(onDismissRequest = {}) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Text("Загрузка обновления", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Приложение загружает новую версию. Не закрывайте это окно до завершения.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Загрузка APK", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text("${updateDownloadInfo.progress}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { updateDownloadInfo.progress.coerceIn(0, 100) / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("После загрузки здесь появится кнопка установки.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun UpdateSettingsCard(info: UpdateDownloadInfo?, onCheckUpdates: () -> Unit, onInstall: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text("Обновление приложения", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Установлена версия ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            when {
                info?.isDownloading == true -> {
                    // Download progress is shown only in the modal dialog above.
                    Spacer(Modifier.height(2.dp))
                }
                info?.isReadyToInstall == true -> {
                    Text("Загрузка завершена. Запускаем системный установщик Android автоматически.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                info?.error != null -> {
                    Text(info.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) { Text("Повторить проверку") }
                }
                else -> {
                    Text("Одно нажатие — проверка, загрузка и автоматический запуск установки.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) { Text("Обновить приложение") }
                }
            }
        }
    }
}


@Composable
private fun BackupSettingsCard(onExport: () -> Unit, onImport: () -> Unit) {
    var confirmImport by rememberSaveable { mutableStateOf(false) }
    SettingsGroup {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Резервная копия", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Сохраняйте статистику, рекорды викторин, учебные задачи и историю завершённых занятий в JSON-файл. Файл остаётся на вашем устройстве или в выбранном вами месте.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onExport, modifier = Modifier.fillMaxWidth()) {
                Text("Экспортировать прогресс")
            }
            OutlinedButton(onClick = { confirmImport = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Импортировать прогресс")
            }
            Text(
                "При импорте текущие данные этих разделов будут заменены содержимым файла.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (confirmImport) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text("Восстановить прогресс?") },
            text = { Text("Текущая статистика, рекорды, задачи и история занятий будут заменены данными из выбранного файла.") },
            confirmButton = {
                Button(onClick = {
                    confirmImport = false
                    onImport()
                }) { Text("Продолжить") }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmImport = false }) { Text("Отмена") }
            }
        )
    }
}
