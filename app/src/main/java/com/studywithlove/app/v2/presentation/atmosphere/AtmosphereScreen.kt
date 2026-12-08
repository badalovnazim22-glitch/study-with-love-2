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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
    AmbientPreset("Мягкий шум", "Спокойный звуковой фон", "〰️",
        listOf("https://sfxmint.com/dl/white-noise-04.mp3"),
        listOf(Color(0xFF536C9C), Color(0xFF829CC4), Color(0xFFB6C9DF))),
    AmbientPreset("Дождь", "Настоящая запись дождя", "🌧️",
        listOf("https://commons.wikimedia.org/wiki/Special:Redirect/file/Rain.ogg"),
        listOf(Color(0xFF27445F), Color(0xFF527D9B), Color(0xFF8CAFC0))),
    AmbientPreset("Глубокий шум", "Мягкий низкий фон", "〰️",
        listOf("https://sfxmint.com/dl/night-ambience-01.mp3"),
        listOf(Color(0xFF26334A), Color(0xFF455A78), Color(0xFF71849D))),
    AmbientPreset("Кофейня", "Тёплый шум уютного кафе", "☕",
        listOf("https://commons.wikimedia.org/wiki/Special:Redirect/file/Cafe_ambiance.ogg"),
        listOf(Color(0xFF76533F), Color(0xFFAA8061), Color(0xFFD0AD88))),
    AmbientPreset("Лес", "Пение птиц и звуки природы", "🌲",
        listOf("https://commons.wikimedia.org/wiki/Special:Redirect/file/Birds_forest.ogg"),
        listOf(Color(0xFF294F43), Color(0xFF56816A), Color(0xFFA0B98A)))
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
                    player.setOnPreparedListener { media ->
                        media.setVolume(0.82f, 0.82f)
                        media.start()
                    }
                    player.prepareAsync()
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
    // Keep the artwork still while sound is paused; resume motion only during playback.
    val motionState = if (playing) transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "motion"
    ) else remember { mutableFloatStateOf(0f) }
    val waveState = if (playing) transition.animateFloat(
        initialValue = 0f, targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(6200, easing = LinearEasing), RepeatMode.Restart),
        label = "wave"
    ) else remember { mutableFloatStateOf(0f) }
    val pulseState = if (playing) transition.animateFloat(
        initialValue = 0.72f, targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse),
        label = "pulse"
    ) else remember { mutableFloatStateOf(0.72f) }
    val motion by motionState
    val wave by waveState
    val pulse by pulseState

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(25.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth()
                    .height(175.dp)
                    .background(Brush.linearGradient(ambientPresets[selectedPreset].colors))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    when (selectedPreset) {
                        0 -> {
                            for (i in 0 until 42) {
                                val x = (i * 73f + sin(wave * 0.8f + i * 0.6f) * 30f + size.width) % size.width
                                val y = (i * 41f + motion * size.height * 1.5f) % size.height
                                val radius = (2.5f + (i % 5) * 1.8f) * pulse
                                drawCircle(Color.White.copy(alpha = 0.10f + (i % 4) * 0.035f), radius, Offset(x, y))
                            }
                            for (i in 0 until 4) {
                                val y = size.height * (0.25f + i * 0.17f)
                                val path = Path()
                                for (step in 0..48) {
                                    val x = size.width * step / 48f
                                    val py = y + sin(step * 0.13f + wave + i) * 5f
                                    if (step == 0) path.moveTo(x, py) else path.lineTo(x, py)
                                }
                                drawPath(path, Color.White.copy(alpha = 0.15f), style = Stroke(1.5f))
                            }
                        }
                        1 -> {
                            // Dense rain with varied speed, direction and length.
                            for (i in 0 until 92) {
                                val speed = 1.1f + (i % 5) * 0.23f
                                val x = (i * 47f + sin(wave * 0.45f + i) * 10f) % size.width
                                val y = (i * 61f + motion * size.height * speed) % (size.height + 36f) - 18f
                                val length = 13f + (i % 6) * 4f
                                drawLine(
                                    Color.White.copy(alpha = 0.22f + (i % 4) * 0.09f),
                                    Offset(x, y), Offset(x - 5f, y + length),
                                    strokeWidth = if (i % 4 == 0) 2.2f else 1.35f
                                )
                            }
                            // Expanding puddle ripples.
                            for (i in 0 until 8) {
                                val x = (i * 109f + 45f) % size.width
                                val phase = (motion * 1.7f + i * 0.19f) % 1f
                                val y = size.height * (0.28f + (i % 4) * 0.18f)
                                drawOval(
                                    Color.White.copy(alpha = (1f - phase) * 0.32f),
                                    topLeft = Offset(x - 5f - phase * 13f, y - phase * 3f),
                                    size = Size(10f + phase * 26f, 3f + phase * 6f),
                                    style = Stroke(width = 1.2f)
                                )
                            }
                        }
                        2 -> {
                            for (i in 0 until 7) {
                                val path = Path()
                                val centerY = size.height * (0.18f + i * 0.105f)
                                for (step in 0..80) {
                                    val x = size.width * step / 80f
                                    val y = centerY +
                                        sin(step / 80f * 2f * PI.toFloat() * (1.5f + i * 0.08f) + wave * (0.8f + i * 0.04f) + i) *
                                        (7f + i * 2.4f) * pulse
                                    if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(path, Color.White.copy(alpha = 0.34f - i * 0.025f),
                                    style = Stroke(width = 1.8f + (i % 3) * 0.35f))
                            }
                        }
                        3 -> {
                            // Coffee steam and softly drifting glowing coffee particles.
                            for (i in 0 until 22) {
                                val x = (i * 59f + sin(wave * 0.55f + i) * 18f) % size.width
                                val y = (i * 37f + motion * size.height * (if (i % 2 == 0) 0.55f else -0.42f) + size.height) % size.height
                                drawCircle(Color(0xFFFFE2B8).copy(alpha = 0.18f + (i % 3) * 0.08f),
                                    (2f + i % 3) * pulse, Offset(x, y))
                            }
                            for (i in 0 until 4) {
                                val path = Path()
                                for (step in 0..32) {
                                    val t = step / 32f
                                    val x = size.width * (0.68f + i * 0.055f) + sin(t * 6f + wave + i * 0.8f) * (4f + i)
                                    val y = size.height * (0.82f - t * 0.72f) - motion * 4f
                                    if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(path, Color.White.copy(alpha = 0.38f + (i % 2) * 0.12f),
                                    style = Stroke(width = 2.1f))
                            }
                        }
                        else -> {
                            // Forest leaves sway while fireflies glow and drift.
                            for (i in 0 until 24) {
                                val x = (i * 53f + sin(wave * 0.65f + i * 0.7f) * 24f + size.width) % size.width
                                val y = (i * 31f + motion * size.height * (if (i % 2 == 0) 0.42f else -0.32f) + size.height) % size.height
                                drawOval(
                                    Color(0xFFDCEFC2).copy(alpha = 0.36f + (i % 3) * 0.08f),
                                    topLeft = Offset(x, y),
                                    size = Size(13f, 6f)
                                )
                            }
                            for (i in 0 until 9) {
                                val x = (i * 91f + sin(wave * 0.5f + i) * 17f) % size.width
                                val y = (i * 47f + motion * size.height * 0.7f) % size.height
                                drawCircle(Color(0xFFFFEBA1).copy(alpha = 0.25f * pulse), 7f * pulse, Offset(x, y))
                                drawCircle(Color(0xFFFFF4C7).copy(alpha = 0.75f), 2.2f * pulse, Offset(x, y))
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("Создай свою атмосферу", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Звуки для спокойной и комфортной учёбы.",
                        style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                    Text(ambientPresets[selectedPreset].emoji, style = MaterialTheme.typography.headlineSmall)
                    Text(ambientPresets[selectedPreset].title, style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text(
                        when {
                            playbackError -> "Не удалось загрузить звук. Проверь подключение к интернету."
                            playing -> "Звучит сейчас"
                            else -> "Нажми на карточку режима ниже"
                        },
                        style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f)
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
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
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
