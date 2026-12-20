package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.CalendarChoice
import io.github.srobs_dev.namey.data.Theme
import io.github.srobs_dev.namey.ui.theme.LocalLook
import io.github.srobs_dev.namey.ui.theme.ThemedDivider

/**
 * The calendars with a switch (in Settings) or a checkbox (at the first choice), in the user's order.
 * The order changes by dragging the handle, or with the actions that screen readers offer.
 * While a row is dragged the new order is kept here, and it is saved once the finger lifts.
 * In Settings the last calendar that is on cannot be switched off.
 */
@Composable
fun CalendarList(choices: List<CalendarChoice>, switches: Boolean, onChange: (List<CalendarChoice>) -> Unit) {
    val look = LocalLook.current
    val latest by rememberUpdatedState(choices)
    var working by remember { mutableStateOf<List<CalendarChoice>?>(null) }
    var dragged by remember { mutableIntStateOf(-1) }
    var offset by remember { mutableFloatStateOf(0f) }
    var rowHeight by remember { mutableIntStateOf(1) }
    val shown = working ?: choices
    val onlyOneOn = shown.count { it.on } == 1

    fun move(from: Int, to: Int) {
        val list = latest.toMutableList()
        list.add(to, list.removeAt(from))
        onChange(list)
    }

    fun endDrag() {
        val order = working
        working = null
        dragged = -1
        offset = 0f
        if (order != null && order != latest) onChange(order)
    }

    Column {
        shown.forEachIndexed { index, choice ->
            key(choice.calendar) {
                val locked = switches && choice.on && onlyOneOn
                val isDragged = index == dragged
                Box(
                    Modifier
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragged) offset else 0f }
                        .onSizeChanged { rowHeight = it.height.coerceAtLeast(1) },
                ) {
                    if (index > 0 && !isDragged) ThemedDivider(look)
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val title = stringResource(choice.calendar.title)
                        val up = stringResource(R.string.move_up)
                        val handle = stringResource(R.string.move_handle, title)
                        val down = stringResource(R.string.move_down)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    contentDescription = handle
                                    customActions = listOfNotNull(
                                        CustomAccessibilityAction(up) { move(index, index - 1); true }.takeIf { index > 0 },
                                        CustomAccessibilityAction(down) { move(index, index + 1); true }
                                            .takeIf { index < shown.lastIndex },
                                    )
                                }
                                .pointerInput(choice.calendar) {
                                    detectDragGestures(
                                        onDragStart = {
                                            working = latest
                                            dragged = latest.indexOfFirst { it.calendar == choice.calendar }
                                            offset = 0f
                                        },
                                        onDragEnd = { endDrag() },
                                        onDragCancel = { endDrag() },
                                    ) { change, amount ->
                                        change.consume()
                                        val list = working ?: return@detectDragGestures
                                        val step = rowHeight.toFloat()
                                        offset = (offset + amount.y)
                                            .coerceIn(-dragged * step, (list.lastIndex - dragged) * step)
                                        val to = when {
                                            offset > step / 2 && dragged < list.lastIndex -> dragged + 1
                                            offset < -step / 2 && dragged > 0 -> dragged - 1
                                            else -> return@detectDragGestures
                                        }
                                        working = list.toMutableList().apply { add(to, removeAt(dragged)) }
                                        offset -= (to - dragged) * step
                                        dragged = to
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_drag),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 60.dp)
                                .toggleable(
                                    value = choice.on,
                                    enabled = !locked,
                                    role = if (switches) Role.Switch else Role.Checkbox,
                                    onValueChange = { on ->
                                        onChange(latest.map { if (it.calendar == choice.calendar) it.copy(on = on) else it })
                                    },
                                )
                                .padding(start = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            CodeChip(choice.calendar.code, 12f, MaterialTheme.colorScheme.onSurfaceVariant)
                            Box(Modifier.weight(1f))
                            Box(Modifier.alpha(if (locked) 0.55f else 1f)) {
                                when {
                                    !switches -> Checkbox(checked = choice.on, onCheckedChange = null)
                                    look.theme == Theme.BLUE -> Switch(checked = choice.on, onCheckedChange = null)
                                    else -> ThemedSwitch(choice.on)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The fixed line under a list of calendars. */
@Composable
fun CalendarNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(top = 4.dp, bottom = 12.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
