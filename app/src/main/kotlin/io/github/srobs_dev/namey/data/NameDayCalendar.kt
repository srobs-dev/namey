package io.github.srobs_dev.namey.data

import android.content.Context
import org.json.JSONObject
import java.text.Normalizer
import java.time.LocalDate
import java.time.MonthDay
import java.util.Locale

/**
 * A name and the countries that celebrate it on the same day, in the order of their calendars.
 * [starred] when the user gave it a star, [off] when one of its countries is a calendar that is off.
 */
data class Name(
    val text: String,
    val countries: Set<String>,
    val starred: Boolean = false,
    val off: Boolean = false,
) {
    /**
     * Whether the name shows the codes of its calendars. The one rule for the app, the widgets and the
     * reminder: with two or more calendars on, or when the name comes from a calendar that is off.
     */
    fun showsCodes(severalCalendars: Boolean): Boolean = severalCalendars || off
}

data class NameDay(val date: LocalDate, val names: List<Name>)

/**
 * A star that the user gave to [text] on [day]. It belongs to the name on that day, whichever calendars
 * have it there, so turning calendars on and off never changes it.
 */
data class Star(val day: MonthDay, val text: String) {
    fun write(): String = "${"%02d-%02d".format(day.monthValue, day.dayOfMonth)}|$text"

    companion object {
        /** Also reads the stars of the first test builds, which had a country in front: "CZ|06-30|Šárka". */
        fun read(value: String): Star? {
            val parts = value.split("|", limit = 3).let { if (it.size == 3 && it[0].length == 2) it.drop(1) else value.split("|", limit = 2) }
            if (parts.size != 2) return null
            val day = runCatching { MonthDay.parse("--${parts[0]}") }.getOrNull() ?: return null
            return Star(day, parts[1])
        }
    }
}

/**
 * Name days of one country, or of several ones together. Some days, such as public holidays, have no
 * names. A name that two calendars have on the same day is one [Name] with both countries.
 *
 * Calendars that are off can come along as [others]: only their names with a star show, and only
 * when the calendars that are on do not have the name that day already.
 * Names with a star always come first.
 */
class NameDayCalendar private constructor(
    private val sources: List<Source>,
    private val others: List<Source> = emptyList(),
    private val stars: Set<Star> = emptySet(),
) {

    constructor(country: String, days: Map<MonthDay, List<String>>) : this(listOf(Source(country, days)))

    private class Source(val country: String, val days: Map<MonthDay, List<String>>)

    /** The countries of the calendars, in their order. */
    val countries: List<String> = sources.map { it.country }

    /** The countries of the calendars that are off. */
    val otherCountries: List<String> = others.map { it.country }

    private val allDays: Set<MonthDay> = (sources + others).flatMapTo(mutableSetOf()) { it.days.keys }

    /**
     * The same calendars with the user's [stars], and the calendars that are off in [others]. A
     * country that is among these calendars already is not taken twice.
     */
    fun with(stars: Set<Star>, others: List<NameDayCalendar> = emptyList()): NameDayCalendar =
        NameDayCalendar(
            sources,
            others.flatMap { it.sources }.filter { other -> sources.none { it.country == other.country } }
                .distinctBy { it.country },
            stars,
        )

    /** All names of the first calendar, then the ones of the next calendar that are not there yet. */
    fun on(date: LocalDate): NameDay {
        val day = MonthDay.from(date)
        return NameDay(date, ordered(day, sources.flatMap { source -> source.namesOn(day) }))
    }

    /**
     * The same names as [on], but one from each calendar in turn, then again, so that a short list
     * shows each calendar.
     */
    fun inTurns(date: LocalDate): NameDay {
        val day = MonthDay.from(date)
        val lists = sources.map { it.namesOn(day) }
        val longest = lists.maxOfOrNull { it.size } ?: 0
        return NameDay(date, ordered(day, (0 until longest).flatMap { i -> lists.mapNotNull { it.getOrNull(i) } }))
    }

    /**
     * The names that the calendar of [country], which is off, has on [date] and that [on] does not
     * show: neither a name of the calendars that are on nor one with a star.
     */
    fun offNames(date: LocalDate, country: String): List<Name> {
        val day = MonthDay.from(date)
        val source = others.find { it.country == country } ?: return emptyList()
        val shown = on(date).names.map { it.text }
        return mark(day, merge(source.namesOn(day).filter { it.first !in shown }))
    }

    /** The next [count] days from [start] on that have at least one name. */
    fun upcoming(start: LocalDate, count: Int): List<NameDay> =
        generateSequence(start) { it.plusDays(1) }
            .take(DAYS_IN_LEAP_YEAR)
            .map(::on)
            .filter { it.names.isNotEmpty() }
            .take(count)
            .toList()

    /**
     * Days that have names starting with [query], with only those names, soonest first.
     * Ignores case and diacritics.
     */
    fun search(query: String, today: LocalDate): List<NameDay> {
        val prefix = query.trim().simplified()
        if (prefix.isEmpty()) return emptyList()
        return allDays.mapNotNull { day ->
            val date = day.nextFrom(today)
            on(date).names.filter { it.text.simplified().startsWith(prefix) }
                .takeIf { it.isNotEmpty() }
                ?.let { NameDay(date, it) }
        }.sortedBy { it.date }
    }

    /** As [search], in the calendars that are off, for the names that [search] does not show. */
    fun searchOthers(query: String, today: LocalDate): List<NameDay> {
        val prefix = query.trim().simplified()
        if (prefix.isEmpty()) return emptyList()
        return others.flatMap { source ->
            source.days.keys.mapNotNull { day ->
                val date = day.nextFrom(today)
                offNames(date, source.country).filter { it.text.simplified().startsWith(prefix) }
                    .takeIf { it.isNotEmpty() }
                    ?.let { NameDay(date, it) }
            }
        }.sortedBy { it.date }
    }

    /** The days of all names with a star, each with only those names, soonest first. */
    fun starred(today: LocalDate): List<NameDay> =
        stars.map { it.day }.distinct().filter { it in allDays }.mapNotNull { day ->
            val date = day.nextFrom(today)
            on(date).names.filter { it.starred }.takeIf { it.isNotEmpty() }?.let { NameDay(date, it) }
        }.sortedBy { it.date }

    /** Whether any calendar here, on or off, has [text] on [day]. */
    fun has(day: MonthDay, text: String): Boolean =
        (sources + others).any { text in it.days[day].orEmpty() }

    /** The days on which any calendar here, on or off, has [text]. */
    fun daysOf(text: String): Set<MonthDay> =
        (sources + others).flatMapTo(mutableSetOf()) { source -> source.days.filterValues { text in it }.keys }

    private fun Source.namesOn(day: MonthDay): List<Pair<String, String>> =
        days[day].orEmpty().map { it to country }

    /**
     * The names of the calendars that are on, then the ones with a star that only the calendars that
     * are off have that day, names with a star first. A name is there once a day.
     */
    private fun ordered(day: MonthDay, names: List<Pair<String, String>>): List<Name> {
        val texts = names.mapTo(mutableSetOf()) { it.first }
        val starredOthers = others.flatMap { it.namesOn(day) }
            .filter { (text, _) -> text !in texts && Star(day, text) in stars }
        return mark(day, merge(names + starredOthers)).sortedByDescending { it.starred }
    }

    private fun mark(day: MonthDay, names: List<Name>): List<Name> =
        names.map { name ->
            name.copy(
                starred = Star(day, name.text) in stars,
                off = name.countries.any { it !in countries },
            )
        }

    /** Joins the same name from several calendars, keeping the order in which names first come. */
    private fun merge(names: List<Pair<String, String>>): List<Name> {
        val countries = LinkedHashMap<String, LinkedHashSet<String>>()
        names.forEach { (text, country) -> countries.getOrPut(text) { LinkedHashSet() }.add(country) }
        return countries.map { (text, from) -> Name(text, from) }
    }

    private fun MonthDay.nextFrom(today: LocalDate): LocalDate =
        generateSequence(today.year) { it + 1 }
            .filter(::isValidYear)
            .map(::atYear)
            .first { !it.isBefore(today) }

    private fun String.simplified(): String =
        Normalizer.normalize(this, Normalizer.Form.NFD).replace(DIACRITICS, "").lowercase(Locale.ROOT)

    companion object {
        private val DIACRITICS = Regex("\\p{Mn}+")
        private const val DAYS_IN_LEAP_YEAR = 366

        /** The calendar in the file `calendars/<id>.json`. */
        fun load(context: Context, id: String): NameDayCalendar =
            parse(
                context.assets.open("calendars/$id.json")
                    .bufferedReader()
                    .use { it.readText() },
            )

        /** The calendars with these [ids] together, in this order. */
        fun load(context: Context, ids: List<String>): NameDayCalendar =
            combine(ids.map { load(context, it) })

        /**
         * The calendars with these [ids], with the user's stars and the names with a star from the
         * calendars that are off.
         */
        fun loadWithStars(context: Context, ids: List<String>): NameDayCalendar {
            val others = CalendarInfo.entries.filter { it.id !in ids }.map { load(context, it.id) }
            return load(context, ids).with(Stars(context).all(), others)
        }

        fun combine(calendars: List<NameDayCalendar>): NameDayCalendar =
            NameDayCalendar(calendars.flatMap { it.sources })

        fun parse(json: String): NameDayCalendar {
            val calendar = JSONObject(json)
            val days = calendar.getJSONObject("days")
            return NameDayCalendar(
                country = calendar.getString("country"),
                days = days.keys().asSequence().associate { key ->
                    val names = days.getJSONArray(key)
                    MonthDay.parse("--$key") to List(names.length()) { names.getString(it) }
                },
            )
        }
    }
}
