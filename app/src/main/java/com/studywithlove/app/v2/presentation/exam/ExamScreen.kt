package com.studywithlove.app.v2.presentation.exam

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val EXAM_PREFS = "exam_settings"
private const val EXAM_DAY_KEY = "exam_epoch_day"

@Composable
fun ExamScreen() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences(EXAM_PREFS, android.content.Context.MODE_PRIVATE)
    }
    var examEpochDay by rememberSaveable {
        mutableLongStateOf(preferences.getLong(EXAM_DAY_KEY, -1L))
    }
    val today = LocalDate.now()
    val examDate = if (examEpochDay >= 0L) LocalDate.ofEpochDay(examEpochDay) else null
    val daysLeft = examDate?.let { ChronoUnit.DAYS.between(today, it) }

    fun chooseExamDate() {
        val initial = examDate ?: today
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val selected = LocalDate.of(year, month + 1, day).toEpochDay()
                examEpochDay = selected
                preferences.edit().putLong(EXAM_DAY_KEY, selected).apply()
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).apply {
            datePicker.minDate = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.show()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Подготовка к важному дню",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Укажи дату экзамена — приложение покажет, сколько времени осталось.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            if (examDate == null) {
                Text("Дата экзамена ещё не добавлена", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = ::chooseExamDate, modifier = Modifier.fillMaxWidth()) {
                    Text("Добавить экзамен")
                }
            } else {
                Text(
                    examDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ru"))),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    when {
                        daysLeft == 0L -> "Экзамен сегодня"
                        daysLeft == 1L -> "Остался 1 день"
                        daysLeft != null && daysLeft > 1L -> "Осталось $daysLeft дней"
                        else -> "Дата экзамена прошла"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(onClick = ::chooseExamDate, modifier = Modifier.weight(1f)) {
                        Text("Изменить дату")
                    }
                    OutlinedButton(
                        onClick = {
                            examEpochDay = -1L
                            preferences.edit().remove(EXAM_DAY_KEY).apply()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Удалить")
                    }
                }
            }
        }
    }
}
