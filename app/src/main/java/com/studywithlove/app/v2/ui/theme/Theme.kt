package com.studywithlove.app.v2.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private data class AccentPair(val primary: Color, val secondary: Color, val tertiary: Color)

private fun accentPair(name: String): AccentPair = when (name) {
    "violet" -> AccentPair(Color(0xFF9B8CFF), Color(0xFFC1B5FF), Color(0xFF8CCBFF))
    "mint" -> AccentPair(Color(0xFF39A98A), Color(0xFF8BDCC2), Color(0xFF5BADD0))
    "rose" -> AccentPair(Color(0xFFD66B9A), Color(0xFFF0A9C5), Color(0xFF9D8BE8))
    "peach" -> AccentPair(Color(0xFFD98262), Color(0xFFF2B18F), Color(0xFFB18BD5))
    "gold" -> AccentPair(Color(0xFFB58A35), Color(0xFFE0BD69), Color(0xFF8E9BC7))
    else -> AccentPair(Color(0xFF4C9BD3), Color(0xFF8CCBFF), Color(0xFF9B8CFF))
}

@Composable
fun StudyWithLoveTheme(
    darkTheme: Boolean = true,
    accentTheme: String = "blue",
    content: @Composable () -> Unit
) {
    val accent = accentPair(accentTheme)
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = accent.primary,
            secondary = accent.secondary,
            tertiary = accent.tertiary,
            background = Night,
            surface = SurfaceDark,
            onBackground = TextPrimary,
            onSurface = TextPrimary,
            onSurfaceVariant = TextSecondary
        )
    } else {
        lightColorScheme(
            primary = accent.primary,
            secondary = accent.secondary,
            tertiary = accent.tertiary,
            background = LightBackground,
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFF0EEF8),
            onBackground = LightText,
            onSurface = LightText,
            onSurfaceVariant = LightMuted
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
