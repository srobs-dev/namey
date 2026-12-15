package io.github.srobs_dev.namey.ui

import android.Manifest
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
import android.provider.Settings.EXTRA_APP_PACKAGE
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.reminder.MorningReminder
import io.github.srobs_dev.namey.widget.NameDayWidget

private const val SOURCE_URL = "https://github.com/srobs-dev/namey"

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settings = remember(context) { Settings(context) }
    var showTomorrow by remember { mutableStateOf(settings.showTomorrow) }

    ScreenColumn(modifier) {
        ScreenTitle(stringResource(R.string.tab_settings))
        Section(stringResource(R.string.settings_widget)) {
            SwitchRow(
                title = stringResource(R.string.settings_tomorrow),
                detail = stringResource(R.string.settings_tomorrow_detail),
                checked = showTomorrow,
                onChange = {
                    showTomorrow = it
                    settings.showTomorrow = it
                    NameDayWidget.refresh(context)
                },
            )
            HorizontalDivider()
            ReminderRow(settings)
        }
        Section(stringResource(R.string.settings_about)) {
            InfoRow(stringResource(R.string.settings_calendar), stringResource(R.string.settings_calendar_value))
            HorizontalDivider()
            InfoRow(stringResource(R.string.settings_version), BuildConfig.VERSION_NAME)
            HorizontalDivider()
            InfoRow(stringResource(R.string.settings_license), "GPL-3.0")
            HorizontalDivider()
            InfoRow(
                title = stringResource(R.string.settings_source),
                value = "GitHub",
                modifier = Modifier.clickable { context.openWebPage(SOURCE_URL) },
                valueColor = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ReminderRow(settings: Settings) {
    val context = LocalContext.current
    var reminder by remember { mutableStateOf(settings.morningReminder) }
    var allowed by remember { mutableStateOf(context.notificationsAllowed()) }
    var refused by remember { mutableStateOf(false) }

    // The user may have changed the permission in the phone's settings.
    LifecycleResumeEffect(context) {
        allowed = context.notificationsAllowed()
        onPauseOrDispose {}
    }

    fun save(enabled: Boolean) {
        reminder = enabled
        settings.morningReminder = enabled
        MorningReminder.schedule(context)
    }

    val permission = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        allowed = context.notificationsAllowed()
        refused = !granted
        if (granted) save(true)
    }

    SwitchRow(
        title = stringResource(R.string.settings_reminder),
        detail = stringResource(R.string.settings_reminder_detail),
        checked = reminder && allowed,
        onChange = { enabled ->
            when {
                !enabled || allowed -> save(enabled)
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else -> refused = true
            }
        },
    )
    if (!allowed && (reminder || refused)) {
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
        Switch(checked = checked, onCheckedChange = null)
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
