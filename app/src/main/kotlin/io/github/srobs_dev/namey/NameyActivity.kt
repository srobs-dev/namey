package io.github.srobs_dev.namey

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.CalendarInfo
import io.github.srobs_dev.namey.data.CalendarChoice
import io.github.srobs_dev.namey.data.Calendars
import io.github.srobs_dev.namey.data.Language
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.data.Stars
import io.github.srobs_dev.namey.reminder.DailyReminder
import io.github.srobs_dev.namey.ui.ChooseCalendarsScreen
import io.github.srobs_dev.namey.ui.NameyApp
import io.github.srobs_dev.namey.ui.theme.NameyTheme
import io.github.srobs_dev.namey.widget.NameDayWidget
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class NameyActivity : ComponentActivity() {
    private var today by mutableStateOf(LocalDate.now())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = Settings(this)
        val calendars = Calendars(this)
        val starStore = Stars(this)
        // A new version may have moved or dropped names that have a star.
        starStore.clean(NameDayCalendar.load(this, CalendarInfo.entries.map { it.id }))
        setContent {
            var appearance by remember { mutableStateOf(settings.appearance) }
            var choices by remember { mutableStateOf(calendars.choices()) }
            val gone = remember { calendars.gone() }
            val enabled = choices?.filter { it.on }?.map { it.calendar }
            val base = remember(enabled) { enabled?.let { list -> NameDayCalendar.load(this, list.map { it.id }) } }
            val others = remember(enabled) {
                enabled?.let { list -> CalendarInfo.entries.filter { it !in list }.map { NameDayCalendar.load(this, it.id) } }
            }
            var stars by remember { mutableStateOf(starStore.all()) }
            val calendar = remember(base, others, stars) { base?.with(stars, others.orEmpty()) }
            var theme by remember { mutableStateOf(settings.theme) }
            val darkTheme = when (appearance) {
                Appearance.SYSTEM -> isSystemInDarkTheme()
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            // Keeps the icons in the system bars readable. Android asks again after the phone's theme
            // changes, so the answer has to be the latest one.
            val latestDarkTheme by rememberUpdatedState(darkTheme)
            DisposableEffect(darkTheme) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { latestDarkTheme }
                enableEdgeToEdge(bars, bars)
                onDispose {}
            }
            // The app may stay open past midnight.
            LaunchedEffect(today) {
                val tomorrow = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
                delay(Duration.between(Instant.now(), tomorrow).toMillis() + 1)
                today = LocalDate.now()
            }
            val chooseCalendars: (List<CalendarChoice>) -> Unit = {
                choices = it
                calendars.save(it)
                NameDayWidget.refresh(this)
            }
            NameyTheme(theme, darkTheme) {
                if (calendar == null || enabled == null) {
                    Scaffold { padding ->
                        ChooseCalendarsScreen(
                            gone = gone,
                            onDone = chooseCalendars,
                            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                        )
                    }
                    return@NameyTheme
                }
                NameyApp(
                    today = today,
                    calendar = calendar,
                    enabled = enabled,
                    onCongratulate = ::shareCongratulation,
                    onStar = { name, day, starred ->
                        starStore.set(name, day, starred)
                        stars = starStore.all()
                        NameDayWidget.refresh(this)
                    },
                    appearance = appearance,
                    onAppearanceChange = {
                        appearance = it
                        settings.appearance = it
                        setLaunchScreen(it)
                        NameDayWidget.refresh(this)
                    },
                    theme = theme,
                    onThemeChange = {
                        theme = it
                        settings.theme = it
                        NameDayWidget.refresh(this)
                    },
                    calendars = choices.orEmpty(),
                    onCalendarsChange = chooseCalendars,
                    language = Language.current(this),
                    onLanguageChange = {
                        Language.choose(this, it)
                        // Android 13 and newer restart the screen by themselves.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            NameDayWidget.refresh(this)
                            recreate()
                        }
                    },
                )
            }
        }
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(Language.apply(base))
    }

    override fun onResume() {
        super.onResume()
        // The app may have been left open since yesterday.
        today = LocalDate.now()
        // Android drops the alarms when someone force-stops the app, so opening it sets them again.
        NameDayWidget.refresh(this)
        DailyReminder.schedule(this)
    }

    /** The launch screen is drawn by Android, which has to be told about the choice. */
    private fun setLaunchScreen(appearance: Appearance) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        getSystemService(UiModeManager::class.java).setApplicationNightMode(
            when (appearance) {
                Appearance.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                Appearance.LIGHT -> UiModeManager.MODE_NIGHT_NO
                Appearance.DARK -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }

    private fun shareCongratulation() {
        val message = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, getString(R.string.congratulation_text))
        startActivity(Intent.createChooser(message, null))
    }
}
