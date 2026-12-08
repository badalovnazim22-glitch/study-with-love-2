package com.studywithlove.app.v2.presentation.study

import android.content.Context
import android.util.Base64
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.withTransaction
import org.json.JSONArray
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.database.StudyLessonEntity
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal val Context.lessonsDataStore by preferencesDataStore(name = "study_lessons")
private val lessonsKey = stringPreferencesKey("lessons_v1")

private data class LessonItem(val id: Long, val title: String, val topics: List<String>)

private fun encodeLessons(items: List<LessonItem>): String = items.joinToString("\n") { item ->
    val title = Base64.encodeToString(item.title.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    val topics = item.topics.joinToString(",") {
        Base64.encodeToString(it.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }
    "${item.id}|$title|$topics"
}

private fun decodeLessons(raw: String?): List<LessonItem> = raw.orEmpty().lineSequence().mapNotNull { line ->
    val parts = line.split("|")
    if (parts.size != 3) return@mapNotNull null
    val id = parts[0].toLongOrNull() ?: return@mapNotNull null
    val title = runCatching {
        String(Base64.decode(parts[1], Base64.NO_WRAP), Charsets.UTF_8)
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
    val topics = parts[2].split(",").filter { it.isNotBlank() }.mapNotNull { encoded ->
        runCatching { String(Base64.decode(encoded, Base64.NO_WRAP), Charsets.UTF_8) }.getOrNull()
    }
    LessonItem(id, title, topics)
}.toList()


private fun StudyLessonEntity.toLessonItem(): LessonItem {
    val array = runCatching { JSONArray(topicsJson) }.getOrDefault(JSONArray())
    val topics = (0 until array.length()).mapNotNull { index ->
        runCatching { array.getString(index) }.getOrNull()
    }
    return LessonItem(id, title, topics)
}

private fun LessonItem.toStudyLessonEntity(): StudyLessonEntity =
    StudyLessonEntity(id, title, JSONArray().apply { topics.forEach { put(it) } }.toString())

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LessonsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database = remember(context) { StudyDatabase.get(context) }
    val migrator = remember(context) { LegacyDataStoreMigrator(context.applicationContext, database) }
    val lessonsFlow = remember(database) {
        database.studyLessonDao().observeAll().map { rows -> rows.map { it.toLessonItem() } }
    }
    val lessons by lessonsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    LaunchedEffect(migrator) { migrator.migrateIfNeeded() }
    var newLessonTitle by rememberSaveable { mutableStateOf("") }
    var showAddLesson by rememberSaveable { mutableStateOf(false) }
    var selectedLessonId by rememberSaveable { mutableStateOf<Long?>(null) }
    var newTopicTitle by rememberSaveable { mutableStateOf("") }
    var showAddTopic by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }

    fun save(items: List<LessonItem>) {
        scope.launch {
            migrator.migrateIfNeeded()
            database.withTransaction {
                database.studyLessonDao().clearAll()
                database.studyLessonDao().insertAll(items.map { it.toStudyLessonEntity() })
            }
        }
    }

    val selectedLesson = lessons.firstOrNull { it.id == selectedLessonId }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val mathLesson = lessons.firstOrNull { it.title.equals("Математика", ignoreCase = true) }
        if (mathLesson == null) {
            MathLessonCard(onClick = {
                save(listOf(LessonItem(System.currentTimeMillis(), "Математика", emptyList())) + lessons)
            }, onLongClick = { })
            AddLessonButton { showAddLesson = true }
        } else {
            MathLessonCard(
                topicCount = mathLesson.topics.size,
                onClick = { selectedLessonId = mathLesson.id },
                onLongClick = { pendingDeleteId = mathLesson.id }
            )
            AddLessonButton { showAddLesson = true }
        }
        lessons.filterNot { it.title.equals("Математика", ignoreCase = true) }.forEach { lesson ->
            Card(
                modifier = Modifier.fillMaxWidth().combinedClickable(
                    onClick = { selectedLessonId = lesson.id },
                    onLongClick = { pendingDeleteId = lesson.id }
                ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(horizontal = 17.dp, vertical = 15.dp)) {
                    Text(lesson.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (lesson.topics.isEmpty()) "Тем пока нет" else "Тем: ${lesson.topics.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AddLessonButton { showAddLesson = true }
        }
    }

    if (showAddLesson) {
        AlertDialog(
            onDismissRequest = { showAddLesson = false },
            title = { Text("Новый урок") },
            text = {
                OutlinedTextField(
                    value = newLessonTitle,
                    onValueChange = { newLessonTitle = it },
                    label = { Text("Название урока") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val title = newLessonTitle.trim()
                    if (title.isNotEmpty()) {
                        if (title.equals("Математика", ignoreCase = true) && lessons.any { it.title.equals("Математика", true) }) {
                            newLessonTitle = ""
                            showAddLesson = false
                        } else {
                            save(lessons + LessonItem(System.currentTimeMillis(), title, emptyList()))
                            newLessonTitle = ""
                            showAddLesson = false
                        }
                    }
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { showAddLesson = false }) { Text("Отмена") } }
        )
    }

    if (selectedLesson != null) {
        AlertDialog(
            onDismissRequest = { selectedLessonId = null },
            title = { Text(selectedLesson.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedLesson.topics.isEmpty()) {
                        Text("Темы ещё не добавлены", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        selectedLesson.topics.forEachIndexed { index, topic ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${index + 1}.", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(topic, modifier = Modifier.weight(1f).padding(start = 8.dp))
                                TextButton(onClick = {
                                    save(lessons.map { if (it.id == selectedLesson.id) it.copy(topics = it.topics - topic) else it })
                                }) { Text("Убрать") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedLessonId = null }) { Text("Готово") }
            },
            dismissButton = {
                TextButton(onClick = { newTopicTitle = ""; showAddTopic = true }) { Text("＋ Добавить тему") }
            }
        )
    }

    if (showAddTopic && selectedLesson != null) {
        AlertDialog(
            onDismissRequest = { showAddTopic = false },
            title = { Text("Новая тема") },
            text = {
                OutlinedTextField(
                    value = newTopicTitle,
                    onValueChange = { newTopicTitle = it },
                    label = { Text("Название темы") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val topic = newTopicTitle.trim()
                    if (topic.isNotEmpty()) {
                        save(lessons.map { if (it.id == selectedLesson.id) it.copy(topics = it.topics + topic) else it })
                        newTopicTitle = ""
                        showAddTopic = false
                    }
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { showAddTopic = false }) { Text("Отмена") } }
        )
    }

    pendingDeleteId?.let { id ->
        val target = lessons.firstOrNull { it.id == id }
        if (target != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteId = null },
                title = { Text("Удалить урок?") },
                text = { Text("Урок «${target.title}» и его список тем будут удалены.") },
                confirmButton = {
                    TextButton(onClick = {
                        save(lessons.filterNot { it.id == id })
                        if (selectedLessonId == id) selectedLessonId = null
                        pendingDeleteId = null
                    }) { Text("Удалить") }
                },
                dismissButton = { TextButton(onClick = { pendingDeleteId = null }) { Text("Отмена") } }
            )
        } else pendingDeleteId = null
    }
}

@Composable
private fun MathLessonCard(
    topicCount: Int = 0,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF17163C), Color(0xFF29245C), Color(0xFF171A36))))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(18.dp)
    ) {
        Text("π      ∑          √", modifier = Modifier.align(Alignment.TopEnd), color = Color(0xFFB6A4FF).copy(alpha = 0.24f), fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("x² + y² = z²", modifier = Modifier.align(Alignment.BottomEnd), color = Color(0xFFB6A4FF).copy(alpha = 0.28f), fontSize = 20.sp)
        Text("∫  a² − b²      3.14", modifier = Modifier.align(Alignment.CenterEnd), color = Color.White.copy(alpha = 0.13f), fontSize = 15.sp)
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("МАТЕМАТИКА", color = Color(0xFFD5CCFF), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text("Математика", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Тем: $topicCount", color = Color.White.copy(alpha = 0.76f), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AddLessonButton(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)) {
        Text("＋ Добавить урок")
    }
}
