package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Name
import io.github.srobs_dev.namey.ui.theme.LocalLook
import kotlin.math.roundToInt

/** Whether two or more calendars are on. Names then show the codes of their calendars, see [Name.showsCodes]. */
val LocalShowCodes = compositionLocalOf { false }

/** The color of the star by a name with a star: different on today's card. */
val LocalStarColor = compositionLocalOf { Color.Unspecified }

/** How high capital letters are, as a part of the text size, in Roboto. */
private const val CAP_HEIGHT = 0.711f

/** How large the star is, as a part of the text size. */
private const val STAR_SIZE = 0.72f

/**
 * A name on one line, with a star when it has one and the codes of its calendars when it shows them.
 * The middle of the star and of the codes is at the middle of the name's capital letters.
 */
@Composable
fun NameText(name: Name, style: TextStyle, modifier: Modifier = Modifier) {
    val codes = name.showsCodes(LocalShowCodes.current)
    if (!codes && !name.starred) {
        Box(modifier) { SingleLineText(name.text, style) }
        return
    }
    val color = if (style.color.isSpecified) style.color else LocalContentColor.current
    val starColor = LocalStarColor.current.takeIf { it.isSpecified } ?: LocalLook.current.colors.star
    var textLayout: TextLayoutResult? = null
    val codeText = name.countries.joinToString(" · ")
    val starSize = with(LocalDensity.current) { (style.fontSize.toPx() * STAR_SIZE).toDp().coerceAtLeast(12.dp) }
    val starLabel = stringResource(R.string.star_label)
    Layout(
        modifier = modifier.semantics(mergeDescendants = true) {},
        content = {
            SingleLineText(name.text, style, onTextLayout = { textLayout = it })
            if (name.starred) {
                Icon(
                    painter = painterResource(R.drawable.ic_star),
                    contentDescription = starLabel,
                    modifier = Modifier.size(starSize),
                    tint = starColor,
                )
            }
            if (codes) CodeChip(codeText, (style.fontSize.value * 0.75f).coerceIn(11f, 13f), color)
        },
    ) { measurables, constraints ->
        val gap = 6.dp.roundToPx()
        val text = measurables.first()
        val extras = measurables.drop(1).map { it.measure(Constraints()) }
        val extrasWidth = extras.sumOf { it.width + gap }
        val textPlaceable = text.measure(
            constraints.copy(minWidth = 0, maxWidth = (constraints.maxWidth - extrasWidth).coerceAtLeast(0)),
        )
        val baseline = textPlaceable[FirstBaseline]
        val size = textLayout?.layoutInput?.style?.fontSize?.takeIf { it.isSp }?.toPx() ?: style.fontSize.toPx()
        val middle = baseline - size * CAP_HEIGHT / 2
        val tops = extras.map { (middle - it.height / 2f).roundToInt() }
        val top = minOf(0, tops.minOrNull() ?: 0)
        val bottom = maxOf(textPlaceable.height, extras.indices.maxOfOrNull { tops[it] + extras[it].height } ?: 0)
        layout(
            width = maxOf(textPlaceable.width + extrasWidth, constraints.minWidth),
            height = bottom - top,
            alignmentLines = mapOf(FirstBaseline to baseline - top, LastBaseline to baseline - top),
        ) {
            textPlaceable.place(0, -top)
            var x = textPlaceable.width
            extras.forEachIndexed { i, placeable ->
                x += gap
                placeable.place(x, tops[i] - top)
                x += placeable.width
            }
        }
    }
}

/** The codes in a pill. Its colors come from the text beside it, so it can be read on any background. */
@Composable
fun CodeChip(codes: String, size: Float, color: Color) {
    Text(
        text = codes,
        modifier = Modifier
            .semantics { contentDescription = codes }
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 1.dp),
        color = color,
        fontSize = size.sp,
        lineHeight = (size * 1.4f).sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
    )
}
