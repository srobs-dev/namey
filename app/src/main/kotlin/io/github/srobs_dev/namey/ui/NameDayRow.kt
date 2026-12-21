package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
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
import io.github.srobs_dev.namey.ui.theme.LocalLook
import io.github.srobs_dev.namey.ui.theme.ThemedDivider
import io.github.srobs_dev.namey.ui.theme.card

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
    muted: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val look = LocalLook.current
    Box(
        Modifier
            .fillMaxWidth()
            .card(look, first = isFirst, last = isLast, color = if (isToday) colors.secondaryContainer else colors.surface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 20.dp, end = 20.dp, bottom = if (isLast) look.cardFrame.bottom else 0.dp),
    ) {
        if (!isFirst) ThemedDivider(look)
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
                Names(nameDay, muted = muted)
            }
        } else {
            Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Names(nameDay, Modifier.weight(1f).alignByBaseline(), muted)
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

@Composable
private fun Names(nameDay: NameDay, modifier: Modifier = Modifier, muted: Boolean = false) {
    val style = MaterialTheme.typography.bodyLarge
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        if (nameDay.names.isEmpty()) {
            SingleLineText(stringResource(R.string.nobody), style.copy(color = colors.onSurfaceVariant))
        }
        nameDay.names.forEach {
            NameText(it, style.copy(color = if (muted) colors.onSurfaceVariant else colors.onSurface, fontWeight = FontWeight.Medium))
        }
    }
}
