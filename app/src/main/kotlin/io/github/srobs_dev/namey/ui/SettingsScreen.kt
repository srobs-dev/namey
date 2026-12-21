package io.github.srobs_dev.namey.ui

import android.Manifest
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
import android.provider.Settings.EXTRA_APP_PACKAGE
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.srobs_dev.namey.BuildConfig
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.AppIcon
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.CalendarChoice
import io.github.srobs_dev.namey.data.Language
import io.github.srobs_dev.namey.data.ReminderMode
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.data.Stars
import io.github.srobs_dev.namey.data.Theme
import io.github.srobs_dev.namey.ui.theme.LocalLook
import io.github.srobs_dev.namey.ui.theme.ThemedDivider
import io.github.srobs_dev.namey.reminder.DailyReminder
import io.github.srobs_dev.namey.widget.NameDayWidget
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val SOURCE_URL = "https://github.com/srobs-dev/namey"

@Composable
fun SettingsScreen(
    appearance: Appearance,
    onAppearanceChange: (Appearance) -> Unit,
    theme: Theme,
    onThemeChange: (Theme) -> Unit,
    calendars: List<CalendarChoice>,
    onCalendarsChange: (List<CalendarChoice>) -> Unit,
    language: Language,
    onLanguageChange: (Language) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = LocalLook.current
    val context = LocalContext.current
    val settings = remember(context) { Settings(context) }
    var showSupport by rememberSaveable { mutableStateOf(false) }

    ScreenColumn(modifier) {
        ScreenTitle(stringResource(R.string.tab_settings))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Section(stringResource(R.string.settings_calendars)) {
                CalendarList(calendars, switches = true, onChange = onCalendarsChange)
            }
            CalendarNote(stringResource(R.string.settings_calendars_note), Modifier.padding(horizontal = 4.dp))
        }
        Section(stringResource(R.string.settings_reminders)) {
            ReminderRows(settings)
        }
        Section(stringResource(R.string.settings_widget)) {
            Text(
                text = stringResource(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        R.string.settings_widget_hint
                    } else {
                        R.string.settings_widget_hint_old
                    },
                ),
                modifier = Modifier.padding(vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Section(stringResource(R.string.settings_theme)) {
            ThemePicker(theme, onThemeChange)
            ThemedDivider(look)
            AppIconRow()
        }
        Section(stringResource(R.string.settings_appearance)) {
            Column(Modifier.selectableGroup()) {
                Appearance.entries.forEach {
                    AppearanceRow(it, selected = it == appearance, onSelect = { onAppearanceChange(it) })
                }
            }
        }
        Section(stringResource(R.string.settings_language)) {
            Column(Modifier.selectableGroup()) {
                Language.entries.forEach {
                    RadioRow(stringResource(it.title), selected = it == language, onSelect = { onLanguageChange(it) })
                }
            }
        }
        Section(stringResource(R.string.settings_about)) {
            InfoRow(stringResource(R.string.settings_version), BuildConfig.VERSION_NAME)
            ThemedDivider(look)
            InfoRow(stringResource(R.string.settings_license), "MIT")
            ThemedDivider(look)
            InfoRow(
                title = stringResource(R.string.settings_source),
                value = "GitHub",
                modifier = Modifier.clickable { context.openWebPage(SOURCE_URL) },
                valueColor = MaterialTheme.colorScheme.primary,
            )
            ThemedDivider(look)
            SupportRow(onClick = { showSupport = true })
        }
    }
    if (showSupport) SupportDialog(onDismiss = { showSupport = false })
}

/** The days ahead that the reminder can tell about names with a star. */
private val AHEAD = listOf(0, 1, 3, 7)

@Composable
private fun aheadText(days: Int): String = stringResource(
    when (days) {
        0 -> R.string.reminder_ahead_none
        1 -> R.string.reminder_ahead_1
        3 -> R.string.reminder_ahead_3
        else -> R.string.reminder_ahead_7
    },
)

@Composable
private fun modeText(mode: ReminderMode): String = stringResource(
    when (mode) {
        ReminderMode.OFF -> R.string.reminder_mode_off
        ReminderMode.STARRED -> R.string.reminder_mode_starred
        ReminderMode.DAILY -> R.string.reminder_mode_daily
    },
)

@Composable
private fun modeDetail(mode: ReminderMode): String = stringResource(
    when (mode) {
        ReminderMode.OFF -> R.string.reminder_mode_off_detail
        ReminderMode.STARRED -> R.string.reminder_mode_starred_detail
        ReminderMode.DAILY -> R.string.reminder_mode_daily_detail
    },
)

/** The reminder: when it comes, at what time, and how early for names with a star. Always all three rows. */
@Composable
private fun ReminderRows(settings: Settings) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(settings.reminderMode) }
    var allowed by remember { mutableStateOf(context.notificationsAllowed()) }
    var refused by remember { mutableStateOf(false) }
    var time by remember { mutableStateOf(settings.reminderTime) }
    var ahead by remember { mutableIntStateOf(settings.starredAhead) }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var wanted by rememberSaveable { mutableStateOf<ReminderMode?>(null) }
    val starredCount = remember { Stars(context).all().distinctBy { it.day to it.text }.size }

    // The user may have changed the permission in the phone's settings.
    LifecycleResumeEffect(context) {
        allowed = context.notificationsAllowed()
        onPauseOrDispose {}
    }

    fun save(value: ReminderMode) {
        mode = value
        settings.reminderMode = value
        DailyReminder.schedule(context)
    }

    val permission = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        allowed = context.notificationsAllowed()
        refused = !granted
        if (granted) wanted?.let(::save)
        wanted = null
    }

    fun choose(value: ReminderMode) {
        when {
            value == ReminderMode.OFF || allowed -> save(value)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                wanted = value
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> refused = true
        }
    }

    val shown = if (allowed) mode else ReminderMode.OFF
    val on = shown != ReminderMode.OFF
    ChoiceRow(
        title = stringResource(R.string.settings_reminder),
        value = modeText(shown),
        stacked = true,
        detail = if (shown == ReminderMode.STARRED) {
            if (starredCount == 0) {
                stringResource(R.string.reminder_starred_none)
            } else {
                pluralStringResource(R.plurals.reminder_starred_count, starredCount, starredCount)
            }
        } else {
            modeDetail(shown)
        },
        onClick = { dialog = "mode" },
    )
    ThemedDivider(LocalLook.current)
    ChoiceRow(
        title = stringResource(R.string.settings_reminder_time),
        value = time.localized(),
        enabled = on,
        onClick = { dialog = "time" },
    )
    ThemedDivider(LocalLook.current)
    ChoiceRow(
        title = stringResource(R.string.settings_reminder_ahead),
        value = aheadText(ahead),
        enabled = on,
        onClick = { dialog = "ahead" },
    )
    when (dialog) {
        "time" -> TimeDialog(
            initial = time,
            onDismiss = { dialog = null },
            onChoose = {
                dialog = null
                time = it
                settings.reminderTime = it
                DailyReminder.schedule(context)
            },
        )

        "mode" -> ChoiceDialog(
            title = stringResource(R.string.settings_reminder),
            options = ReminderMode.entries,
            selected = shown,
            text = { modeText(it) },
            detail = { modeDetail(it) },
            onDismiss = { dialog = null },
            onChoose = {
                dialog = null
                choose(it)
            },
        )

        "ahead" -> ChoiceDialog(
            title = stringResource(R.string.settings_reminder_ahead),
            options = AHEAD,
            selected = ahead,
            text = { aheadText(it) },
            note = stringResource(R.string.reminder_ahead_note),
            onDismiss = { dialog = null },
            onChoose = {
                dialog = null
                ahead = it
                settings.starredAhead = it
            },
        )
    }
    if (!allowed && (mode != ReminderMode.OFF || refused)) {
        Text(
            text = stringResource(R.string.settings_reminder_blocked),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        TextButton(
            onClick = {
                context.startActivity(
                    Intent(ACTION_APP_NOTIFICATION_SETTINGS).putExtra(EXTRA_APP_PACKAGE, context.packageName),
                )
            },
        ) {
            Text(stringResource(R.string.settings_reminder_open))
        }
    }
}

/** A setting with its value; greyed when it does not apply now. */
@Composable
private fun ChoiceRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    detail: String? = null,
    enabled: Boolean = true,
    stacked: Boolean = false,
) {
    val alpha = if (enabled) 1f else 0.45f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(alpha)
            .padding(vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.Center,
    ) {
        if (stacked) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    modifier = Modifier.padding(end = 16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    text: @Composable (T) -> String,
    onDismiss: () -> Unit,
    onChoose: (T) -> Unit,
    detail: (@Composable (T) -> String)? = null,
    note: String? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup()) {
                options.forEach {
                    RadioRow(text(it), selected = it == selected, onSelect = { onChoose(it) }, detail = detail?.invoke(it))
                }
                if (note != null) {
                    Text(
                        text = note,
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Follows the phone's choice between the 12-hour and the 24-hour clock. */
@Composable
private fun LocalTime.localized(): String =
    format(if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm")

@Composable
private fun LocalTime.format(skeleton: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
}

@Composable
private fun TimeDialog(initial: LocalTime, onDismiss: () -> Unit, onChoose: (LocalTime) -> Unit) {
    var hour by rememberSaveable { mutableIntStateOf(initial.hour) }
    var minute by rememberSaveable { mutableIntStateOf(initial.minute) }
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val hours = List(24) {
        if (is24Hour) "%02d".format(it) else LocalTime.of(it, 0).format("h")
    }
    val minutes = List(60) { "%02d".format(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reminder_time)) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Wheel(
                    values = hours,
                    initial = hour,
                    description = stringResource(R.string.settings_reminder_hour),
                    width = if (is24Hour) 88.dp else 120.dp,
                    onSelect = { hour = it },
                )
                Text(":", style = MaterialTheme.typography.headlineMedium)
                Wheel(
                    values = minutes,
                    initial = minute,
                    description = stringResource(R.string.settings_reminder_minute),
                    width = 88.dp,
                    onSelect = { minute = it },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onChoose(LocalTime.of(hour, minute)) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
@Composable
private fun AppearanceRow(appearance: Appearance, selected: Boolean, onSelect: () -> Unit) {
    RadioRow(
        text = stringResource(
            when (appearance) {
                Appearance.SYSTEM -> R.string.settings_appearance_system
                Appearance.LIGHT -> R.string.settings_appearance_light
                Appearance.DARK -> R.string.settings_appearance_dark
            },
        ),
        selected = selected,
        onSelect = onSelect,
    )
}

@Composable
fun RadioRow(text: String, selected: Boolean, onSelect: () -> Unit, detail: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun Context.openWebPage(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // The phone has no browser.
    }
}

private fun Context.notificationsAllowed(): Boolean =
    getSystemService(NotificationManager::class.java).areNotificationsEnabled()

@Composable
private fun SwitchRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    hyphens = Hyphens.Auto,
                    lineBreak = LineBreak.Paragraph,
                ),
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (LocalLook.current.theme == Theme.BLUE) {
            Switch(checked = checked, onCheckedChange = null)
        } else {
            ThemedSwitch(checked)
        }
    }
}

@Composable
private fun InfoRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(end = 16.dp),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
        )
    }
}

@Composable
private fun SupportRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.support_title),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
        )
        // The title says it all; the icons only show which ways there are.
        listOf(R.drawable.ic_lightning, R.drawable.ic_bitcoin).forEach {
            Icon(painterResource(it), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun AppIconRow() {
    val context = LocalContext.current
    var icon by remember { mutableStateOf(AppIcon.current(context)) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    InfoRow(
        title = stringResource(R.string.settings_icon),
        value = stringResource(icon.label),
        modifier = Modifier.clickable { choosing = true },
        valueColor = MaterialTheme.colorScheme.primary,
    )
    if (choosing) {
        AppIconDialog(
            initial = icon,
            onDismiss = { choosing = false },
            onChoose = {
                choosing = false
                if (it != icon) {
                    icon = it
                    AppIcon.choose(context, it)
                }
            },
        )
    }
}
