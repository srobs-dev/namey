package io.github.srobs_dev.namey.data

import android.content.Context
import org.json.JSONObject
import java.text.Normalizer
import java.time.LocalDate
import java.time.MonthDay
import java.util.Locale

/** A name and the countries that celebrate it on the same day, in the order of their calendars. */
data class Name(val text: String, val countries: Set<String>)

data class NameDay(val date: LocalDate, val names: List<Name>)

/**
 * Name days of one country, or of several ones together. Some days, such as public holidays, have no
 * names. A name that two calendars have on the same day is one [Name] with both countries.
 */
class NameDayCalendar private constructor(private val sources: List<Source>) {

    constructor(country: String, days: Map<MonthDay, List<String>>) : this(listOf(Source(country, days)))

    private class Source(val country: String, val days: Map<MonthDay, List<String>>)

    /** The countries of the calendars, in their order. */
    val countries: List<String> = sources.map { it.country }

    private val allDays: Set<MonthDay> = sources.flatMapTo(mutableSetOf()) { it.days.keys }

    /** All names of the first calendar, then the ones of the next calendar that are not there yet. */
    fun on(date: LocalDate): NameDay {
        val day = MonthDay.from(date)
        return NameDay(date, merge(sources.flatMap { source -> source.namesOn(day) }))
    }

    /**
     * The same names as [on], but one from each calendar in turn, then again, so that a short list
     * shows each calendar.
     */
    fun inTurns(date: LocalDate): NameDay {
        val day = MonthDay.from(date)
        val lists = sources.map { it.namesOn(day) }
        val longest = lists.maxOfOrNull { it.size } ?: 0
        return NameDay(date, merge((0 until longest).flatMap { i -> lists.mapNotNull { it.getOrNull(i) } }))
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

    private fun Source.namesOn(day: MonthDay): List<Pair<String, String>> =
        days[day].orEmpty().map { it to country }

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
