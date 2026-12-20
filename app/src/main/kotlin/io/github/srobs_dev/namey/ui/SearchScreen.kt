package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.CalendarInfo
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
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = remember(query, today, calendar) { calendar.search(query, today) }
    val context = LocalContext.current
    // The calendars that are off, read only when a name is not found in the others.
    val others = remember(enabled) {
        lazy { CalendarInfo.entries.filter { it !in enabled }.map { it to NameDayCalendar.load(context, it.id) } }
    }
    val elsewhere = remember(query, today, others) {
        if (query.isBlank() || matches.isNotEmpty()) {
            null
        } else {
            others.value.firstNotNullOfOrNull { (info, other) ->
                other.search(query, today).firstOrNull()?.let { Triple(info, it.names.first().text, it.date) }
            }
        }
    }
    val months = remember(today) { monthsFrom(today) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()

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
            if (query.isBlank()) {
                MonthChips(months, list) { index ->
                    scope.launch { list.scrollToItem(itemsBeforeMonth(months, index)) }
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
                query.isBlank() -> yearCalendar(months, today, calendar)

                matches.isEmpty() -> item(key = "empty") {
                    val where = stringResource(enabled.singleOrNull()?.inside ?: R.string.calendars_on_inside)
                    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Hint(stringResource(R.string.search_empty, where))
                        elsewhere?.let { (info, name, date) ->
                            Text(
                                text = stringResource(R.string.search_elsewhere, stringResource(info.inside), name, date.localized("dM")),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                else -> {
                    item(key = "results") {
                        Box(Modifier.padding(top = 16.dp, bottom = 12.dp)) {
                            SectionTitle(stringResource(R.string.search_results, matches.sumOf { it.names.size }))
                        }
                    }
                    itemsIndexed(matches) { index, match ->
                        val isToday = match.date == today
                        NameDayRow(
                            nameDay = match,
                            date = if (isToday) {
                                stringResource(R.string.tab_today)
                            } else {
                                match.date.localized("EEEdM")
                            },
                            isFirst = index == 0,
                            isLast = index == matches.lastIndex,
                            isToday = isToday,
                            detail = if (isToday) null else daysUntil(match.date, today),
                        )
                    }
                }
            }
        }
    }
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
