package io.github.srobs_dev.namey.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.data.Theme

/** The chosen theme in light or dark: its colors and the shape of its surfaces. */
@Immutable
data class Look(val theme: Theme, val dark: Boolean) {
    val colors = palette(theme, dark)

    /** Neon's dark side glows. */
    val glows = theme == Theme.NEON && dark

    /** Cards, lists and the parts of Settings. */
    val cardShape: Shape get() = surface()

    /** The line around [cardShape] and how wide it is on each side. */
    val cardFrame: Frame
        get() = when (theme) {
            Theme.NEON -> Frame(colors.frame, 1.5.dp, 1.5.dp, innerShape = cut(16.dp - 0.6.dp))
            Theme.BITCOIN -> Frame(colors.frame, 1.5.dp, 5.dp, innerShape = RoundedCornerShape(10.5.dp))
            Theme.FOREST, Theme.MOUNTAINS -> Frame(colors.divider, 1.dp, 1.dp, innerShape = surface(inset = 1.dp))
            Theme.BLUE, Theme.PASTEL -> null
        } ?: Frame.None

    val cardShadow: Color get() = if (theme == Theme.PASTEL) colors.shadow else Color.Unspecified

    /** Today's card. */
    val todayShape: Shape
        get() = when (theme) {
            Theme.BLUE -> RoundedCornerShape(28.dp)
            Theme.NEON -> cut(26.dp)
            Theme.BITCOIN -> RoundedCornerShape(12.dp)
            Theme.PASTEL -> RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
            Theme.FOREST -> leaf(64.dp, 8.dp)
            Theme.MOUNTAINS -> RoundedCornerShape(24.dp)
        }

    val buttonShape: Shape
        get() = when (theme) {
            Theme.BLUE -> CircleShape
            Theme.NEON -> cut(12.dp)
            Theme.BITCOIN -> RoundedCornerShape(8.dp)
            Theme.PASTEL -> RoundedCornerShape(24.dp)
            Theme.FOREST -> leaf(22.dp, 4.dp)
            Theme.MOUNTAINS -> RoundedCornerShape(13.dp)
        }

    /** The mark behind the chosen tab. */
    val pillShape: Shape
        get() = when (theme) {
            Theme.BLUE, Theme.PASTEL -> CircleShape
            Theme.NEON -> cut(9.dp)
            Theme.BITCOIN -> RoundedCornerShape(8.dp)
            Theme.FOREST -> leaf(16.dp, 4.dp)
            Theme.MOUNTAINS -> RoundedCornerShape(10.dp)
        }

    val chipShape: Shape
        get() = when (theme) {
            Theme.BLUE -> RoundedCornerShape(8.dp)
            Theme.NEON -> cut(7.dp)
            Theme.BITCOIN -> RoundedCornerShape(6.dp)
            Theme.PASTEL -> CircleShape
            Theme.FOREST -> leaf(14.dp, 4.dp)
            Theme.MOUNTAINS -> RoundedCornerShape(8.dp)
        }

    val fieldShape: Shape
        get() = when (theme) {
            Theme.BLUE -> RoundedCornerShape(16.dp)
            Theme.NEON -> cut(14.dp)
            Theme.BITCOIN -> RoundedCornerShape(10.dp)
            Theme.PASTEL -> CircleShape
            Theme.FOREST -> leaf(24.dp, 4.dp)
            Theme.MOUNTAINS -> RoundedCornerShape(14.dp)
        }

    /** Corners of a switch's track and of its thumb. */
    val switchShapes: Pair<Shape, Shape>
        get() = when (theme) {
            Theme.BLUE, Theme.PASTEL -> CircleShape to CircleShape
            Theme.NEON -> cut(8.dp) to cut(6.dp)
            Theme.BITCOIN -> RoundedCornerShape(7.dp) to RoundedCornerShape(5.dp)
            Theme.FOREST -> leaf(16.dp, 4.dp) to leaf(12.dp, 3.dp)
            Theme.MOUNTAINS -> RoundedCornerShape(10.dp) to RoundedCornerShape(7.dp)
        }

    private fun surface(inset: Dp = 0.dp): Shape =
        when (theme) {
            Theme.BLUE -> RoundedCornerShape(20.dp)
            Theme.NEON -> cut(16.dp)
            Theme.BITCOIN -> RoundedCornerShape(12.dp)
            Theme.PASTEL -> RoundedCornerShape(26.dp)
            Theme.FOREST -> leaf(32.dp - inset, 6.dp - inset)
            Theme.MOUNTAINS -> RoundedCornerShape(18.dp - inset)
        }
}

/** A line around a surface, wider at the bottom in Bitcoin. [innerShape] is the surface inside it. */
@Immutable
data class Frame(val color: Color, val width: Dp, val bottom: Dp, val innerShape: Shape?) {
    companion object {
        val None = Frame(Color.Unspecified, 0.dp, 0.dp, null)
    }
}

/** Two cut corners, top end and bottom start, like a bent neon tube. */
fun cut(size: Dp): Shape = CutCornerShape(topStart = 0.dp, topEnd = size, bottomEnd = 0.dp, bottomStart = size)

/** Two round corners and two tips, like a leaf. */
fun leaf(round: Dp, tip: Dp): Shape =
    RoundedCornerShape(topStart = round, topEnd = tip, bottomEnd = round, bottomStart = tip)

val LocalLook = staticCompositionLocalOf { Look(Theme.BLUE, dark = false) }
