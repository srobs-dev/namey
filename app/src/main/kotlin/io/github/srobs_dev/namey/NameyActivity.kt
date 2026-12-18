package io.github.srobs_dev.namey

import android.app.UiModeManager
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.reminder.DailyReminder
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
        val calendar = NameDayCalendar.load(this)
        val settings = Settings(this)
        setContent {
            var appearance by remember { mutableStateOf(settings.appearance) }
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
            NameyTheme(theme, darkTheme) {
                NameyApp(
                    today = today,
                    calendar = calendar,
                    onCongratulate = ::shareCongratulation,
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
                )
            }
        }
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
