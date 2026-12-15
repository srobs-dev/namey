package io.github.srobs_dev.namey.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1E6B52),
    onPrimary = Color.White,
    secondary = Color(0xFF14503D),
    secondaryContainer = Color(0xFFE3F1EB),
    onSecondaryContainer = Color(0xFF14503D),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF15181C),
    surface = Color.White,
    onSurface = Color(0xFF15181C),
    onSurfaceVariant = Color(0xFF5B6470),
    surfaceContainerHighest = Color(0xFFECEEF1),
    outline = Color(0xFF6B7480),
    outlineVariant = Color(0xFFECEEF1),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD6BA),
    onPrimary = Color(0xFF00382A),
    secondary = Color(0xFFCDEBDF),
    secondaryContainer = Color(0xFF1F4D3D),
    onSecondaryContainer = Color(0xFFCDEBDF),
    background = Color(0xFF101412),
    onBackground = Color(0xFFE1E5E2),
    surface = Color(0xFF1A1F1C),
    onSurface = Color(0xFFE1E5E2),
    onSurfaceVariant = Color(0xFFAAB4AE),
    surfaceContainerHighest = Color(0xFF2C332F),
    outline = Color(0xFF8A948E),
    outlineVariant = Color(0xFF2C332F),
)

@Composable
fun NameyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
