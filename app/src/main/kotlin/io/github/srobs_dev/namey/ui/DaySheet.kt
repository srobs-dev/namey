package io.github.srobs_dev.namey.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.CalendarInfo
import io.github.srobs_dev.namey.data.Name
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.ui.theme.LocalLook
import io.github.srobs_dev.namey.ui.theme.ThemedDivider
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId

/**
 * The names of one day: each can get a star, and chosen ones can go to the phone's calendar.
 * Opened from a day found in a calendar that is off ([off]), it also lists that calendar's other names.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaySheet(
    date: LocalDate,
    off: String?,
    today: LocalDate,
    calendar: NameDayCalendar,
    onStar: (Name, MonthDay, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val day = MonthDay.from(date)
    val current = calendar.on(date).names
    val offNames = off?.let { calendar.offNames(date, it) }.orEmpty()
    // A name stays while the sheet is open, also when it is shown only for its star and loses it.
    val seen = remember(date, off) { LinkedHashMap<String, Name>() }
    (current + offNames).forEach { seen[it.key()] = it }
    val shownKeys = (current + offNames).mapTo(mutableSetOf()) { it.key() }
    val names = current + seen.filterKeys { it !in shownKeys }.values.map { it.copy(starred = false) }
    // The order stays while the sheet is open, so that a name does not jump away from the finger.
    var order by rememberSaveable(date, off) { mutableStateOf((names + offNames).map { it.key() }) }
    val all = (names + offNames).sortedBy { order.indexOf(it.key()).let { i -> if (i < 0) Int.MAX_VALUE else i } }
    if (all.any { it.key() !in order }) order = all.map { it.key() }
    // Names stay in their part of the sheet when they get a star.
    val offKeys by rememberSaveable(date, off) { mutableStateOf(offNames.map { it.key() }) }
    var exporting by rememberSaveable(date, off) { mutableStateOf(false) }
    var chosen by rememberSaveable(date, off) { mutableStateOf(names.filter { it.starred }.map { it.key() }) }
    val context = LocalContext.current
    val colors = LocalLook.current.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = date.localized("EEEEdMMMM").replaceFirstChar { it.titlecase() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = whenText(date, today),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
            )
            val shownOn = all.filter { it.key() !in offKeys }
            val shownOff = all.filter { it.key() in offKeys }
            if (!exporting) {
                NameList(shownOn, day, onStar)
                if (off != null && shownOff.isNotEmpty()) {
                    val info = CalendarInfo.entries.find { it.code == off }
                    Text(
                        text = stringResource(R.string.day_off_calendar, info?.let { stringResource(it.title) } ?: off),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    NameList(shownOff, day, onStar)
                    Text(
                        text = stringResource(R.string.day_off_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                }
                if (all.isEmpty()) {
                    Text(stringResource(R.string.nobody), color = colors.muted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = LocalLook.current.buttonShape,
                    ) { Text(stringResource(R.string.close)) }
                    Button(
                        onClick = {
                            chosen = all.filter { it.starred }.map { it.key() }
                            exporting = true
                        },
                        enabled = all.isNotEmpty(),
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = LocalLook.current.buttonShape,
                    ) { Text(stringResource(R.string.day_add_to_calendar), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
            } else {
                Text(stringResource(R.string.export_choose), style = MaterialTheme.typography.bodyMedium)
                Column {
                    all.forEachIndexed { index, name ->
                        if (index > 0) ThemedDivider(LocalLook.current)
                        val on = name.key() in chosen
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .toggleable(on, role = Role.Checkbox) {
                                    chosen = if (it) all.map { n -> n.key() }.filter { k -> k in chosen || k == name.key() } else chosen - name.key()
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = on, onCheckedChange = null)
                            NameText(name, MaterialTheme.typography.bodyLarge, Modifier.padding(start = 12.dp))
                        }
                    }
                }
                val selected = all.filter { it.key() in chosen }
                val several = LocalShowCodes.current
                val title = if (selected.isEmpty()) null else eventTitle(context, selected, several)
                // The same lines always, so that nothing moves when names are chosen.
                Column {
                    Text(
                        text = title?.let { stringResource(R.string.export_event, it) } ?: stringResource(R.string.export_no_name),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.export_every_year, date.localized("dMMMM")),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                    Text(
                        text = stringResource(R.string.export_repeat_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { exporting = false },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = LocalLook.current.buttonShape,
                    ) { Text(stringResource(R.string.back)) }
                    Button(
                        onClick = { if (title != null && openCalendar(context, date, title)) onDismiss() },
                        enabled = title != null,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = LocalLook.current.buttonShape,
                    ) { Text(stringResource(R.string.export_open), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

/** The same name can be on the day twice, from a calendar that is on and from one that is off. */
private fun Name.key() = text + "|" + countries.joinToString(",")

@Composable
private fun NameList(names: List<Name>, day: MonthDay, onStar: (Name, MonthDay, Boolean) -> Unit) {
    Column {
        names.forEachIndexed { index, name ->
            if (index > 0) ThemedDivider(LocalLook.current)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NameText(name.copy(starred = false), MaterialTheme.typography.titleMedium, Modifier.weight(1f))
                val label = stringResource(if (name.starred) R.string.star_remove else R.string.star_add, name.text)
                IconToggleButton(checked = name.starred, onCheckedChange = { onStar(name, day, it) }) {
                    Icon(
                        painter = painterResource(if (name.starred) R.drawable.ic_star else R.drawable.ic_star_outline),
                        contentDescription = label,
                        tint = if (name.starred) LocalLook.current.colors.star else LocalLook.current.colors.muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun whenText(date: LocalDate, today: LocalDate): String {
    val days = java.time.temporal.ChronoUnit.DAYS.between(today, date).toInt()
    return when (days) {
        0 -> stringResource(R.string.when_today)
        1 -> stringResource(R.string.when_tomorrow)
        else -> androidx.compose.ui.res.pluralStringResource(R.plurals.when_days, days, days)
    }
}

/** "Name day: Šárka (CZ), Peter", in the language of the app, with codes by the one rule. */
fun eventTitle(context: Context, names: List<Name>, severalCalendars: Boolean): String =
    context.getString(
        R.string.export_title,
        names.joinToString { if (it.showsCodes(severalCalendars)) "${it.text} (${it.countries.joinToString()})" else it.text },
    )

/** Opens the phone's calendar with a new all-day event on [date] that comes back every year. */
private fun openCalendar(context: Context, date: LocalDate, title: String): Boolean {
    // Local midnight, and the end on the same day: calendar apps take the day of each in the phone's
    // time zone, and an end on the next day made the event two days long in some of them.
    val start = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val intent = Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, title)
        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start)
        .putExtra(CalendarContract.Events.RRULE, "FREQ=YEARLY")
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.export_no_app, Toast.LENGTH_LONG).show()
        false
    }
}
