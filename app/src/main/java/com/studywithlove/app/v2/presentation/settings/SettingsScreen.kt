package com.studywithlove.app.v2.presentation.settings

import com.studywithlove.app.v2.BuildConfig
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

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
    onCheckUpdates: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Внешний вид",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        SettingsCard {
            SettingSwitch(
                title = "Светлая тема",
                subtitle = "Белое оформление с мягкими контрастами",
                checked = !darkTheme,
                onCheckedChange = { onDarkThemeChange(!it) }
            )
            SettingsDivider()
            SettingSwitch(
                title = "Тёмная тема Premium",
                subtitle = "Глубокий тёмный фон и фиолетовые акценты",
                checked = darkTheme,
                onCheckedChange = { onDarkThemeChange(it) }
            )
        }

        Text(
            "УЧЁБА",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        SettingsCard {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Длительность занятия по умолчанию", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text("Можно изменить и перед запуском таймера", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45).forEach { minutes ->
                        FilterChip(selected = defaultSessionMinutes == minutes, onClick = { onDefaultSessionMinutesChange(minutes) }, label = { Text("$minutes мин") })
                    }
                }
            }
        }

        Text(
            "ПРЕДПОЧТЕНИЯ",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        SettingsCard {
            SettingSwitch(
                title = "Напоминания о занятиях",
                subtitle = "Ежедневное уведомление в выбранное время",
                checked = studyReminders,
                onCheckedChange = onStudyRemindersChange
            )
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Время напоминания", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Каждый день", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = onReminderTimeClick) { Text(reminderTime) }
            }
            SettingsDivider()
            SettingSwitch(
                title = "Виброотклик",
                subtitle = "Предпочтение вибрации при действиях",
                checked = hapticsEnabled,
                onCheckedChange = onHapticsChange
            )
            SettingsDivider()
            SettingSwitch(
                title = "Звуки интерфейса",
                subtitle = "Предпочтение звуковых эффектов приложения",
                checked = soundEffectsEnabled,
                onCheckedChange = onSoundEffectsChange
            )
        }

        Text(
            "О ПРИЛОЖЕНИИ",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        SettingsCard {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    "Study with Love",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Версия ${BuildConfig.VERSION_NAME} · Android 12 и новее",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                    Text("Проверить и установить обновление")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Приложение само проверит версию и загрузит APK. Для завершения Android попросит разрешить установку и подтвердить обновление.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(content = content)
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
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
