package io.github.srobs_dev.namey.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.TextStyle
import io.github.srobs_dev.namey.data.Theme

private const val FADE_MILLIS = 350

/** Changing the theme or [darkTheme] fades a picture of the old look out over the new one. */
@Composable
fun NameyTheme(
    theme: Theme = Theme.BLUE,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val look = Look(theme, darkTheme)
    var shownLook by remember { mutableStateOf(look) }
    var oldLook by remember { mutableStateOf<ImageBitmap?>(null) }
    val oldLookAlpha = remember { Animatable(0f) }
    val screen = rememberGraphicsLayer()
    LaunchedEffect(look) {
        if (look != shownLook) {
            oldLook = screen.toImageBitmap()
            oldLookAlpha.snapTo(1f)
            shownLook = look
        }
        oldLookAlpha.animateTo(0f, tween(FADE_MILLIS))
        oldLook = null
    }
    MaterialTheme(colorScheme = shownLook.colorScheme(), typography = shownLook.typography()) {
        CompositionLocalProvider(LocalLook provides shownLook) {
            Box(
                Modifier.drawWithContent {
                    screen.record {
                        this@drawWithContent.drawContent()
                        oldLook?.let { drawImage(it, alpha = oldLookAlpha.value) }
                    }
                    drawLayer(screen)
                },
            ) {
                content()
            }
        }
    }
}

/** The theme's colors in the roles that Material components use. */
private fun Look.colorScheme(): ColorScheme {
    val c = colors
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = c.primary,
        onPrimary = c.onPrimary,
        primaryContainer = c.card,
        onPrimaryContainer = c.cardText,
        secondary = c.letters,
        tertiary = c.flower,
        secondaryContainer = c.selected,
        onSecondaryContainer = c.selectedText,
        background = c.background,
        onBackground = c.text,
        surface = c.surface,
        onSurface = c.text,
        onSurfaceVariant = c.muted,
        surfaceContainerLow = c.surface,
        surfaceContainer = c.surface,
        surfaceContainerHigh = c.surface,
        surfaceContainerHighest = c.divider,
        outline = c.outline,
        outlineVariant = c.divider,
    )
}

/** Neon's titles glow like the tube around its card. */
private fun Look.typography(): Typography {
    val typography = Typography()
    if (!glows) return typography
    return typography.copy(titleLarge = typography.titleLarge.glowing(this))
}

fun TextStyle.glowing(look: Look): TextStyle =
    if (look.glows) copy(shadow = Shadow(look.colors.primary.copy(alpha = 0.75f), blurRadius = 36f)) else this
