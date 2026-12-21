package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.CalendarInfo
import io.github.srobs_dev.namey.data.NameDay
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.ui.theme.LocalLook
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun SearchScreen(
    today: LocalDate,
    calendar: NameDayCalendar,
    enabled: List<CalendarInfo>,
    onOpen: (LocalDate, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var starredOnly by rememberSaveable { mutableStateOf(false) }
    val matches = remember(query, today, calendar, starredOnly) {
        if (starredOnly) {
            val prefix = query.trim()
            calendar.starred(today).mapNotNull { day ->
                val found = if (prefix.isEmpty()) day.names else calendar.search(prefix, today).find { it.date == day.date }
                    ?.names?.filter { it.starred }.orEmpty()
                found.takeIf { it.isNotEmpty() }?.let { NameDay(day.date, it) }
            }
        } else {
            calendar.search(query, today)
        }
    }
    // Names found in calendars that are off and that have no star yet.
    val elsewhere = remember(query, today, calendar, starredOnly) {
        if (starredOnly) emptyList() else calendar.searchOthers(query, today)
    }
    val months = remember(today) { monthsFrom(today) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showYear = query.isBlank() && !starredOnly

    ReturningHeader(
        list = list,
        modifier = modifier,
        title = {
            Box(Modifier.padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 8.dp)) {
                ScreenTitle(stringResource(R.string.search_title))
            }
        },
        controls = {
            NameField(
                query = query,
                onChange = { query = it },
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            // The star stays in place; the months scroll beside it.
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = starredOnly,
                    onClick = {
                        starredOnly = !starredOnly
                        scope.launch { list.scrollToItem(0) }
                    },
                    label = { Text(stringResource(R.string.search_starred)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_star),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = LocalLook.current.colors.star,
                        )
                    },
                    shape = LocalLook.current.chipShape,
                    modifier = Modifier.padding(start = 24.dp),
                )
                if (showYear) {
                    MonthChips(months, list, today, start = 8.dp, modifier = Modifier.weight(1f)) { index ->
                        scope.launch { list.scrollToItem(itemsBeforeMonth(months, index, today)) }
                    }
                }
            }
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
        ) {
            when {
                showYear -> yearCalendar(months, today, calendar) { onOpen(it, null) }

                matches.isEmpty() -> item(key = "empty") {
                    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (starredOnly && query.isBlank()) {
                            Hint(stringResource(R.string.search_starred_none))
                            Text(
                                text = stringResource(R.string.search_starred_how),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else if (starredOnly) {
                            Hint(stringResource(R.string.search_starred_empty))
                        } else {
                            val where = stringResource(enabled.singleOrNull()?.inside ?: R.string.calendars_on_inside)
                            Hint(stringResource(R.string.search_empty, where))
                        }
                    }
                }

                else -> {
                    item(key = "results") {
                        Box(Modifier.padding(top = 16.dp, bottom = 12.dp)) {
                            SectionTitle(stringResource(R.string.search_results, matches.sumOf { it.names.size }))
                        }
                    }
                    itemsIndexed(matches, key = { _, it -> "r" + it.date }) { index, match ->
                        ResultRow(match, today, index == 0, index == matches.lastIndex) { onOpen(match.date, null) }
                    }
                }
            }
            if (elsewhere.isNotEmpty()) {
                item(key = "elsewhere") {
                    Box(Modifier.padding(top = 24.dp, bottom = 12.dp)) {
                        SectionTitle(stringResource(R.string.search_elsewhere_title, elsewhere.sumOf { it.names.size }))
                    }
                }
                itemsIndexed(elsewhere, key = { _, it -> "o" + it.date + it.names.first().countries.first() }) { index, match ->
                    val country = match.names.first().countries.first()
                    ResultRow(match, today, index == 0, index == elsewhere.lastIndex, muted = true) { onOpen(match.date, country) }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(match: NameDay, today: LocalDate, first: Boolean, last: Boolean, muted: Boolean = false, onClick: () -> Unit) {
    val isToday = match.date == today
    NameDayRow(
        nameDay = match,
        date = if (isToday) stringResource(R.string.tab_today) else match.date.localized("EEEdM"),
        isFirst = first,
        isLast = last,
        isToday = isToday && !muted,
        detail = if (isToday) null else daysUntil(match.date, today),
        muted = muted,
        onClick = onClick,
    )
}

@Composable
private fun NameField(query: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.search_label)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.search_clear),
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search,
        ),
        shape = LocalLook.current.fieldShape,
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun daysUntil(date: LocalDate, today: LocalDate): String =
    when (val days = ChronoUnit.DAYS.between(today, date).toInt()) {
        1 -> stringResource(R.string.when_tomorrow)
        else -> pluralStringResource(R.plurals.when_days, days, days)
    }
