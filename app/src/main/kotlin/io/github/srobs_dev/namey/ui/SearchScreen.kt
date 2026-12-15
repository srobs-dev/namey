package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.data.NameMatch
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun SearchScreen(today: LocalDate, calendar: NameDayCalendar, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = remember(query, today, calendar) { calendar.search(query, today) }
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
                    Box(Modifier.padding(top = 16.dp)) { Hint(stringResource(R.string.search_empty)) }
                }

                else -> item(key = "results") {
                    Box(Modifier.padding(top = 16.dp)) {
                        Section(stringResource(R.string.search_results, matches.size)) {
                            matches.forEachIndexed { index, match ->
                                if (index > 0) HorizontalDivider()
                                MatchRow(match, today)
                            }
                        }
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
        shape = RoundedCornerShape(16.dp),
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
private fun MatchRow(match: NameMatch, today: LocalDate) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.padding(end = 16.dp)) {
            SingleLineText(
                text = match.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = daysUntil(match.date, today),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = match.date.localized("dM"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun daysUntil(date: LocalDate, today: LocalDate): String =
    when (val days = ChronoUnit.DAYS.between(today, date).toInt()) {
        0 -> stringResource(R.string.when_today)
        1 -> stringResource(R.string.when_tomorrow)
        else -> pluralStringResource(R.plurals.when_days, days, days)
    }
