package io.github.srobs_dev.namey.data

import android.content.Context
import org.json.JSONObject
import java.text.Normalizer
import java.time.LocalDate
import java.time.MonthDay
import java.util.Locale

data class NameDay(val date: LocalDate, val names: List<String>)

/** A found name with the next date it is celebrated on. */
data class NameMatch(val name: String, val date: LocalDate)

/** Name days of one country. Some days, such as public holidays, have no names. */
class NameDayCalendar(private val days: Map<MonthDay, List<String>>) {

    fun on(date: LocalDate): NameDay = NameDay(date, days[MonthDay.from(date)].orEmpty())

    /** The next [count] days from [start] on that have at least one name. */
    fun upcoming(start: LocalDate, count: Int): List<NameDay> =
        generateSequence(start) { it.plusDays(1) }
            .take(DAYS_IN_LEAP_YEAR)
            .map(::on)
            .filter { it.names.isNotEmpty() }
            .take(count)
            .toList()

    /** Names starting with [query], soonest first. Ignores case and diacritics. */
    fun search(query: String, today: LocalDate): List<NameMatch> {
        val prefix = query.trim().simplified()
        if (prefix.isEmpty()) return emptyList()
        return days.flatMap { (day, names) ->
            names.filter { it.simplified().startsWith(prefix) }
                .map { NameMatch(it, day.nextFrom(today)) }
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
            val days = JSONObject(json).getJSONObject("days")
            return NameDayCalendar(
                days.keys().asSequence().associate { key ->
                    val names = days.getJSONArray(key)
                    MonthDay.parse("--$key") to List(names.length()) { names.getString(it) }
                },
            )
        }
    }
}
