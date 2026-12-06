package com.studywithlove.app.v2.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = Violet,
    secondary = IceBlue,
    background = Night,
    surface = SurfaceDark,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
private val LightColors = lightColorScheme(
    primary = Violet,
    secondary = IceBlue,
    background = androidx.compose.ui.graphics.Color(0xFFF7F6FC),
    surface = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    onBackground = androidx.compose.ui.graphics.Color(0xFF242235),
    onSurface = androidx.compose.ui.graphics.Color(0xFF242235),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF777487)
)

@Composable
fun StudyWithLoveTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
