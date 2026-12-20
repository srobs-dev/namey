package io.github.srobs_dev.namey.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.core.content.edit
import io.github.srobs_dev.namey.R

/**
 * A calendar that comes with the app. [id] is the name of its file and is saved in the settings, so
 * it never changes. [code] is the short mark shown by its names.
 */
enum class CalendarInfo(
    val id: String,
    val code: String,
    /** "Slovenský": the calendar's name in a list. */
    @param:StringRes val title: Int,
    /** "v slovenskom kalendári": for a sentence that says where a name was found. */
    @param:StringRes val inside: Int,
) {
    SK("sk", "SK", R.string.calendar_sk, R.string.calendar_sk_inside),
    CZ("cz", "CZ", R.string.calendar_cz, R.string.calendar_cz_inside),
    ;

    companion object {
        fun find(id: String): CalendarInfo? = entries.find { it.id == id }
    }
}

/** A calendar in the user's list: on or off, in the user's order. */
data class CalendarChoice(val calendar: CalendarInfo, val on: Boolean)

/**
 * Which calendars the user chose and in what order. Nothing is chosen for the user: until the first
 * choice there is none, and the app asks for one.
 */
class Calendars(context: Context) {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /**
     * Every calendar of the app in the user's order, or null before the first choice. Calendars that
     * came with an update are added at the end, switched off.
     */
    fun choices(): List<CalendarChoice>? {
        val value = preferences.getString(KEY, null) ?: return null
        val saved = read(value)
        // Calendars that a new version no longer has are dropped. When none that was on is left, the
        // app asks again and says which ones are gone.
        val entries = value.split(",")
        val kept = entries.filter { it.length > 1 && CalendarInfo.find(it.dropLast(1)) != null }
        if (kept.size < entries.size) {
            preferences.edit {
                putString(KEY, kept.joinToString(","))
                if (saved.choices == null) putString(KEY_GONE, (gone() + saved.gone).distinct().joinToString(","))
            }
        }
        return saved.choices
    }

    /** The calendars that are on, in order, or null before the first choice. */
    fun enabled(): List<CalendarInfo>? = choices()?.filter { it.on }?.map { it.calendar }

    fun save(choices: List<CalendarChoice>) {
        require(choices.any { it.on }) { "At least one calendar stays on." }
        preferences.edit {
            putString(KEY, write(choices))
            remove(KEY_GONE)
        }
    }

    /**
     * Ids of calendars the user had chosen that are no longer in the app, until the next choice.
     * The app then says that they are gone.
     */
    fun gone(): List<String> = preferences.getString(KEY_GONE, null)?.split(",")?.filter { it.isNotEmpty() }.orEmpty()


    /** The calendar a widget shows: null for the ones that are on in the app. */
    fun forWidget(widgetId: Int): CalendarInfo? =
        preferences.getString(widgetKey(widgetId), null)?.let { id ->
            // A calendar that a later version no longer has: the widget follows the app again.
            CalendarInfo.find(id) ?: null.also { preferences.edit { remove(widgetKey(widgetId)) } }
        }

    fun setForWidget(widgetId: Int, calendar: CalendarInfo?) =
        preferences.edit {
            if (calendar == null) remove(widgetKey(widgetId)) else putString(widgetKey(widgetId), calendar.id)
        }

    fun forgetWidget(widgetId: Int) = preferences.edit { remove(widgetKey(widgetId)) }

    private fun widgetKey(widgetId: Int) = "widget_calendar_$widgetId"

    /**
     * What a saved list such as "cz+,sk-" means. [choices] has every calendar of the app in the
     * user's order, new ones at the end and off; it is null when no calendar that is on is left, or
     * before the first choice. [gone] has the ids of calendars that were on but are no longer in the app.
     */
    class Saved(val choices: List<CalendarChoice>?, val gone: List<String>)

    companion object {
        private const val KEY = "calendars"
        private const val KEY_GONE = "calendars_gone"
        private const val ON = "+"
        private const val OFF = "-"

        fun read(value: String?): Saved {
            if (value == null) return Saved(null, emptyList())
            val saved = value.split(",").filter { it.length > 1 }.map { it.dropLast(1) to it.endsWith(ON) }
            val known = saved.mapNotNull { (id, on) -> CalendarInfo.find(id)?.let { CalendarChoice(it, on) } }
            val gone = saved.filter { (id, on) -> on && CalendarInfo.find(id) == null }.map { it.first }
            if (known.none { it.on }) return Saved(null, gone)
            val added = CalendarInfo.entries.filter { info -> known.none { it.calendar == info } }
            return Saved(known + added.map { CalendarChoice(it, on = false) }, gone)
        }

        fun write(choices: List<CalendarChoice>): String =
            choices.joinToString(",") { it.calendar.id + if (it.on) ON else OFF }
    }
}
