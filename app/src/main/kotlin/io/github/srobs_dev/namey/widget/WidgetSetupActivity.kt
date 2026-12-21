package io.github.srobs_dev.namey.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.CalendarInfo
import io.github.srobs_dev.namey.data.Calendars
import io.github.srobs_dev.namey.data.Language
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.data.WidgetOrder
import io.github.srobs_dev.namey.ui.RadioRow
import io.github.srobs_dev.namey.ui.ScreenColumn
import io.github.srobs_dev.namey.ui.ScreenTitle
import io.github.srobs_dev.namey.ui.Section
import io.github.srobs_dev.namey.ui.theme.LocalLook
import io.github.srobs_dev.namey.ui.theme.ThemedDivider
import io.github.srobs_dev.namey.ui.theme.NameyTheme

/**
 * Sets up a widget: the calendars it shows (the ones chosen in the app, or one particular calendar),
 * the order of names from several calendars, and whether the large widget shows tomorrow's names.
 * Opens when the widget is added, and on Android 12 and newer also from the widget's settings on the home screen.
 */
class WidgetSetupActivity : ComponentActivity() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(Language.apply(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Going back saves nothing: a placed widget stays as it was, and a new one is not added.
        setResult(RESULT_CANCELED, result(widgetId))
        // Only this app's own widgets.
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider
        if (provider != ComponentName(this, NameDayWidget::class.java)) {
            finish()
            return
        }

        val settings = Settings(this)
        val calendars = Calendars(this)
        val enabled = calendars.enabled()
        setContent {
            val dark = when (settings.appearance) {
                Appearance.SYSTEM -> isSystemInDarkTheme()
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            DisposableEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(bars, bars)
                onDispose {}
            }
            var chosen by rememberSaveable { mutableStateOf(calendars.forWidget(widgetId)?.id) }
            var order by rememberSaveable { mutableStateOf(settings.widgetOrder(widgetId)) }
            var tomorrow by rememberSaveable { mutableStateOf(settings.showTomorrow(widgetId)) }
            NameyTheme(settings.theme, dark) {
                Scaffold { padding ->
                    ScreenColumn(Modifier.padding(padding).consumeWindowInsets(padding)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ScreenTitle(stringResource(R.string.widget_setup_title))
                            Text(
                                text = stringResource(R.string.widget_setup_text),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Section(stringResource(R.string.settings_calendars)) {
                            Column(Modifier.selectableGroup()) {
                                RadioRow(
                                    text = stringResource(R.string.widget_setup_app),
                                    detail = stringResource(R.string.widget_setup_app_detail, enabledNames(enabled)),
                                    selected = chosen == null,
                                    onSelect = { chosen = null },
                                )
                                CalendarInfo.entries.forEach {
                                    ThemedDivider(LocalLook.current)
                                    RadioRow(
                                        text = stringResource(R.string.widget_setup_one, stringResource(it.title)),
                                        detail = stringResource(R.string.widget_setup_one_detail),
                                        selected = chosen == it.id,
                                        onSelect = { chosen = it.id },
                                    )
                                }
                            }
                        }
                        Section(stringResource(R.string.widget_setup_order)) {
                            val byApp = chosen == null
                            Column(Modifier.selectableGroup().alpha(if (byApp) 1f else 0.45f)) {
                                WidgetOrder.entries.forEachIndexed { index, it ->
                                    if (index > 0) ThemedDivider(LocalLook.current)
                                    RadioRow(
                                        text = stringResource(
                                            if (it == WidgetOrder.TURNS) R.string.widget_order_turns else R.string.widget_order_calendars,
                                        ),
                                        selected = it == order,
                                        onSelect = { if (byApp) order = it },
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.widget_order_note),
                                modifier = Modifier.padding(bottom = 12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Section(stringResource(R.string.widget_setup_more)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .toggleable(value = tomorrow, role = Role.Switch) { tomorrow = it }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_tomorrow),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_tomorrow_detail),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(checked = tomorrow, onCheckedChange = null)
                            }
                        }
                        Text(
                            text = stringResource(R.string.widget_setup_later),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = ::finish,
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                shape = LocalLook.current.buttonShape,
                            ) {
                                Text(stringResource(R.string.cancel))
                            }
                            Button(
                                onClick = {
                                    calendars.setForWidget(widgetId, chosen?.let(CalendarInfo::find))
                                    settings.setWidgetOrder(widgetId, order)
                                    settings.setShowTomorrow(widgetId, tomorrow)
                                    NameDayWidget.update(this@WidgetSetupActivity, widgetId)
                                    setResult(RESULT_OK, result(widgetId))
                                    finish()
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                shape = LocalLook.current.buttonShape,
                            ) {
                                Text(stringResource(R.string.done))
                            }
                        }
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun enabledNames(enabled: List<CalendarInfo>?): String =
        enabled?.map { stringResource(it.title) }?.joinToString()
            ?: stringResource(R.string.widget_setup_app_none)

    private fun result(widgetId: Int) = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
}
