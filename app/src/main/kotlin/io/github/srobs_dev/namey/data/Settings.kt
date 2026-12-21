package io.github.srobs_dev.namey.data

import android.content.Context
import androidx.core.content.edit
import java.time.LocalTime

enum class Appearance { SYSTEM, LIGHT, DARK }

/** The look of the app and the widgets. Words and layout stay the same in each one. */
enum class Theme { BLUE, NEON, BITCOIN, PASTEL, FOREST, MOUNTAINS }

/** When the reminder comes: never, only for names with a star, or every day. */
enum class ReminderMode { OFF, STARRED, DAILY }

/** How a widget that shows several calendars orders their names. */
enum class WidgetOrder {
    /** One name from each calendar, then again. */
    TURNS,

    /** All names of the first calendar, then the next one. */
    CALENDARS,
}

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

    /**
     * Whether the larger widget [widgetId] also shows tomorrow's names. Widgets placed before this was
     * a widget's own setting keep what the app's setting was.
     */
    fun showTomorrow(widgetId: Int): Boolean =
        preferences.getBoolean("widget_tomorrow_$widgetId", preferences.getBoolean("show_tomorrow", true))

    fun setShowTomorrow(widgetId: Int, value: Boolean) =
        preferences.edit { putBoolean("widget_tomorrow_$widgetId", value) }

    fun widgetOrder(widgetId: Int): WidgetOrder {
        val name = preferences.getString("widget_order_$widgetId", null)
        return WidgetOrder.entries.find { it.name == name } ?: WidgetOrder.TURNS
    }

    fun setWidgetOrder(widgetId: Int, value: WidgetOrder) =
        preferences.edit { putString("widget_order_$widgetId", value.name) }

    fun forgetWidget(widgetId: Int) =
        preferences.edit {
            remove("widget_tomorrow_$widgetId")
            remove("widget_order_$widgetId")
        }

    /** Before there were names with a star, the reminder was on or off and came every day. */
    var reminderMode: ReminderMode
        get() {
            val name = preferences.getString("reminder_mode", null)
            return ReminderMode.entries.find { it.name == name }
                ?: if (preferences.getBoolean("daily_reminder", false)) ReminderMode.DAILY else ReminderMode.OFF
        }
        set(value) = preferences.edit { putString("reminder_mode", value.name) }

    /** How many days before their name day the reminder also tells about names with a star: 0, 1, 3 or 7. */
    var starredAhead: Int
        get() = preferences.getInt("starred_ahead", 1)
        set(value) = preferences.edit { putInt("starred_ahead", value) }

    /** Whether the user knows that a tap on a day opens it: closed the hint or tapped a day. */
    var dayHintDone: Boolean
        get() = preferences.getBoolean("day_hint_done", false)
        set(value) = preferences.edit { putBoolean("day_hint_done", value) }

    var reminderTime: LocalTime
        get() = LocalTime.ofSecondOfDay(preferences.getInt("reminder_time", DEFAULT_REMINDER_TIME).toLong())
        set(value) = preferences.edit { putInt("reminder_time", value.toSecondOfDay()) }

    private companion object {
        const val DEFAULT_REMINDER_TIME = 8 * 60 * 60
    }
}
