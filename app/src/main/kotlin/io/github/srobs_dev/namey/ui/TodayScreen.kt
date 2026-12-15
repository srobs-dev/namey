package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.NameDay
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.localized
import io.github.srobs_dev.namey.ui.theme.NameyTheme
import java.time.LocalDate
import java.time.MonthDay

private const val UPCOMING_COUNT = 5

@Composable
fun TodayScreen(today: LocalDate, calendar: NameDayCalendar, onCongratulate: () -> Unit) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Header(today)
            TodayCard(calendar.on(today), onCongratulate)
            TomorrowCard(calendar.on(today.plusDays(1)))
            UpcomingList(calendar.upcoming(today.plusDays(2), UPCOMING_COUNT))
        }
    }
}

@Composable
private fun Header(today: LocalDate) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = today.localized("EEEEdMMMM").replaceFirstChar { it.titlecase() },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun TodayCard(nameDay: NameDay, onCongratulate: () -> Unit) {
    val names = nameDay.names
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (names.isEmpty()) {
                Text(
                    text = stringResource(R.string.today_nobody),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Text(
                    text = pluralStringResource(R.plurals.today_label, names.size),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Column {
                    names.forEach { name ->
                        SingleLineText(
                            text = name,
                            style = if (names.size == 1) {
                                MaterialTheme.typography.displayMedium
                            } else {
                                MaterialTheme.typography.displaySmall
                            }.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
                Button(
                    onClick = onCongratulate,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onPrimary,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_share),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    SingleLineText(stringResource(R.string.congratulate), LocalTextStyle.current)
                }
            }
        }
    }
}

/** Shrinks the text when it is too wide, so that a word never breaks in the middle. */
@Composable
private fun SingleLineText(text: String, style: TextStyle) {
    Text(
        text = text,
        style = style,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize),
    )
}

@Composable
private fun TomorrowCard(nameDay: NameDay) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.tomorrow, nameDay.date.localized("dM")),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = nameDay.names.joinToString().ifEmpty { stringResource(R.string.nobody) },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun UpcomingList(nameDays: List<NameDay>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.upcoming),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                nameDays.forEachIndexed { index, nameDay ->
                    if (index > 0) HorizontalDivider()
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
                            text = nameDay.names.joinToString(),
                            modifier = Modifier.padding(end = 16.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = nameDay.date.localized("EEEdM"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalDate.localized(skeleton: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(this, skeleton, locale) { localized(skeleton, locale) }
}

@Preview(locale = "sk", heightDp = 844)
@Composable
private fun TodayScreenPreview() {
    val names = listOf(listOf("Adam", "Eva"), emptyList(), listOf("Štefan"), listOf("Filoména"))
    val calendar = NameDayCalendar(
        names.withIndex().associate { (i, value) -> MonthDay.of(12, 24 + i) to value },
    )
    NameyTheme {
        TodayScreen(LocalDate.of(2026, 12, 24), calendar, onCongratulate = {})
    }
}
