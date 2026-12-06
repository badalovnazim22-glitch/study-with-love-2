package com.studywithlove.app.v2.presentation.atmosphere

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private data class AmbientPreset(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val urls: List<String>,
    val colors: List<Color>
)

private val ambientPresets = listOf(
    AmbientPreset(
        "Мягкий шум", "Спокойный звуковой фон", "〰️",
        listOf("https://sfxmint.com/dl/white-noise-04.mp3"),
        listOf(Color(0xFF536C9C), Color(0xFF829CC4), Color(0xFFB6C9DF))
    ),
    AmbientPreset(
        "Дождь", "Настоящая запись дождя", "🌧️",
        listOf("https://commons.wikimedia.org/wiki/Special:Redirect/file/Rain.ogg"),
        listOf(Color(0xFF27445F), Color(0xFF527D9B), Color(0xFF8CAFC0))
    ),
    AmbientPreset(
        "Глубокий шум", "Мягкий низкий фон", "〰️",
        listOf("https://sfxmint.com/dl/night-ambience-01.mp3"),
        listOf(Color(0xFF26334A), Color(0xFF455A78), Color(0xFF71849D))
    ),
    AmbientPreset(
        "Кофейня и лес", "Уют кафе и звуки лесных птиц", "☕",
        listOf(
            "https://commons.wikimedia.org/wiki/Special:Redirect/file/Cafe_ambiance.ogg",
            "https://commons.wikimedia.org/wiki/Special:Redirect/file/Birds_forest.ogg"
        ),
        listOf(Color(0xFF53604F), Color(0xFF8B806C), Color(0xFFC5AD91))
    )
)

@Composable
fun AtmosphereScreen() {
    var selectedPreset by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var players by remember { mutableStateOf<List<MediaPlayer>>(emptyList()) }
    var playbackError by remember { mutableStateOf(false) }

    fun releasePlayers() {
        players.forEach { player ->
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
        players = emptyList()
    }

    DisposableEffect(Unit) {
        onDispose { releasePlayers() }
    }

    LaunchedEffect(playing, selectedPreset) {
        releasePlayers()
        playbackError = false
        if (playing) {
            val created = mutableListOf<MediaPlayer>()
            try {
                ambientPresets[selectedPreset].urls.forEach { url ->
                    val player = MediaPlayer()
                    created.add(player)
                    player.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    player.setDataSource(url)
                    player.isLooping = true
                    player.setOnErrorListener { _, _, _ ->
                        playbackError = true
                        true
                    }
                    player.prepareAsync()
                    player.setOnPreparedListener { media ->
                        media.setVolume(if (created.size > 1) 0.55f else 0.82f, if (created.size > 1) 0.55f else 0.82f)
                        media.start()
                    }
                }
                players = created
            } catch (_: Exception) {
                created.forEach { runCatching { it.release() } }
                players = emptyList()
                playbackError = true
                playing = false
            }
        }
    }

    val transition = rememberInfiniteTransition(label = "atmosphere-visuals")
    val motion by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "motion"
    )
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "wave"
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(25.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth()
                    .height(210.dp)
                    .background(Brush.linearGradient(ambientPresets[selectedPreset].colors))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    when (selectedPreset) {
                        0 -> {
                            for (i in 0 until 34) {
                                val x = (i * 83f + sin(wave + i) * 24f) % size.width
                                val y = (i * 47f + motion * size.height) % size.height
                                drawCircle(Color.White.copy(alpha = 0.12f + (i % 3) * 0.04f),
                                    radius = 3f + (i % 4) * 2f, center = Offset(x, y))
                            }
                        }
                        1 -> {
                            for (i in 0 until 64) {
                                val x = (i * 71f) % size.width
                                val y = (i * 97f + motion * size.height * 1.7f) % size.height
                                drawLine(Color.White.copy(alpha = 0.38f),
                                    Offset(x, y), Offset(x - 7f, y + 24f), strokeWidth = 2.2f)
                            }
                            for (i in 0 until 7) {
                                val x = (i * 131f + 30f) % size.width
                                val y = (i * 67f + motion * size.height) % size.height
                                drawCircle(Color.White.copy(alpha = 0.28f), 5f, Offset(x, y))
                                drawCircle(Color.White.copy(alpha = 0.12f), 10f, Offset(x, y))
                            }
                        }
                        2 -> {
                            for (i in 0 until 5) {
                                val path = Path()
                                val centerY = size.height * (0.24f + i * 0.14f)
                                for (step in 0..64) {
                                    val x = size.width * step / 64f
                                    val y = centerY + sin(step / 64f * 2f * PI.toFloat() * 1.8f + wave + i * 0.75f) * (9f + i * 2.5f)
                                    if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(path, Color.White.copy(alpha = 0.34f - i * 0.035f),
                                    style = Stroke(width = 2.4f))
                            }
                        }
                        else -> {
                            // Floating leaves and rising coffee steam.
                            for (i in 0 until 18) {
                                val x = (i * 79f + sin(wave * 0.7f + i) * 28f + motion * 22f) % size.width
                                val y = (i * 53f + motion * size.height * (if (i % 2 == 0) 0.7f else -0.45f) + size.height) % size.height
                                drawOval(Color(0xFFDCE8C2).copy(alpha = 0.48f),
                                    topLeft = Offset(x, y), size = androidx.compose.ui.geometry.Size(12f, 6f))
                            }
                            for (i in 0 until 3) {
                                val path = Path()
                                for (step in 0..24) {
                                    val t = step / 24f
                                    val x = size.width * (0.72f + i * 0.07f) + sin(t * 5f + wave + i) * 5f
                                    val y = size.height * (0.68f - t * 0.42f - motion * 0.08f)
                                    if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(path, Color.White.copy(alpha = 0.55f),
                                    style = Stroke(width = 2.2f))
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text("Создай свою атмосферу", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Звуки для спокойной и комфортной учёбы.",
                        style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                    Text(ambientPresets[selectedPreset].emoji, style = MaterialTheme.typography.headlineMedium)
                    Text(ambientPresets[selectedPreset].title, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text(
                        when {
                            playbackError -> "Не удалось загрузить звук. Проверь подключение к интернету."
                            playing -> "Звучит сейчас"
                            else -> "Нажми на карточку режима ниже"
                        },
                        style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        Text("ЗВУКОВЫЕ РЕЖИМЫ", style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

        ambientPresets.forEachIndexed { index, preset ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable {
                    if (selectedPreset == index && playing) {
                        playing = false
                    } else {
                        selectedPreset = index
                        playing = true
                    }
                },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedPreset == index)
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                    else MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(preset.emoji, style = MaterialTheme.typography.headlineSmall)
                    Column(
                        modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(preset.title, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text(preset.subtitle, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selectedPreset == index) {
                        Text(if (playing) "Играет" else "Выбрано",
                            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
