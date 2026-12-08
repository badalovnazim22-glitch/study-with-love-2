package com.studywithlove.app.v2.presentation.study

import android.content.Context
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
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
import kotlinx.coroutines.delay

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
    var isCreatingLesson by rememberSaveable { mutableStateOf(false) }
    var selectedLessonId by rememberSaveable { mutableStateOf<Long?>(null) }
    var newTopicTitle by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val deletingIds = remember { mutableStateListOf<Long>() }
    val selectedLesson = lessons.firstOrNull { it.id == selectedLessonId }

    BackHandler(enabled = isCreatingLesson || selectedLessonId != null) {
        if (isCreatingLesson) isCreatingLesson = false else selectedLessonId = null
    }
    LaunchedEffect(lessons) {
        deletingIds.removeAll { id -> lessons.none { it.id == id } }
    }

    fun save(items: List<LessonItem>) {
        scope.launch {
            migrator.migrateIfNeeded()
            database.withTransaction {
                database.studyLessonDao().clearAll()
                database.studyLessonDao().insertAll(items.map { it.toStudyLessonEntity() })
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        when {
            isCreatingLesson -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { isCreatingLesson = false }) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                    Text("Новый урок", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Создай собственный урок", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = newLessonTitle,
                            onValueChange = { newLessonTitle = it },
                            label = { Text("Название урока") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        )
                        Button(
                            onClick = {
                                val title = newLessonTitle.trim()
                                if (title.isNotEmpty() && lessons.none { it.title.equals(title, ignoreCase = true) }) {
                                    save(lessons + LessonItem(System.currentTimeMillis(), title, emptyList()))
                                    newLessonTitle = ""
                                    isCreatingLesson = false
                                }
                            },
                            enabled = newLessonTitle.isNotBlank() && lessons.none { it.title.equals(newLessonTitle.trim(), ignoreCase = true) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) { Text("Создать урок") }
                    }
                }
            }

            selectedLesson != null -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedLessonId = null; newTopicTitle = "" }) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад к урокам")
                    }
                    Column(Modifier.weight(1f)) {
                        Text(selectedLesson.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Материалы и темы урока", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Мои темы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (selectedLesson.topics.isEmpty()) {
                            Text("Пока нет тем. Добавь первую ниже.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        } else {
                            selectedLesson.topics.forEachIndexed { index, topic ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${index + 1}.", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Text(topic, modifier = Modifier.weight(1f).padding(start = 8.dp))
                                    IconButton(onClick = {
                                        save(lessons.map { item ->
                                            if (item.id == selectedLesson.id) item.copy(topics = item.topics.filterIndexed { i, _ -> i != index }) else item
                                        })
                                    }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить тему", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
                        Text("Добавить свою тему", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = newTopicTitle,
                            onValueChange = { newTopicTitle = it },
                            label = { Text("Название темы") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        )
                        Button(
                            onClick = {
                                val topic = newTopicTitle.trim()
                                if (topic.isNotEmpty()) {
                                    save(lessons.map { item ->
                                        if (item.id == selectedLesson.id) item.copy(topics = item.topics + topic) else item
                                    })
                                    newTopicTitle = ""
                                }
                            },
                            enabled = newTopicTitle.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) { Icon(Icons.Rounded.Add, contentDescription = null); Spacer(Modifier.size(6.dp)); Text("Добавить тему") }
                    }
                }
            }

            else -> {
                val mathLesson = lessons.firstOrNull { it.title.equals("Математика", ignoreCase = true) }
                if (mathLesson == null) {
                    MathLessonCard(onClick = {
                        save(listOf(LessonItem(System.currentTimeMillis(), "Математика", emptyList())) + lessons)
                    }, onLongClick = { })
                } else {
                    AnimatedVisibility(
                        visible = mathLesson.id !in deletingIds,
                        exit = fadeOut(tween(220)) + shrinkVertically(tween(220))
                    ) {
                        MathLessonCard(
                            topicCount = mathLesson.topics.size,
                            onClick = { selectedLessonId = mathLesson.id },
                            onLongClick = { pendingDeleteId = mathLesson.id }
                        )
                    }
                }
                val customLessons = lessons.filterNot { it.title.equals("Математика", ignoreCase = true) }
                customLessons.forEachIndexed { index, lesson ->
                    if (index == customLessons.lastIndex) {
                        AddLessonButton { newLessonTitle = ""; isCreatingLesson = true }
                    }
                    AnimatedVisibility(
                        visible = lesson.id !in deletingIds,
                        exit = fadeOut(tween(220)) + shrinkVertically(tween(220))
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth().animateContentSize().combinedClickable(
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
                    }
                }
                if (customLessons.isEmpty()) {
                    AddLessonButton { newLessonTitle = ""; isCreatingLesson = true }
                }
            }
        }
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
                        pendingDeleteId = null
                        deletingIds.add(id)
                        scope.launch {
                            delay(240)
                            save(lessons.filterNot { it.id == id })
                        }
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
    val palette = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(
                palette.primary.copy(alpha = 0.94f),
                palette.primary.copy(alpha = 0.76f),
                palette.secondary.copy(alpha = 0.88f)
            )))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 18.dp, vertical = 17.dp)
    ) {
        Text("π      ∑          √", modifier = Modifier.align(Alignment.TopEnd), color = Color.White.copy(alpha = 0.22f), fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("x² + y² = z²", modifier = Modifier.align(Alignment.BottomEnd), color = Color.White.copy(alpha = 0.25f), fontSize = 20.sp)
        Text("∫  a² − b²      3.14", modifier = Modifier.align(Alignment.CenterEnd), color = Color.White.copy(alpha = 0.14f), fontSize = 15.sp)
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("ТВОЙ ПРЕДМЕТ", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("Математика", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("$topicCount тем · Нажми, чтобы открыть", color = Color.White.copy(alpha = 0.84f), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AddLessonButton(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)) {
        Text("＋ Добавить урок")
    }
}
