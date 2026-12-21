package io.github.srobs_dev.namey.data

import android.content.Context
import androidx.core.content.edit
import java.time.MonthDay

/**
 * The names the user gave a star. They are kept with the other settings, so they move to a new phone
 * but never to a cloud backup.
 */
class Stars(context: Context) {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun all(): Set<Star> = preferences.getStringSet(KEY, emptySet()).orEmpty().mapNotNullTo(mutableSetOf(), Star::read)

    /** Gives [name] on [day] a star, or takes it away. */
    fun set(name: Name, day: MonthDay, starred: Boolean) {
        val star = Star(day, name.text)
        save(if (starred) all() + star else all() - star)
    }

    /**
     * Keeps the stars in step with the calendars of a new version, which [calendar] holds, on and off.
     * See [cleaned].
     */
    fun clean(calendar: NameDayCalendar) {
        val stars = all()
        val kept = cleaned(stars, calendar)
        if (kept != stars) save(kept)
    }

    private fun save(stars: Set<Star>) = preferences.edit { putStringSet(KEY, stars.mapTo(mutableSetOf()) { it.write() }) }

    companion object {
        private const val KEY = "stars"

        /**
         * A star stays where its name still is in some calendar. When a new version moved the name to
         * exactly one other day, the star moves with it; otherwise the star is dropped.
         */
        fun cleaned(stars: Set<Star>, calendar: NameDayCalendar): Set<Star> =
            stars.mapNotNullTo(mutableSetOf()) { star ->
                if (calendar.has(star.day, star.text)) star
                else calendar.daysOf(star.text).singleOrNull()?.let { star.copy(day = it) }
            }
    }
}
