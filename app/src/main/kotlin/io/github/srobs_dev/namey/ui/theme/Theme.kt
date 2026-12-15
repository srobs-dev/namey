package io.github.srobs_dev.namey.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Deep blue and white, after the colors of the Tampa Bay Lightning.
private val LightColors = lightColorScheme(
    primary = Color(0xFF002868),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF002868),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF002868),
    tertiary = Color(0xFF5F8FE6),
    secondaryContainer = Color(0xFFDCE6F7),
    onSecondaryContainer = Color(0xFF002868),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF12161E),
    surface = Color.White,
    onSurface = Color(0xFF12161E),
    onSurfaceVariant = Color(0xFF566074),
    surfaceContainerHigh = Color(0xFFFCFDFF),
    surfaceContainerHighest = Color(0xFFE8ECF3),
    outline = Color(0xFF68738A),
    outlineVariant = Color(0xFFE8ECF3),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA9C4F5),
    onPrimary = Color(0xFF001B47),
    primaryContainer = Color(0xFF123F8F),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFDCE6F7),
    tertiary = Color(0xFFA9C4F5),
    secondaryContainer = Color(0xFF1B3A75),
    onSecondaryContainer = Color(0xFFDCE6F7),
    background = Color(0xFF0A0F1A),
    onBackground = Color(0xFFE4E8F0),
    surface = Color(0xFF141B2A),
    onSurface = Color(0xFFE4E8F0),
    onSurfaceVariant = Color(0xFFA6B0C3),
    surfaceContainerHigh = Color(0xFF1A2233),
    surfaceContainerHighest = Color(0xFF28324A),
    outline = Color(0xFF8590A6),
    outlineVariant = Color(0xFF28324A),
)
@Composable
fun NameyTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
