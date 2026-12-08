package com.studywithlove.app.v2.presentation.exam

import android.app.DatePickerDialog
import androidx.room.withTransaction
import com.studywithlove.app.v2.data.database.ExamGoalEntity
import com.studywithlove.app.v2.data.database.ExamTopicEntity
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.StudyDatabase
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.util.Locale

private val examDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru"))

private data class ExamGoal(val id: Long, val title: String, val examDay: Long, val createdDay: Long, val progress: Float)
private data class ExamTopic(val title: String, val completed: Boolean)

private fun ExamGoalEntity.toExamGoal() = ExamGoal(id, title, examDay, createdDay, progress)
private fun ExamTopicEntity.toExamTopic() = ExamTopic(title, completed)
private fun ExamGoal.toEntity(mainGoalId: Long) =
    ExamGoalEntity(id, title, examDay, createdDay, progress.coerceIn(0f, 1f), id == mainGoalId)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExamScreen() {
    val context = LocalContext.current
    val today = LocalDate.now()
    val accentColor = MaterialTheme.colorScheme.primary
    val todayEpoch = today.toEpochDay()
    val database = remember(context) { StudyDatabase.get(context) }
    val migrator = remember(context) { LegacyDataStoreMigrator(context.applicationContext, database) }
    val scope = rememberCoroutineScope()
    val goals = remember { mutableStateListOf<ExamGoal>() }
    val topics = remember { mutableStateListOf<ExamTopic>() }
    var mainGoalId by remember { mutableLongStateOf(-1L) }
    LaunchedEffect(database) {
        migrator.migrateIfNeeded()
        launch {
            database.examGoalDao().observeAll().collect { rows ->
                goals.clear()
                goals.addAll(rows.map { it.toExamGoal() })
                mainGoalId = rows.firstOrNull { it.isMain }?.id ?: rows.firstOrNull()?.id ?: -1L
            }
        }
        launch {
            database.examTopicDao().observeAll().collect { rows ->
                topics.clear()
                topics.addAll(rows.map { it.toExamTopic() })
            }
        }
    }
    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoalId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteGoalId by remember { mutableStateOf<Long?>(null) }
    var showTopicDialog by remember { mutableStateOf(false) }
    var goalTitle by remember { mutableStateOf("") }
    var topicTitle by remember { mutableStateOf("") }
    var goalDate by remember { mutableStateOf<Long?>(null) }
    var showWeeks by remember { mutableStateOf(false) }
    val mainGoal = goals.firstOrNull { it.id == mainGoalId } ?: goals.firstOrNull()
    val daysLeft = mainGoal?.let { ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(it.examDay)) } ?: 0L

    fun persistGoals() {
        scope.launch {
            migrator.migrateIfNeeded()
            database.withTransaction {
                database.examGoalDao().clearAll()
                database.examGoalDao().insertAll(goals.map { it.toEntity(mainGoalId) })
            }
        }
    }
    fun persistTopics() {
        scope.launch {
            migrator.migrateIfNeeded()
            database.withTransaction {
                database.examTopicDao().clearAll()
                database.examTopicDao().insertAll(topics.map { ExamTopicEntity(title = it.title, completed = it.completed) })
            }
        }
    }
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
            shape = RoundedCornerShape(21.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ГЛАВНЫЙ ЭКЗАМЕН", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (mainGoal == null) {
                    Text("Пока нет главной цели", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Добавь экзамен или учебную цель, чтобы следить за подготовкой.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = { editingGoalId = null; goalTitle = ""; goalDate = null; showGoalDialog = true },
                        modifier = Modifier.fillMaxWidth()) { Text("Добавить первую цель") }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(mainGoal.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Дата экзамена: " + LocalDate.ofEpochDay(mainGoal.examDay).format(examDateFormatter),
                                style = MaterialTheme.typography.bodyMedium)
                        }
                        val indicatorStrokeWidth = with(LocalDensity.current) { 8.dp.toPx() }
                        val createdDate = LocalDate.ofEpochDay(mainGoal.createdDay)
                        val examDate = LocalDate.ofEpochDay(mainGoal.examDay)
                        val indicatorTotalDays = maxOf(1L, ChronoUnit.DAYS.between(createdDate, examDate) + 1L)
                        val elapsedSinceAdded = ChronoUnit.DAYS.between(createdDate, today).coerceAtLeast(0L)
                        val indicatorFraction = (elapsedSinceAdded.toFloat() / indicatorTotalDays.toFloat()).coerceIn(0f, 1f)
                        val animatedIndicator by animateFloatAsState(
                            targetValue = indicatorFraction,
                            animationSpec = tween(650),
                            label = "exam-countdown-progress"
                        )
                        val displayedCount = if (showWeeks) daysLeft.coerceAtLeast(0) / 7 else daysLeft.coerceAtLeast(0)
                        Box(Modifier.size(width = 104.dp, height = 76.dp), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.fillMaxSize()) {
                                val inset = indicatorStrokeWidth / 2f + 2.dp.toPx()
                                val arcSize = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2)
                                val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                                val stroke = Stroke(width = indicatorStrokeWidth, cap = StrokeCap.Round)
                                drawArc(
                                    color = accentColor.copy(alpha = 0.16f),
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = stroke
                                )
                                drawArc(
                                    color = accentColor,
                                    startAngle = 180f,
                                    sweepAngle = 180f * animatedIndicator,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = stroke
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.align(Alignment.Center).padding(top = 9.dp)
                            ) {
                                Text(displayedCount.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                Text(if (showWeeks) "недель" else "дней", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    val segmentOffset by animateDpAsState(
                        targetValue = if (showWeeks) 71.dp else 0.dp,
                        label = "exam-countdown-segment"
                    )
                    Box(
                        modifier = Modifier.width(142.dp).height(26.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Surface(
                            modifier = Modifier.width(71.dp).fillMaxHeight().offset(x = segmentOffset),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {}
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            val daysTint by animateColorAsState(
                                if (!showWeeks) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                label = "days-segment-tint"
                            )
                            val weeksTint by animateColorAsState(
                                if (showWeeks) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                label = "weeks-segment-tint"
                            )
                            Text(
                                "Дни",
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                                     .clickable { showWeeks = false }.padding(vertical = 5.dp),
                                color = daysTint, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Text(
                                "Недели",
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                                     .clickable { showWeeks = true }.padding(vertical = 5.dp),
                                color = weeksTint, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (showWeeks) "${daysLeft.coerceAtLeast(0) % 7} дн. дополнительно" else "до даты экзамена",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)) {
                            Text(
                                "Подготовка ${(mainGoal.progress * 100).toInt()}%",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Button(onClick = { goalTitle = ""; goalDate = null; showGoalDialog = true },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Text("＋  Новая цель", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 5.dp))
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📚  Темы для экзамена", modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { topicTitle = ""; showTopicDialog = true }) { Text("＋ Добавить", fontSize = 12.sp) }
                }
                if (topics.isEmpty()) {
                    Text("Добавляй темы и отмечай изученные, чтобы видеть прогресс.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                } else {
                    val completed = topics.count { it.completed }
                    Text("Изучено " + completed + " из " + topics.size + " · " + (completed * 100 / topics.size) + "%",
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    topics.forEachIndexed { index, topic ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(modifier = Modifier.size(40.dp), checked = topic.completed, onCheckedChange = { checked ->
                                topics[index] = topics[index].copy(completed = checked)
                                persistTopics()
                            })
                            Text(topic.title, modifier = Modifier.weight(1f).padding(start = 4.dp, end = 6.dp),
                                style = MaterialTheme.typography.bodyMedium, lineHeight = 19.sp)
                            TextButton(onClick = { topics.removeAt(index); persistTopics() }, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) { Text("Убрать", fontSize = 11.sp) }
                        }
                    }
                }
            }
        }

        if (goals.isNotEmpty()) {
            Text("ТВОИ ЦЕЛИ", color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            goals.forEach { goal ->
                val remaining = ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(goal.examDay))
                val isMain = goal.id == mainGoalId
                val goalInteraction = remember(goal.id) { MutableInteractionSource() }
                val goalPressed by goalInteraction.collectIsPressedAsState()
                val goalScale by animateFloatAsState(
                    targetValue = if (goalPressed) 0.985f else 1f,
                    animationSpec = tween(140),
                    label = "exam-goal-press"
                )
                Card(
                    modifier = Modifier.fillMaxWidth().scale(goalScale).animateContentSize()
                        .combinedClickable(
                            interactionSource = goalInteraction,
                            indication = null,
                            onClick = {},
                            onLongClick = { pendingDeleteGoalId = goal.id }
                        ),
                    shape = RoundedCornerShape(18.dp),
                    border = if (isMain) BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary) else
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isMain) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(Modifier.padding(horizontal = 13.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    if (isMain) "★ ГЛАВНЫЙ ЭКЗАМЕН" else "ЦЕЛЬ",
                                    color = if (isMain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Экзамен: " + LocalDate.ofEpochDay(goal.examDay).format(examDateFormatter),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Добавлено: " + LocalDate.ofEpochDay(goal.createdDay).format(examDateFormatter) +
                                        " · подготовка " + ChronoUnit.DAYS.between(LocalDate.ofEpochDay(goal.createdDay), today).coerceAtLeast(0L) + " дн.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    remaining.coerceAtLeast(0).toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (isMain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("дней", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                editingGoalId = goal.id
                                goalTitle = goal.title
                                goalDate = goal.examDay
                                showGoalDialog = true
                            }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Изменить экзамен", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { mainGoalId = goal.id; persistGoals() }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Star, contentDescription = if (isMain) "Главный экзамен" else "Сделать главным",
                                    tint = if (isMain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f), modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { pendingDeleteGoalId = goal.id }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Удалить экзамен", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f), modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }

    if (showGoalDialog) {
        AlertDialog(
            onDismissRequest = { showGoalDialog = false; editingGoalId = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp,
            title = { Text(if (editingGoalId == null) "Новая цель" else "Редактировать цель", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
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
                    val editingId = editingGoalId
                    if (editingId == null) {
                        val newGoal = ExamGoal(System.currentTimeMillis(), goalTitle.trim(), goalDate!!, todayEpoch, 0f)
                        goals.add(newGoal)
                        if (mainGoalId == -1L) mainGoalId = newGoal.id
                    } else {
                        val index = goals.indexOfFirst { it.id == editingId }
                        if (index >= 0) goals[index] = goals[index].copy(title = goalTitle.trim(), examDay = goalDate!!)
                    }
                    persistGoals()
                    showGoalDialog = false
                    editingGoalId = null
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showGoalDialog = false }) { Text("Отмена") } })
    }

    pendingDeleteGoalId?.let { goalId ->
        val deletingGoal = goals.firstOrNull { it.id == goalId }
        if (deletingGoal != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteGoalId = null },
                title = { Text("Удалить цель?") },
                text = { Text("«${deletingGoal.title}» будет удалена. Это действие нельзя отменить.") },
                confirmButton = {
                    TextButton(onClick = {
                        goals.removeAll { it.id == goalId }
                        if (mainGoalId == goalId) mainGoalId = goals.firstOrNull()?.id ?: -1L
                        persistGoals()
                        pendingDeleteGoalId = null
                    }) { Text("Удалить") }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteGoalId = null }) { Text("Отмена") }
                }
            )
        } else pendingDeleteGoalId = null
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
                    persistTopics()
                    showTopicDialog = false
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { showTopicDialog = false }) { Text("Отмена") } })
    }
}
