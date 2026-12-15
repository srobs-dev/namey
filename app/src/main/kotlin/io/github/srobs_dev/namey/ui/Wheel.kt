package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// Enough to seem endless in both directions.
private const val TURNS = 1000

/** A column of values that turns around endlessly; the value in the middle is the chosen one. */
@Composable
fun Wheel(values: List<String>, initial: Int, description: String, width: Dp, onSelect: (Int) -> Unit) {
    val style = MaterialTheme.typography.headlineMedium
    val rowHeight = with(LocalDensity.current) { style.lineHeight.toDp() } + 16.dp
    // The row above the middle one is the first visible row.
    val state = rememberLazyListState(TURNS / 2 * values.size + initial - 1)
    val middle by remember(state) {
        derivedStateOf {
            val first = state.layoutInfo.visibleItemsInfo.firstOrNull()
            val isHalfGone = first != null && -first.offset > first.size / 2
            state.firstVisibleItemIndex + if (isHalfGone) 2 else 1
        }
    }
    val selected = middle % values.size
    val scope = rememberCoroutineScope()

    LaunchedEffect(selected) { onSelect(selected) }

    Box(
        modifier = Modifier
            .width(width)
            .clearAndSetSemantics {
                contentDescription = description
                stateDescription = values[selected]
                progressBarRangeInfo =
                    ProgressBarRangeInfo(selected.toFloat(), 0f..values.lastIndex.toFloat(), values.size - 2)
                setProgress { target ->
                    val index = target.roundToInt().coerceIn(values.indices)
                    scope.launch { state.scrollToItem(middle - selected + index - 1) }
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(rowHeight),
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(12.dp),
            content = {},
        )
        LazyColumn(
            modifier = Modifier.height(rowHeight * 3),
            state = state,
            flingBehavior = rememberSnapFlingBehavior(state),
        ) {
            items(TURNS * values.size) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .clickable(interactionSource = null, indication = null) {
                            scope.launch { state.animateScrollToItem(index - 1) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val isSelected = index == middle
                    Text(
                        text = values[index % values.size],
                        style = style,
                        maxLines = 1,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}
