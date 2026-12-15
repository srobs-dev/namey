package io.github.srobs_dev.namey.data

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate
import java.time.MonthDay

data class NameDay(val date: LocalDate, val names: List<String>)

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

    companion object {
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
