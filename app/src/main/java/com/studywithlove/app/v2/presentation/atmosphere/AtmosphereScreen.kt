package com.studywithlove.app.v2.presentation.atmosphere

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.clickable

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class AmbientPreset(val title: String, val subtitle: String, val icon: ImageVector, val filter: Float)

private val presets = listOf(
    AmbientPreset("Мягкий шум", "Ровный фон для концентрации", Icons.Rounded.GraphicEq, 0.12f),
    AmbientPreset("Дождь", "Спокойный рассеянный шум", Icons.Rounded.Cloud, 0.34f),
    AmbientPreset("Глубокий шум", "Низкий, приглушённый фон", Icons.Rounded.Waves, 0.04f)
)

/**
 * Builds a short loop buffer away from the UI thread.
 * The generated buffer is small and reused by AudioTrack in static looping mode.
 */
private fun createAmbientSamples(presetIndex: Int, sampleRate: Int): ShortArray {
    val samples = ShortArray(sampleRate * 3)
    val random = Random(presetIndex + 37)
    var filtered = 0.0
    val filter = presets[presetIndex].filter.toDouble()

    for (i in samples.indices) {
        val white = random.nextDouble(-1.0, 1.0)
        filtered += (white - filtered) * filter
        val shaped = when (presetIndex) {
            0 -> filtered * 0.65 + white * 0.12
            1 -> filtered * 1.25 + sin(2.0 * PI * 0.7 * i / sampleRate) * 0.12
            else -> filtered * 1.8
        }
        val fade = minOf(1.0, i / 300.0, (samples.size - i) / 300.0)
        samples[i] = (shaped * fade * 10500.0).toInt().coerceIn(-15000, 15000).toShort()
    }
    return samples
}

@Composable
fun AtmosphereScreen() {
    var selectedPreset by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var volume by remember { mutableFloatStateOf(0.22f) }
    var track by remember { mutableStateOf<AudioTrack?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            track?.let { audio ->
                runCatching { audio.pause() }
                runCatching { audio.flush() }
                runCatching { audio.release() }
            }
            track = null
        }
    }

    LaunchedEffect(playing, selectedPreset) {
        track?.let { old ->
            runCatching { old.pause() }
            runCatching { old.flush() }
            runCatching { old.release() }
        }
        track = null
        if (playing) {
            val sampleRate = 22050
            val samples = withContext(Dispatchers.Default) {
                createAmbientSamples(selectedPreset, sampleRate)
            }
            val audio = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(samples.size * 2)
                    .build()
                    .also { output ->
                        output.write(samples, 0, samples.size)
                        output.setLoopPoints(0, samples.size, -1)
                        output.setVolume(volume)
                        output.play()
                    }
            }.getOrNull()
            track = audio
            if (audio == null) playing = false
        }
    }

    LaunchedEffect(volume) { track?.setVolume(volume) }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        val rainTransition = rememberInfiniteTransition(label = "ambient-rain")
        val rainOffset by rainTransition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1250, easing = LinearEasing), RepeatMode.Restart),
            label = "rain-offset"
        )
        val waveTransition = rememberInfiniteTransition(label = "ambient-waves")
        val waveOffset by waveTransition.animateFloat(
            initialValue = 0f, targetValue = (2f * PI.toFloat()),
            animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
            label = "wave-offset"
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(25.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().background(
                    Brush.linearGradient(
                        when (selectedPreset) {
                            1 -> listOf(Color(0xFF27445F), Color(0xFF527D9B), Color(0xFF8CAFC0))
                            2 -> listOf(Color(0xFF26334A), Color(0xFF455A78), Color(0xFF71849D))
                            else -> listOf(Color(0xFF536C9C), Color(0xFF829CC4), Color(0xFFB6C9DF))
                        }
                    )
                )
            ) {
                if (selectedPreset == 1) {
                    Canvas(Modifier.fillMaxSize()) {
                        for (i in 0 until 44) {
                            val x = i * 71f % size.width
                            val y = (i * 97f + rainOffset * size.height * 1.7f) % size.height
                            drawLine(Color.White.copy(alpha = 0.23f), Offset(x, y), Offset(x - 5f, y + 17f), 1.5f)
                        }
                    }
                } else if (selectedPreset == 2) {
                    Canvas(Modifier.fillMaxSize()) {
                        for (i in 0 until 4) {
                            val path = Path()
                            val centerY = size.height * (0.32f + i * 0.17f)
                            for (step in 0..48) {
                                val x = size.width * step / 48f
                                val y = centerY + sin(step / 48f * 2f * PI.toFloat() * 1.6f + waveOffset + i * 0.7f) * (8f + i * 2f)
                                if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, Color.White.copy(alpha = 0.22f - i * 0.025f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text("Создай свою атмосферу", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Ненавязчивый звуковой фон для спокойной учёбы.",
                        style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f))
                    Icon(presets[selectedPreset].icon, contentDescription = null,
                        tint = Color.White, modifier = Modifier.size(27.dp))
                    Text(if (playing) "Звучит сейчас" else "Выбери звуковой режим ниже",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        color = Color.White)
                    Text(presets[selectedPreset].title, style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.86f))
                }
            }
        }
        Text("ЗВУКОВЫЕ РЕЖИМЫ", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        presets.forEachIndexed { index, preset ->
            Card(modifier = Modifier.fillMaxWidth().clickable {
                if (selectedPreset == index && playing) {
                    playing = false
                } else {
                    selectedPreset = index
                    playing = true
                }
            }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = if (selectedPreset == index) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(preset.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(preset.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text(preset.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selectedPreset == index) Text("Выбрано", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
