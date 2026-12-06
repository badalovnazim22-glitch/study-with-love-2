package com.studywithlove.app.v2.presentation.settings

import com.studywithlove.app.v2.BuildConfig
import com.studywithlove.app.v2.data.update.UpdateDownloadInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.ArrowBack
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    studyReminders: Boolean,
    onStudyRemindersChange: (Boolean) -> Unit,
    reminderTime: String,
    onReminderTimeClick: () -> Unit,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    soundEffectsEnabled: Boolean,
    onSoundEffectsChange: (Boolean) -> Unit,
    defaultSessionMinutes: Int,
    onDefaultSessionMinutesChange: (Int) -> Unit,
    updateDownloadInfo: UpdateDownloadInfo?,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: () -> Unit
) {
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    val categories = listOf(
        Triple("appearance", "Внешний вид", "Оформление и цветовая тема"),
        Triple("study", "Учёба", "Длительность и параметры занятий"),
        Triple("reminders", "Напоминания", "Расписание и уведомления"),
        Triple("controls", "Управление", "Отклик и звуки интерфейса"),
        Triple("about", "О приложении", "Версия и обновления")
    )
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (selectedCategory == null) {
            SettingsIntro()
            categories.forEach { (key, title, subtitle) ->
                val icon: @Composable () -> Unit = {
                    when (key) {
                        "appearance" -> Icon(Icons.Rounded.Palette, contentDescription = null)
                        "study" -> Icon(Icons.Rounded.School, contentDescription = null)
                        "reminders" -> Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                        "controls" -> Icon(Icons.Rounded.Tune, contentDescription = null)
                        else -> Icon(Icons.Rounded.Info, contentDescription = null)
                    }
                }
                SettingsCategoryEntry(
                    icon = icon,
                    title = title,
                    subtitle = subtitle,
                    onClick = { selectedCategory = key }
                )
            }
        } else {
            val selected = categories.first { it.first == selectedCategory }
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.IconButton(onClick = { selectedCategory = null }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "К категориям")
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(selected.second, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(selected.third, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            when (selectedCategory) {
                "appearance" -> SettingsCategory(
                    icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                    title = "Тема приложения",
                    subtitle = "Выбери удобное оформление"
                ) {
                    SettingSwitch("Светлая тема", "Чистый белый фон и мягкие акценты", !darkTheme) { onDarkThemeChange(!it) }
                    SettingsDivider()
                    SettingSwitch("Тёмная тема Premium", "Глубокий фон и фиолетовые акценты", darkTheme, onDarkThemeChange)
                }
                "study" -> SettingsCategory(
                    icon = { Icon(Icons.Rounded.School, contentDescription = null) },
                    title = "Параметры занятий",
                    subtitle = "Длительность по умолчанию"
                ) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Длительность занятия", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Время для нового учебного таймера", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 25, 45).forEach { minutes ->
                                FilterChip(selected = defaultSessionMinutes == minutes, onClick = { onDefaultSessionMinutesChange(minutes) }, label = { Text("$minutes мин") })
                            }
                        }
                    }
                }
                "reminders" -> SettingsCategory(
                    icon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null) },
                    title = "Напоминания о занятиях",
                    subtitle = "Ежедневное расписание"
                ) {
                    SettingSwitch("Напоминания", "Уведомление в выбранное время", studyReminders, onStudyRemindersChange)
                    SettingsDivider()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Время напоминания", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Повторяется каждый день", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = onReminderTimeClick) { Text(reminderTime) }
                    }
                }
                "controls" -> SettingsCategory(
                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                    title = "Отклик интерфейса",
                    subtitle = "Настрой реакции приложения"
                ) {
                    SettingSwitch("Виброотклик", "Лёгкая вибрация при действиях", hapticsEnabled, onHapticsChange)
                    SettingsDivider()
                    SettingSwitch("Звуки интерфейса", "Звуковые эффекты при нажатиях", soundEffectsEnabled, onSoundEffectsChange)
                }
                "about" -> SettingsCategory(
                    icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                    title = "Study with Love",
                    subtitle = "Информация и обновления"
                ) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Версия ${BuildConfig.VERSION_NAME} · Android 12 и новее", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) { Text("Проверить обновления") }
                        updateDownloadInfo?.let { UpdateDownloadCard(info = it, onInstall = onInstallUpdate) }
                        Text("Новая версия загружается прямо в приложении. Перед установкой Android попросит подтверждение.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsCategoryEntry(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
            ) {
                androidx.compose.foundation.layout.Box(Modifier.padding(11.dp)) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.primary
                    ) { icon() }
                }
            }
            Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp).height(16.dp))
        }
    }
}

@Composable
private fun SettingsIntro() {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            "ПЕРСОНАЛИЗАЦИЯ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )
        Text(
            "Настрой приложение под себя",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Все параметры собраны по понятным категориям.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsCategory(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.primary
                    ) { icon() }
                }
            }
            Column(
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsDivider() {
    androidx.compose.material3.HorizontalDivider(
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    )
}


@Composable
private fun UpdateDownloadCard(
    info: UpdateDownloadInfo,
    onInstall: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = when {
                    info.isDownloading -> "Загрузка обновления"
                    info.isReadyToInstall -> "Обновление загружено"
                    else -> "Ошибка загрузки"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            when {
                info.isDownloading -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Study with Love",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${info.progress}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = info.progress / 100f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Можно продолжать пользоваться приложением.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                info.isReadyToInstall -> {
                    Text(
                        "Файл APK сохранён. Остался последний шаг — установка.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onInstall, modifier = Modifier.fillMaxWidth()) {
                        Text("Установить обновление")
                    }
                }
                else -> {
                    Text(
                        info.error ?: "Не удалось загрузить обновление.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
