package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.NameDay

private val CORNER = 20.dp

/** From this text size on, names need the whole width and the date moves above them. */
private const val LARGE_FONT_SCALE = 1.6f

/**
 * A day with each of its names on its own line and the date beside them.
 * Rows from the first to the last one together look like a single card.
 */
@Composable
fun NameDayRow(
    nameDay: NameDay,
    date: String,
    isFirst: Boolean,
    isLast: Boolean,
    isToday: Boolean = false,
    detail: String? = null,
) {
    val top = if (isFirst) CORNER else 0.dp
    val bottom = if (isLast) CORNER else 0.dp
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isToday) colors.secondaryContainer else colors.surface,
        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
    ) {
        Box(Modifier.padding(horizontal = 20.dp)) {
            if (!isFirst) HorizontalDivider()
            val modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(vertical = 12.dp)
                .semantics(mergeDescendants = true) {}
            val dateColor = if (isToday) colors.onSecondaryContainer else colors.onSurfaceVariant
            if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
                Column(modifier) {
                    Text(
                        text = listOfNotNull(date, detail).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = dateColor,
                    )
                    Names(nameDay)
                }
            } else {
                Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Names(nameDay, Modifier.weight(1f).alignByBaseline())
                    Column(Modifier.alignByBaseline(), horizontalAlignment = Alignment.End) {
                        Text(date, style = MaterialTheme.typography.bodyMedium, color = dateColor)
                        if (detail != null) {
                            Text(detail, style = MaterialTheme.typography.bodySmall, color = dateColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Names(nameDay: NameDay, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.bodyLarge
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        if (nameDay.names.isEmpty()) {
            SingleLineText(stringResource(R.string.nobody), style.copy(color = colors.onSurfaceVariant))
        }
        nameDay.names.forEach {
            SingleLineText(it.text, style.copy(color = colors.onSurface, fontWeight = FontWeight.Medium))
        }
    }
}
