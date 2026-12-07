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
    BackHandler(enabled = selectedCategory != null) { selectedCategory = null }
    val categories = listOf(
        Triple("appearance", "Внешний вид", "Тема и оформление"),
        Triple("study", "Учёба", "Занятия, звук и управление"),
        Triple("reminders", "Напоминания", "Расписание уведомлений"),
        Triple("data", "Данные", "Резервная копия и восстановление"),
        Triple("about", "О приложении", "Версия и обновления")
    )
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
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
        if (selectedCategory == null) {
            Text("ПЕРСОНАЛИЗАЦИЯ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            categories.forEach { (key, title, subtitle) ->
                val icon: @Composable () -> Unit = {
                    when (key) {
                        "appearance" -> Icon(Icons.Rounded.Palette, contentDescription = null)
                        "study" -> Icon(Icons.Rounded.School, contentDescription = null)
                        "reminders" -> Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                        "data" -> Icon(Icons.Rounded.Storage, contentDescription = null)
                        else -> Icon(Icons.Rounded.Info, contentDescription = null)
                    }
                }
                SettingsCategoryEntry(icon, title, subtitle) { selectedCategory = key }
            }
        } else {
            when (selectedCategory) {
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
                            Icon(Icons.Rounded.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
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
private fun PaletteSettingsScreen(
    darkTheme: Boolean,
    accentTheme: String,
    onAccentThemeChange: (String) -> Unit
) {
    val palettes = listOf(
        "blue" to "Голубой",
        "violet" to "Фиолетовый",
        "mint" to "Мятный",
        "rose" to "Розовый",
        "peach" to "Персиковый",
        "gold" to "Золотой"
    )
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "Предпросмотр главной",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(25.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            StudyWithLoveTheme(darkTheme = darkTheme, accentTheme = accentTheme) {
                Column(
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Study with Love", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text("Твой учебный ритм", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ) {
                            Text("✦", modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ДНИ" to "12", "УРОКИ" to "08", "РЕКОРД" to "24").forEach { (label, value) ->
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(15.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                elevation = CardDefaults.cardElevation(0.dp)
                            ) {
                                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp)) {
                                    Text(value, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                                    Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(17.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Продолжить обучение", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                            Text("Математика", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Следующая тема · 15 минут", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Уроки", "Викторина").forEach { label ->
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                elevation = CardDefaults.cardElevation(0.dp)
                            ) {
                                Text(label, modifier = Modifier.padding(13.dp), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        Text("Выбери цвет приложения", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Изменения применяются сразу — и к предпросмотру, и ко всему приложению.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        palettes.chunked(2).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                line.forEach { (key, label) ->
                    val swatch = when (key) {
                        "violet" -> Color(0xFF9B8CFF)
                        "mint" -> Color(0xFF39A98A)
                        "rose" -> Color(0xFFD66B9A)
                        "peach" -> Color(0xFFD98262)
                        "gold" -> Color(0xFFB58A35)
                        else -> Color(0xFF4C9BD3)
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        onClick = { onAccentThemeChange(key) },
                        shape = RoundedCornerShape(16.dp),
                        border = if (accentTheme == key) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (accentTheme == key) 2.dp else 0.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(
                                Modifier.size(25.dp).background(swatch, RoundedCornerShape(50))
                            )
                            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            if (accentTheme == key) Icon(Icons.Rounded.CheckCircle, contentDescription = "Выбрано", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (line.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SettingsCategoryEntry(icon: @Composable () -> Unit, title: String, subtitle: String, onClick: () -> Unit) {
    val interaction = remember(title) { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(140), label = "settings-entry-press")
    Card(modifier = Modifier.fillMaxWidth().scale(pressScale).clickable(interactionSource = interaction, indication = null, onClick = onClick), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 86.dp).padding(horizontal = 17.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Surface(shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)) {
                androidx.compose.foundation.layout.Box(Modifier.padding(11.dp)) {
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.primary) { icon() }
                }
            }
            Column(Modifier.weight(1f).padding(start = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
        Column(content = content)
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingInfo(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsDivider() {
    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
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
