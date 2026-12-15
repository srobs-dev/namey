package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.NameDay
import io.github.srobs_dev.namey.data.NameDayCalendar
import java.time.LocalDate
import java.time.YearMonth

private const val MONTHS = 12
private val CORNER = 20.dp

/** Twelve whole months, starting with the current one. */
fun monthsFrom(today: LocalDate): List<YearMonth> =
    List(MONTHS) { YearMonth.from(today).plusMonths(it.toLong()) }

/** How many list items [yearCalendar] puts before the month at [index]. */
fun itemsBeforeMonth(months: List<YearMonth>, index: Int): Int =
    months.take(index).sumOf { it.lengthOfMonth() + 1 }

/** One heading and one row per day for each month. */
fun LazyListScope.yearCalendar(months: List<YearMonth>, today: LocalDate, calendar: NameDayCalendar) {
    months.forEach { month ->
        stickyHeader(key = month.toString(), contentType = "month") { MonthHeading(month) }
        items(
            items = List(month.lengthOfMonth()) { month.atDay(it + 1) },
            key = { it.toString() },
            contentType = { "day" },
        ) {
            DayRow(calendar.on(it), isToday = it == today)
        }
    }
}

/** Shortcuts to the months. The month that [calendar] currently shows is marked. */
@Composable
fun MonthChips(months: List<YearMonth>, calendar: LazyListState, onSelect: (Int) -> Unit) {
    val shown by remember(months, calendar) {
        derivedStateOf {
            months.indices.last { itemsBeforeMonth(months, it) <= calendar.firstVisibleItemIndex }
        }
    }
    val chips = rememberLazyListState()
    LaunchedEffect(shown) { chips.animateScrollToItem(shown) }

    LazyRow(
        state = chips,
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(months) { index, month ->
            FilterChip(
                selected = index == shown,
                onClick = { onSelect(index) },
                label = { Text(month.atDay(1).localized("LLL")) },
            )
        }
    }
}
@Composable
private fun MonthHeading(month: YearMonth) {
    Text(
        text = month.atDay(1).localized("LLLLy").replaceFirstChar { it.titlecase() },
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 20.dp, bottom = 12.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

/** The rows of one month together look like a single card. */
@Composable
private fun DayRow(nameDay: NameDay, isToday: Boolean) {
    val date = nameDay.date
    val isFirst = date.dayOfMonth == 1
    val top = if (isFirst) CORNER else 0.dp
    val bottom = if (date.dayOfMonth == date.lengthOfMonth()) CORNER else 0.dp
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isToday) colors.secondaryContainer else colors.surface,
        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
    ) {
        Box(Modifier.padding(horizontal = 20.dp)) {
            if (!isFirst) HorizontalDivider()
            // On narrow screens the date moves below the names.
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(vertical = 8.dp)
                    .semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = nameDay.names.joinToString().ifEmpty { stringResource(R.string.nobody) },
                    modifier = Modifier.padding(end = 16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (nameDay.names.isEmpty()) FontWeight.Normal else FontWeight.Medium,
                    color = if (nameDay.names.isEmpty()) colors.onSurfaceVariant else colors.onSurface,
                )
                Text(
                    text = if (isToday) stringResource(R.string.tab_today) else date.localized("EEEdM"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isToday) colors.onSecondaryContainer else colors.onSurfaceVariant,
                )
            }
        }
    }
}
