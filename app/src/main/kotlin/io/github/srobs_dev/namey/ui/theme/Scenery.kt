package io.github.srobs_dev.namey.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.max
import kotlin.math.pow

// The drawings on the surfaces of the themes, the same as in the approved designs. Sizes are in dp.

/** The traces and solder pads of a circuit board, drawn for a surface [width] dp wide. */
class Traces(private val width: Float, paths: String, private val pads: List<Offset>) {
    private val path = PathParser().parsePathString(paths).toPath()

    fun DrawScope.draw(color: Color, hole: Color, stroke: Float, pad: Float) {
        val unit = size.width / width
        scale(unit, unit, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(stroke, join = StrokeJoin.Round))
            pads.forEach {
                drawCircle(hole, pad, it)
                drawCircle(color, pad, it, style = Stroke(stroke))
            }
        }
    }
}

/** On Bitcoin's card: dense traces along the right side, edge to edge. */
val CardTraces = Traces(
    width = 342f,
    paths = "M184,141H196L227,110H342M184,191H210L235,216H342M262,0V34L232,64V83M280,0V42L256,66V83" +
        "M298,0V50L280,68V83M342,34H326L304,56V83M342,128H240L212,156M342,146H254L232,168M342,164H272L252,184" +
        "M342,234H262L240,256M342,252H284L262,274M342,270H306L276,300M306,334V311M324,334V299",
    pads = listOf(
        Offset(232f, 88f), Offset(256f, 88f), Offset(280f, 88f), Offset(304f, 88f), Offset(208f, 160f),
        Offset(228f, 172f), Offset(248f, 188f), Offset(236f, 260f), Offset(258f, 278f), Offset(272f, 304f),
        Offset(306f, 306f), Offset(324f, 294f),
    ),
)

private val FLOWER = PathParser().parsePathString(
    "M58.2,34.5a4.8,4.8 0 1,0 9.6,0a4.8,4.8 0 1,0 -9.6,0zM64.38,38.99a4.8,4.8 0 1,0 9.6,0a4.8,4.8 0 1,0 -9.6,0z" +
        "M62.02,46.26a4.8,4.8 0 1,0 9.6,0a4.8,4.8 0 1,0 -9.6,0zM54.38,46.26a4.8,4.8 0 1,0 9.6,0a4.8,4.8 0 1,0 -9.6,0z" +
        "M52.02,38.99a4.8,4.8 0 1,0 9.6,0a4.8,4.8 0 1,0 -9.6,0z",
).toPath()

/** The flower of the logo, [side] dp wide, with its top left corner at [topLeft] dp. */
fun DrawScope.flower(side: Float, topLeft: Offset, color: Color) {
    val unit = side / 24f * density
    translate(topLeft.x * density, topLeft.y * density) {
        scale(unit, unit, pivot = Offset.Zero) {
            translate(-51f, -29f) { drawPath(FLOWER, color) }
        }
    }
}

/** A row of spruces: how tall a tree is at x (dp), how far apart they stand, where the ground is (0–1). */
class TreeRow(val color: Color, val height: (Float) -> Float, val step: Float, val ground: Float)

/** Trees that grow taller towards the right edge of a surface [width] dp wide. */
fun rise(width: Float, from: Float, to: Float): (Float) -> Float = { x ->
    from + (to - from) * max(0f, x / width).pow(1.6f)
}

/**
 * Rows of spruces in the mist, the farther the paler, on a surface of [width] × [height] dp.
 * The same seed gives the same forest every time.
 */
fun forest(width: Float, height: Float, rows: List<TreeRow>): List<Pair<Color, Path>> {
    var seed = 7
    fun random(): Float {
        seed = (seed * 73 + 41) % 997
        return seed / 997f
    }
    return rows.map { row ->
        val ground = row.ground * height
        val path = Path().apply {
            moveTo(0f, ground)
            lineTo(width, ground)
            lineTo(width, height + 1)
            lineTo(0f, height + 1)
            close()
        }
        var x = -row.step * 0.3f
        while (x < width + row.step) {
            val tall = row.height(x) * (0.8f + 0.4f * random())
            val wide = tall * 0.21f + 2
            val top = ground - tall
            val tiers = if (tall > 60) 6 else if (tall > 30) 5 else 4
            val right = mutableListOf<Offset>()
            val left = mutableListOf<Offset>()
            for (i in 1..tiers) {
                val k = i.toFloat() / tiers
                val out = wide * (0.18f + 0.82f * k)
                val notch = wide * (0.10f + 0.50f * k)
                val y = top + tall * (0.10f + 0.90f * k)
                right += Offset(x + out, y)
                if (i < tiers) right += Offset(x + notch, y - tall * 0.035f)
                left.add(0, Offset(x - out, y))
                if (i < tiers) left.add(0, Offset(x - notch, y - tall * 0.035f))
            }
            path.moveTo(x, top)
            (right + Offset(x, ground + 2) + left).forEach { path.lineTo(it.x, it.y) }
            path.close()
            x += row.step * (0.75f + 0.5f * random())
        }
        row.color to path
    }
}

private val RIDGES = listOf(
    floatArrayOf(0f, .70f, .10f, .64f, .18f, .67f, .32f, .55f, .40f, .60f, .52f, .47f, .58f, .50f, .70f, .34f, .77f, .42f,
        .84f, .37f, .93f, .47f, 1f, .43f),
    floatArrayOf(0f, .81f, .12f, .76f, .22f, .80f, .38f, .69f, .47f, .74f, .60f, .60f, .68f, .66f, .80f, .53f, .88f, .61f,
        1f, .56f),
    floatArrayOf(0f, .91f, .15f, .87f, .28f, .91f, .45f, .81f, .55f, .85f, .70f, .74f, .80f, .80f, .92f, .71f, 1f, .75f),
)

/** Mountain ridges one behind the other on a surface of [width] × [height] dp; [peak] is where the highest one reaches (0–1). */
fun ridges(width: Float, height: Float, peak: Float, colors: List<Color>): List<Pair<Color, Path>> =
    colors.zip(RIDGES) { color, points ->
        val path = Path()
        for (i in points.indices step 2) {
            val x = points[i] * width
            val y = (peak + (1 - peak) * (points[i + 1] - .34f) / .66f) * height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.lineTo(width, height)
        path.lineTo(0f, height)
        path.close()
        color to path
    }

/** Draws shapes made in dp. */
fun DrawScope.drawShapes(shapes: List<Pair<Color, Path>>) {
    scale(density, density, pivot = Offset.Zero) {
        shapes.forEach { (color, path) -> drawPath(path, color) }
    }
}
