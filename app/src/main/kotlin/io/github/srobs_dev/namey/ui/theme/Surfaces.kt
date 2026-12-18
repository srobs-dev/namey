package io.github.srobs_dev.namey.ui.theme

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.data.Theme

/**
 * Paints a surface of [shape] in [color], with the [frame] around it and a soft [shadow] under it.
 *
 * The rows of a list each paint their own piece of one card: only the [first] has the top corners and
 * only the [last] the bottom ones, so the pieces join without a seam.
 */
fun Modifier.framed(
    shape: Shape,
    color: Color,
    frame: Frame = Frame.None,
    shadow: Color = Color.Unspecified,
    shadowBlur: Dp = 14.dp,
    shadowDrop: Dp = 10.dp,
    first: Boolean = true,
    last: Boolean = true,
): Modifier = drawWithCache {
    val reach = 96.dp.toPx()
    val top = if (first) 0f else -reach
    val outer = Size(size.width, (if (last) size.height else size.height + reach) - top)
    val outerPath = Path().apply { addOutline(shape.createOutline(outer, layoutDirection, this@drawWithCache)) }
    val inner = frame.innerShape?.takeIf { frame.color.isSpecified }
    val innerPath = inner?.let {
        val side = frame.width.toPx()
        val size = Size(outer.width - 2 * side, outer.height - side - frame.bottom.toPx())
        Path().apply {
            addOutline(it.createOutline(size, layoutDirection, this@drawWithCache))
            translate(Offset(side, side))
        }
    }
    val shadowPaint = if (shadow.isSpecified) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            setShadowLayer(shadowBlur.toPx(), 0f, shadowDrop.toPx(), shadow.toArgb())
        }
    } else {
        null
    }
    onDrawBehind {
        if (shadowPaint != null) {
            clipRect(
                left = -reach,
                top = if (first) -reach else 0f,
                right = size.width + reach,
                bottom = if (last) size.height + reach else size.height,
            ) {
                translate(top = top) {
                    drawIntoCanvas { it.nativeCanvas.drawPath(outerPath.asAndroidPath(), shadowPaint) }
                }
            }
        }
        clipRect(left = -reach, right = size.width + reach) {
            translate(top = top) {
                if (innerPath != null) {
                    drawPath(outerPath, frame.color)
                    drawPath(innerPath, color)
                } else {
                    drawPath(outerPath, color)
                }
            }
        }
    }
}

/** A card, a list or a part of Settings in the chosen theme. */
fun Modifier.card(look: Look, first: Boolean = true, last: Boolean = true, color: Color = look.colors.surface) =
    framed(look.cardShape, color, look.cardFrame, look.cardShadow, first = first, last = last)

/** The line between rows: stitched in Pastel, a trace in Bitcoin. */
@Composable
fun ThemedDivider(look: Look, modifier: Modifier = Modifier) {
    when (look.theme) {
        Theme.PASTEL -> Canvas(modifier.fillMaxWidth().height(2.dp)) {
            val dash = 6.dp.toPx()
            drawLine(
                color = look.colors.stitch,
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = size.height,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
            )
        }
        Theme.BITCOIN -> HorizontalDivider(modifier, color = look.colors.traces)
        else -> HorizontalDivider(modifier, color = look.colors.divider)
    }
}
