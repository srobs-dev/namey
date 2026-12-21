package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.ui.theme.LocalLook
import java.time.LocalDate
import java.time.YearMonth

private const val MONTHS = 12

/** The months of the year from [today]: today's month and, unless today is the 1st, the same month a year later. */
fun monthsFrom(today: LocalDate): List<YearMonth> =
    List(if (today.dayOfMonth == 1) MONTHS else MONTHS + 1) { YearMonth.from(today).plusMonths(it.toLong()) }

/**
 * The days of [month] in the year from [today] to the day before it a year later, so that each day of
 * the year comes once, with the date of its next name day.
 */
fun daysIn(month: YearMonth, today: LocalDate): List<LocalDate> {
    val end = today.plusYears(1)
    return (1..month.lengthOfMonth()).map(month::atDay).filter { !it.isBefore(today) && it.isBefore(end) }
}

/** How many list items [yearCalendar] puts before the month at [index]. */
fun itemsBeforeMonth(months: List<YearMonth>, index: Int, today: LocalDate): Int =
    months.take(index).sumOf { daysIn(it, today).size + 1 }

/** One heading and one row per day for each month. */
fun LazyListScope.yearCalendar(
    months: List<YearMonth>,
    today: LocalDate,
    calendar: NameDayCalendar,
    onOpen: (LocalDate) -> Unit,
) {
    months.forEach { month ->
        stickyHeader(key = month.toString(), contentType = "month") { MonthHeading(month) }
        items(
            items = daysIn(month, today),
            key = { it.toString() },
            contentType = { "day" },
        ) { date ->
            val isToday = date == today
            NameDayRow(
                nameDay = calendar.on(date),
                date = if (isToday) stringResource(R.string.tab_today) else date.localized("EEEdM"),
                isFirst = date == daysIn(month, today).first(),
                isLast = date == daysIn(month, today).last(),
                isToday = isToday,
                onClick = { onOpen(date) },
            )
        }
    }
}

/** Shortcuts to the months. The month that [calendar] currently shows is marked. */
@Composable
fun MonthChips(
    months: List<YearMonth>,
    calendar: LazyListState,
    today: LocalDate,
    modifier: Modifier = Modifier,
    start: Dp = 24.dp,
    onSelect: (Int) -> Unit,
) {
    val shown by remember(months, calendar, today) {
        derivedStateOf {
            months.indices.last { itemsBeforeMonth(months, it, today) <= calendar.firstVisibleItemIndex }
        }
    }
    val chips = rememberLazyListState()
    LaunchedEffect(shown) { chips.animateScrollToItem(shown) }

    LazyRow(
        modifier = modifier,
        state = chips,
        contentPadding = PaddingValues(start = start, end = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(months) { index, month ->
            FilterChip(
                selected = index == shown,
                onClick = { onSelect(index) },
                label = { Text(month.atDay(1).localized("LLL")) },
                shape = LocalLook.current.chipShape,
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
