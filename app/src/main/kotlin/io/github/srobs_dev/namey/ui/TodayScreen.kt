package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.NameDay
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.ui.theme.NameyTheme
import java.time.LocalDate
import java.time.MonthDay

private const val UPCOMING_COUNT = 5

@Composable
fun TodayScreen(
    today: LocalDate,
    calendar: NameDayCalendar,
    onCongratulate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenColumn(modifier) {
        Logo()
        TodayCard(calendar.on(today), onCongratulate)
        UpcomingList(
            tomorrow = calendar.on(today.plusDays(1)),
            later = calendar.upcoming(today.plusDays(2), UPCOMING_COUNT),
        )
    }
}

/** The name of the app, written with the N from its icon. */
@Composable
private fun Logo() {
    val name = stringResource(R.string.app_name)
    Box(
        Modifier.semantics {
            heading()
            contentDescription = name
        },
    ) {
        Icon(
            painter = painterResource(R.drawable.logo_letters),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
        )
        Icon(
            painter = painterResource(R.drawable.logo_flower),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
        )
    }
}

@Composable
private fun TodayCard(nameDay: NameDay, onCongratulate: () -> Unit) {
    val names = nameDay.names
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = nameDay.date.localized("EEEEdMMMM").replaceFirstChar { it.titlecase() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (names.isEmpty()) {
                Text(
                    text = stringResource(R.string.today_nobody),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Column {
                    Text(
                        text = pluralStringResource(R.plurals.today_label, names.size),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    val typography = MaterialTheme.typography
                    val style = when (names.size) {
                        1 -> typography.displayMedium
                        2, 3 -> typography.headlineMedium
                        else -> typography.titleLarge
                    }.copy(fontWeight = FontWeight.Bold)
                    names.forEachIndexed { index, name ->
                        if (index > 0) HorizontalDivider(color = LocalContentColor.current.copy(alpha = 0.24f))
                        Box(
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            SingleLineText(name.text, style)
                        }
                    }
                }
                Button(
                    onClick = onCongratulate,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        contentColor = MaterialTheme.colorScheme.primaryContainer,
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

/** Tomorrow, even when it has no names, and the next days that have some. */
@Composable
private fun UpcomingList(tomorrow: NameDay, later: List<NameDay>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(stringResource(R.string.upcoming))
        Column {
            NameDayRow(
                nameDay = tomorrow,
                date = stringResource(R.string.when_tomorrow),
                isFirst = true,
                isLast = later.isEmpty(),
            )
            later.forEachIndexed { index, nameDay ->
                NameDayRow(
                    nameDay = nameDay,
                    date = nameDay.date.localized("EEEdM"),
                    isFirst = false,
                    isLast = index == later.lastIndex,
                )
            }
        }
    }
}

@Preview(locale = "sk", heightDp = 844)
@Composable
private fun TodayScreenPreview() {
    val names = listOf(listOf("Adam", "Eva"), emptyList(), listOf("Štefan"), listOf("Filoména"))
    val calendar = NameDayCalendar(
        country = "SK",
        days = names.withIndex().associate { (i, value) -> MonthDay.of(12, 24 + i) to value },
    )
    NameyTheme {
        NameyApp(
            today = LocalDate.of(2026, 12, 24),
            calendar = calendar,
            onCongratulate = {},
            appearance = Appearance.SYSTEM,
            onAppearanceChange = {},
        )
    }
}
