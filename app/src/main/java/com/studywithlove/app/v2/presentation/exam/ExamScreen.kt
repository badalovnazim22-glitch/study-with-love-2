package com.studywithlove.app.v2.presentation.exam

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val EXAM_PREFS = "exam_settings"
private const val EXAM_GOALS_KEY = "exam_goals_v2"
private const val EXAM_TOPICS_KEY = "exam_topics_v2"
private const val EXAM_MAIN_GOAL_KEY = "exam_main_goal_v2"
private val examDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru"))

private data class ExamGoal(val id: Long, val title: String, val examDay: Long, val createdDay: Long, val progress: Float)
private data class ExamTopic(val title: String, val completed: Boolean)

private fun loadGoals(context: Context): List<ExamGoal> = runCatching {
    val raw = context.getSharedPreferences(EXAM_PREFS, Context.MODE_PRIVATE).getString(EXAM_GOALS_KEY, null)
        ?: return@runCatching emptyList()
    val array = JSONArray(raw)
    List(array.length()) { i ->
        val item = array.getJSONObject(i)
        ExamGoal(item.getLong("id"), item.getString("title"), item.getLong("examDay"),
            item.getLong("createdDay"), item.optDouble("progress", 0.0).toFloat().coerceIn(0f, 1f))
    }
}.getOrDefault(emptyList())

private fun saveGoals(context: Context, goals: List<ExamGoal>, mainId: Long) {
    val array = JSONArray()
    goals.forEach { goal ->
        array.put(JSONObject().apply {
            put("id", goal.id); put("title", goal.title); put("examDay", goal.examDay)
            put("createdDay", goal.createdDay); put("progress", goal.progress)
        })
    }
    context.getSharedPreferences(EXAM_PREFS, Context.MODE_PRIVATE).edit()
        .putString(EXAM_GOALS_KEY, array.toString()).putLong(EXAM_MAIN_GOAL_KEY, mainId).apply()
}

private fun loadTopics(context: Context): List<ExamTopic> = runCatching {
    val raw = context.getSharedPreferences(EXAM_PREFS, Context.MODE_PRIVATE).getString(EXAM_TOPICS_KEY, null)
        ?: return@runCatching emptyList()
    val array = JSONArray(raw)
    List(array.length()) { i ->
        val item = array.getJSONObject(i)
        ExamTopic(item.getString("title"), item.optBoolean("completed", false))
    }
}.getOrDefault(emptyList())

private fun saveTopics(context: Context, topics: List<ExamTopic>) {
    val array = JSONArray()
    topics.forEach { topic -> array.put(JSONObject().apply {
        put("title", topic.title); put("completed", topic.completed)
    }) }
    context.getSharedPreferences(EXAM_PREFS, Context.MODE_PRIVATE).edit().putString(EXAM_TOPICS_KEY, array.toString()).apply()
}

@Composable
fun ExamScreen() {
    val context = LocalContext.current
    val today = LocalDate.now()
    val accentColor = MaterialTheme.colorScheme.primary
    val todayEpoch = today.toEpochDay()
    val preferences = remember(context) { context.getSharedPreferences(EXAM_PREFS, Context.MODE_PRIVATE) }
    val goals = remember { mutableStateListOf<ExamGoal>().apply { addAll(loadGoals(context)) } }
    val topics = remember { mutableStateListOf<ExamTopic>().apply { addAll(loadTopics(context)) } }
    var mainGoalId by remember { mutableLongStateOf(preferences.getLong(EXAM_MAIN_GOAL_KEY, goals.firstOrNull()?.id ?: -1L)) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showTopicDialog by remember { mutableStateOf(false) }
    var goalTitle by remember { mutableStateOf("") }
    var topicTitle by remember { mutableStateOf("") }
    var goalDate by remember { mutableStateOf<Long?>(null) }
    var showWeeks by remember { mutableStateOf(false) }
    val mainGoal = goals.firstOrNull { it.id == mainGoalId } ?: goals.firstOrNull()
    val daysLeft = mainGoal?.let { ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(it.examDay)) } ?: 0L

    fun persistGoals() { saveGoals(context, goals.toList(), mainGoalId) }
    fun chooseDate(initialDay: Long?, onSelected: (Long) -> Unit) {
        val initial = initialDay?.let { LocalDate.ofEpochDay(it) } ?: today
        DatePickerDialog(context, { _, year, month, day ->
            onSelected(LocalDate.of(year, month + 1, day).toEpochDay())
        }, initial.year, initial.monthValue - 1, initial.dayOfMonth).apply {
            datePicker.minDate = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.show()
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(25.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ГЛАВНЫЙ ЭКЗАМЕН", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (mainGoal == null) {
                    Text("Пока нет главной цели", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Добавь экзамен или учебную цель, чтобы следить за подготовкой.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = { goalTitle = ""; goalDate = null; showGoalDialog = true },
                        modifier = Modifier.fillMaxWidth()) { Text("Добавить первую цель") }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(mainGoal.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("Дата экзамена: " + LocalDate.ofEpochDay(mainGoal.examDay).format(examDateFormatter),
                                style = MaterialTheme.typography.bodyMedium)
                        }
                        val indicatorStrokeWidth = with(LocalDensity.current) { 10.dp.toPx() }
                        val indicatorTotalDays = maxOf(1L, ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(mainGoal.examDay)) + 1L)
                        val indicatorFraction = (daysLeft.toFloat() / indicatorTotalDays.toFloat()).coerceIn(0f, 1f)
                        Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.fillMaxWidth().height(60.dp).align(Alignment.TopCenter)) {
                                val stroke = Stroke(width = indicatorStrokeWidth, cap = StrokeCap.Round)
                                drawArc(color = accentColor.copy(alpha = 0.16f), startAngle = 180f, sweepAngle = -180f, useCenter = false, style = stroke)
                                drawArc(color = accentColor, startAngle = 180f, sweepAngle = -180f * indicatorFraction, useCenter = false, style = stroke)
                            }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.Center).padding(top = 12.dp)) {
                                Text(daysLeft.coerceAtLeast(0).toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text(if (showWeeks) "до экзамена" else "дней осталось", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showWeeks = false }, modifier = Modifier.weight(1f)) {
                            Text(if (!showWeeks) "✓ Только дни" else "Только дни", maxLines = 1)
                        }
                        OutlinedButton(onClick = { showWeeks = true }, modifier = Modifier.weight(1f)) {
                            Text(if (showWeeks) "✓ Недели + дни" else "Недели + дни", maxLines = 1)
                        }
                    }
                    if (showWeeks) {
                        val weeks = daysLeft.coerceAtLeast(0) / 7
                        val remainingDays = daysLeft.coerceAtLeast(0) % 7
                        Text(weeks.toString() + " нед. " + remainingDays + " дн. до экзамена",
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Подготовка: " + (mainGoal.progress * 100).toInt() + "%",
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Slider(value = mainGoal.progress, onValueChange = { value ->
                        val index = goals.indexOfFirst { it.id == mainGoal.id }
                        if (index >= 0) { goals[index] = goals[index].copy(progress = value); persistGoals() }
                    })
                }
            }
        }

        Button(onClick = { goalTitle = ""; goalDate = null; showGoalDialog = true },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Text("＋  Новая цель", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 5.dp))
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📚  Темы для экзамена", modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { topicTitle = ""; showTopicDialog = true }) { Text("＋ Добавить") }
                }
                if (topics.isEmpty()) {
                    Text("Добавляй темы и отмечай изученные, чтобы видеть прогресс.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                } else {
                    val completed = topics.count { it.completed }
                    Text("Изучено " + completed + " из " + topics.size + " · " + (completed * 100 / topics.size) + "%",
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    topics.forEachIndexed { index, topic ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = topic.completed, onCheckedChange = { checked ->
                                topics[index] = topics[index].copy(completed = checked)
                                saveTopics(context, topics.toList())
                            })
                            Text(topic.title, modifier = Modifier.weight(1f))
                            TextButton(onClick = { topics.removeAt(index); saveTopics(context, topics.toList()) }) {
                                Text("Убрать")
                            }
                        }
                    }
                }
            }
        }

        if (goals.isNotEmpty()) {
            Text("ТВОИ ЦЕЛИ", color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            goals.sortedByDescending { it.id == mainGoalId }.forEach { goal ->
                val remaining = ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(goal.examDay))
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(23.dp),
                    border = if (goal.id == mainGoalId) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)) else null,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(if (goal.id == mainGoalId) "★ ГЛАВНАЯ ЦЕЛЬ" else "ТВОЯ ЦЕЛЬ",
                                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(goal.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("Экзамен: " + LocalDate.ofEpochDay(goal.examDay).format(examDateFormatter),
                                    style = MaterialTheme.typography.bodySmall)
                                Text("Добавлена: " + LocalDate.ofEpochDay(goal.createdDay).format(examDateFormatter),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(remaining.coerceAtLeast(0).toString(), style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text("дней", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text("Прогресс · " + (goal.progress * 100).toInt() + "%",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        Slider(value = goal.progress, onValueChange = { value ->
                            val index = goals.indexOfFirst { it.id == goal.id }
                            if (index >= 0) { goals[index] = goals[index].copy(progress = value); persistGoals() }
                        })
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (goal.id != mainGoalId) {
                                OutlinedButton(onClick = { mainGoalId = goal.id; persistGoals() },
                                    modifier = Modifier.weight(1f)) { Text("Сделать главной") }
                            }
                            TextButton(onClick = { chooseDate(goal.examDay) { selected ->
                                val index = goals.indexOfFirst { it.id == goal.id }
                                if (index >= 0) { goals[index] = goals[index].copy(examDay = selected); persistGoals() }
                            } }) { Text("Дата") }
                            TextButton(onClick = {
                                goals.removeAll { it.id == goal.id }
                                if (mainGoalId == goal.id) mainGoalId = goals.firstOrNull()?.id ?: -1L
                                persistGoals()
                            }) { Text("Удалить") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }

    if (showGoalDialog) {
        AlertDialog(onDismissRequest = { showGoalDialog = false }, title = { Text("Новая цель") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = goalTitle, onValueChange = { goalTitle = it },
                        label = { Text("Название экзамена или цели") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                    OutlinedButton(onClick = { chooseDate(goalDate) { goalDate = it } }, modifier = Modifier.fillMaxWidth()) {
                        Text(goalDate?.let { LocalDate.ofEpochDay(it).format(examDateFormatter) } ?: "Выбрать дату экзамена")
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = goalTitle.isNotBlank() && goalDate != null, onClick = {
                    val newGoal = ExamGoal(System.currentTimeMillis(), goalTitle.trim(), goalDate!!, todayEpoch, 0f)
                    goals.add(newGoal)
                    if (mainGoalId == -1L) mainGoalId = newGoal.id
                    persistGoals()
                    showGoalDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showGoalDialog = false }) { Text("Отмена") } })
    }

    if (showTopicDialog) {
        AlertDialog(onDismissRequest = { showTopicDialog = false }, title = { Text("Добавить тему") },
            text = {
                OutlinedTextField(value = topicTitle, onValueChange = { topicTitle = it },
                    label = { Text("Название темы") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            },
            confirmButton = {
                TextButton(enabled = topicTitle.isNotBlank(), onClick = {
                    topics.add(ExamTopic(topicTitle.trim(), false))
                    saveTopics(context, topics.toList())
                    showTopicDialog = false
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { showTopicDialog = false }) { Text("Отмена") } })
    }
}
