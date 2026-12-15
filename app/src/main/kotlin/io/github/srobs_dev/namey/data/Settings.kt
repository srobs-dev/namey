package io.github.srobs_dev.namey.data

import android.content.Context
import androidx.core.content.edit

class Settings(context: Context) {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Whether the larger widget also shows tomorrow's names. */
    var showTomorrow: Boolean
        get() = preferences.getBoolean("show_tomorrow", true)
        set(value) = preferences.edit { putBoolean("show_tomorrow", value) }

    var morningReminder: Boolean
        get() = preferences.getBoolean("morning_reminder", false)
        set(value) = preferences.edit { putBoolean("morning_reminder", value) }
}
