package io.github.srobs_dev.namey.data

import android.content.Context
import org.json.JSONObject
import java.text.Normalizer
import java.time.LocalDate
import java.time.MonthDay
import java.util.Locale

/** A name and the countries that celebrate it on the same day. */
data class Name(val text: String, val countries: Set<String>)

data class NameDay(val date: LocalDate, val names: List<Name>)

/** Name days of one country. Some days, such as public holidays, have no names. */
class NameDayCalendar(country: String, days: Map<MonthDay, List<String>>) {
    private val days = days.mapValues { (_, names) -> names.map { Name(it, setOf(country)) } }

    fun on(date: LocalDate): NameDay = NameDay(date, days[MonthDay.from(date)].orEmpty())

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
        return days.mapNotNull { (day, names) ->
            names.filter { it.text.simplified().startsWith(prefix) }
                .takeIf { it.isNotEmpty() }
                ?.let { NameDay(day.nextFrom(today), it) }
        }.sortedBy { it.date }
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

        fun load(context: Context, country: String = "sk"): NameDayCalendar =
            parse(
                context.assets.open("calendars/$country.json")
                    .bufferedReader()
                    .use { it.readText() },
            )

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
