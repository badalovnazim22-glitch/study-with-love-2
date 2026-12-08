package com.studywithlove.app.v2.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.studywithlove.app.v2.presentation.navigation.LocalBottomBarPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlannerScreen() {
    val plannerViewModel: PlannerViewModel = viewModel()
    val tasks by plannerViewModel.tasks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val database = remember(context) { StudyDatabase.get(context) }
    val migrator = remember(context) { LegacyDataStoreMigrator(context.applicationContext, database) }
    val lessonsFlow = remember(database) { database.studyLessonDao().observeAll() }
    val lessons by lessonsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    LaunchedEffect(migrator) { migrator.migrateIfNeeded() }
    var selectedLessonId by rememberSaveable { mutableStateOf<Long?>(null) }
    var lessonMenuExpanded by remember { mutableStateOf(false) }
    var newTask by rememberSaveable { mutableStateOf("") }
    var dueDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val completedCount = tasks.count { it.isCompleted }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val dateFormatter = remember { SimpleDateFormat("d MMM yyyy", Locale("ru")) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = LocalBottomBarPadding.current + 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
                    Text(
                        "МОИ УРОКИ",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                if (editingTaskId == null) "Список уроков" else "Редактирование урока",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Изучено: $completedCount из ${tasks.size}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedTextField(
                                value = newTask,
                                onValueChange = { newTask = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Название урока") },
                                placeholder = { Text("Например, основы английской грамматики") }
                            )
                            OutlinedButton(onClick = { lessonMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(lessons.firstOrNull { it.id == selectedLessonId }?.title ?: "Выбрать предмет / урок")
                            }
                            DropdownMenu(expanded = lessonMenuExpanded, onDismissRequest = { lessonMenuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Без привязки к уроку") }, onClick = { selectedLessonId = null; lessonMenuExpanded = false })
                                lessons.forEach { lesson -> DropdownMenuItem(text = { Text(lesson.title) }, onClick = { selectedLessonId = lesson.id; lessonMenuExpanded = false }) }
                            }
                            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(dueDateMillis?.let { "Срок: ${dateFormatter.format(Date(it))}" } ?: "Добавить дату урока")
                            }
                            if (dueDateMillis != null) {
                                TextButton(onClick = { dueDateMillis = null }, modifier = Modifier.align(Alignment.End)) {
                                    Text("Убрать дату")
                                }
                            }
                            Button(
                                onClick = {
                                    val value = newTask.trim()
                                    if (value.isNotEmpty()) {
                                        val currentEditId = editingTaskId
                                        if (currentEditId == null) plannerViewModel.addTask(value, dueDateMillis, lessons.firstOrNull { it.id == selectedLessonId }?.title ?: "Без предмета", selectedLessonId)
                                        else plannerViewModel.updateTask(currentEditId, value, dueDateMillis, lessons.firstOrNull { it.id == selectedLessonId }?.title ?: "Без предмета", selectedLessonId)
                                        newTask = ""
                                        dueDateMillis = null
                                        selectedLessonId = null
                                        editingTaskId = null
                                    }
                                },
                                enabled = newTask.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (editingTaskId == null) "Добавить урок" else "Сохранить изменения")
                            }
                            if (editingTaskId != null) {
                                TextButton(onClick = {
                                    newTask = ""
                                    dueDateMillis = null
                                    editingTaskId = null
                                }, modifier = Modifier.align(Alignment.End)) {
                                    Text("Отменить редактирование")
                                }
                            }
                        }
                    }
        }

        if (tasks.isEmpty()) {
            item {             Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                "Пока уроков нет. Добавь первый урок, который хочешь изучить.",
                                modifier = Modifier.padding(18.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } }
        } else {
            item {             Text("МОИ УРОКИ", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(items = tasks, key = { it.id }) { task ->
            Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = task.isCompleted,
                                onCheckedChange = { plannerViewModel.setCompleted(task.id, it) }
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text("Предмет: ${task.subject}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                task.dueAtEpochMillis?.let {
                                    Text(
                                        "Срок: ${dateFormatter.format(Date(it))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(onClick = {
                                editingTaskId = task.id
                                newTask = task.title
                                dueDateMillis = task.dueAtEpochMillis
                                selectedLessonId = task.lessonId
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Редактировать урок")
                            }
                            IconButton(onClick = {
                                plannerViewModel.deleteTask(task.id) { deleted ->
                                    if (deleted != null) {
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = "Урок удалён",
                                                actionLabel = "Отменить",
                                                withDismissAction = true
                                            )
                                            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                                plannerViewModel.restoreTask(deleted)
                                            }
                                        }
                                    }
                                }
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить урок",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
            }
        }
        item { SnackbarHost(hostState = snackbarHostState) }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueDateMillis = datePickerState.selectedDateMillis
                    showDatePicker = false
                }) { Text("Готово") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Отмена") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
