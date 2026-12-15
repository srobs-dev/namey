package io.github.srobs_dev.namey.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.roundToInt

/**
 * A header that scrolls away with [list]. Its [controls] come back as soon as the user scrolls up a
 * little, from anywhere in the list; the [title] waits for the top of the list.
 */
@Composable
fun ReturningHeader(
    list: LazyListState,
    title: @Composable () -> Unit,
    controls: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val header = remember(list) { HeaderScroll(list) }
    Column(modifier.nestedScroll(header)) {
        Column(
            Modifier
                // Dragging the header scrolls the list too.
                .scrollable(list, Orientation.Vertical, reverseDirection = true)
                .clipToBounds()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(maxHeight = Constraints.Infinity))
                    header.height = placeable.height
                    val visible = (placeable.height + header.offset.roundToInt()).coerceAtLeast(0)
                    layout(placeable.width, visible) { placeable.place(0, visible - placeable.height) }
                },
        ) {
            Column(Modifier.onSizeChanged { header.titleHeight = it.height }) { title() }
            controls()
        }
        content()
    }
}

private class HeaderScroll(private val list: LazyListState) : NestedScrollConnection {
    var height = 0
    var titleHeight = 0

    /** From 0, when the whole header is visible, to -[height]. */
    var offset by mutableFloatStateOf(0f)
        private set

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset = when {
        available.y < 0 -> moveTo(offset + available.y)
        offset < -titleHeight -> moveTo((offset + available.y).coerceAtMost(-titleHeight.toFloat()))
        else -> Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0) moveTo(offset + available.y) else Offset.Zero

    /** Never leaves the controls half visible. */
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val controlsShown = -titleHeight.toFloat()
        val hidden = -height.toFloat()
        if (offset > hidden && offset < controlsShown) {
            val isCloserToShown = offset > (controlsShown + hidden) / 2
            val target = if (isCloserToShown || !list.canScrollBackward) controlsShown else hidden
            animate(offset, target) { value, _ -> offset = value }
        }
        return Velocity.Zero
    }

    private fun moveTo(target: Float): Offset {
        val before = offset
        offset = target.coerceIn(-height.toFloat(), 0f)
        return Offset(0f, offset - before)
    }
}
