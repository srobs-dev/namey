package io.github.srobs_dev.namey.data

import android.content.Context
import androidx.core.content.edit
import java.time.LocalTime

enum class Appearance { SYSTEM, LIGHT, DARK }

/** The look of the app and the widgets. Words and layout stay the same in each one. */
enum class Theme { BLUE, NEON, BITCOIN, PASTEL, FOREST, MOUNTAINS }

class Settings(context: Context) {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var appearance: Appearance
        get() {
            val name = preferences.getString("appearance", null)
            return Appearance.entries.find { it.name == name } ?: Appearance.SYSTEM
        }
        set(value) = preferences.edit { putString("appearance", value.name) }

    var theme: Theme
        get() {
            val name = preferences.getString("theme", null)
            return Theme.entries.find { it.name == name } ?: Theme.BLUE
        }
        set(value) = preferences.edit { putString("theme", value.name) }

    /** Whether the larger widget also shows tomorrow's names. */
    var showTomorrow: Boolean
        get() = preferences.getBoolean("show_tomorrow", true)
        set(value) = preferences.edit { putBoolean("show_tomorrow", value) }

    var dailyReminder: Boolean
        get() = preferences.getBoolean("daily_reminder", false)
        set(value) = preferences.edit { putBoolean("daily_reminder", value) }

    var reminderTime: LocalTime
        get() = LocalTime.ofSecondOfDay(preferences.getInt("reminder_time", DEFAULT_REMINDER_TIME).toLong())
        set(value) = preferences.edit { putInt("reminder_time", value.toSecondOfDay()) }

    private companion object {
        const val DEFAULT_REMINDER_TIME = 8 * 60 * 60
    }
}
