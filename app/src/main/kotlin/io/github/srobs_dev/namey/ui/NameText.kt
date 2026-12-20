package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.srobs_dev.namey.data.Name
import kotlin.math.roundToInt

/** Whether names show the codes of their calendars: when two or more calendars are on. */
val LocalShowCodes = compositionLocalOf { false }

/** How high capital letters are, as a part of the text size, in Roboto. */
private const val CAP_HEIGHT = 0.711f

/**
 * A name on one line, with the codes of its calendars beside it when [LocalShowCodes] is on.
 * The middle of the codes is at the middle of the name's capital letters.
 */
@Composable
fun NameText(name: Name, style: TextStyle, modifier: Modifier = Modifier) {
    if (!LocalShowCodes.current) {
        SingleLineText(name.text, style)
        return
    }
    val color = if (style.color.isSpecified) style.color else LocalContentColor.current
    var textLayout: TextLayoutResult? = null
    val codes = name.countries.joinToString(" · ")
    Layout(
        modifier = modifier.semantics(mergeDescendants = true) {},
        content = {
            SingleLineText(name.text, style, onTextLayout = { textLayout = it })
            CodeChip(codes, (style.fontSize.value * 0.75f).coerceIn(11f, 13f), color)
        },
    ) { (text, chip), constraints ->
        val gap = 6.dp.roundToPx()
        val chipPlaceable = chip.measure(Constraints())
        val textPlaceable = text.measure(
            constraints.copy(minWidth = 0, maxWidth = (constraints.maxWidth - chipPlaceable.width - gap).coerceAtLeast(0)),
        )
        val baseline = textPlaceable[FirstBaseline]
        val size = textLayout?.layoutInput?.style?.fontSize?.takeIf { it.isSp }?.toPx() ?: style.fontSize.toPx()
        val middle = baseline - size * CAP_HEIGHT / 2
        val chipTop = (middle - chipPlaceable.height / 2f).roundToInt()
        val top = minOf(0, chipTop)
        val height = maxOf(textPlaceable.height, chipTop + chipPlaceable.height) - top
        layout(
            width = textPlaceable.width + gap + chipPlaceable.width,
            height = height,
            alignmentLines = mapOf(FirstBaseline to baseline - top, LastBaseline to baseline - top),
        ) {
            textPlaceable.place(0, -top)
            chipPlaceable.place(textPlaceable.width + gap, chipTop - top)
        }
    }
}

/** The codes in a pill. Its colors come from the text beside it, so it can be read on any background. */
@Composable
fun CodeChip(codes: String, size: Float, color: androidx.compose.ui.graphics.Color) {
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
