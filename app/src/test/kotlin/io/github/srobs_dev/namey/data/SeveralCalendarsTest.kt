package io.github.srobs_dev.namey.data

import io.github.srobs_dev.namey.reminder.DailyReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

class SeveralCalendarsTest {
    private val day = LocalDate.of(2027, 12, 24)
    private val sk = NameDayCalendar("SK", mapOf(MonthDay.from(day) to listOf("Adam", "Eva", "Peter")))
    private val cz = NameDayCalendar("CZ", mapOf(MonthDay.from(day) to listOf("Adam", "Šárka")))
    private val both = NameDayCalendar.combine(listOf(sk, cz))

    private fun NameDay.show() = names.map { it.text + it.countries.joinToString(prefix = "(", postfix = ")") }

    @Test
    fun `the same name on the same day is one name with both calendars`() {
        assertEquals(listOf("Adam(SK, CZ)", "Eva(SK)", "Peter(SK)", "Šárka(CZ)"), both.on(day).show())
    }

    @Test
    fun `the order of the calendars decides the order of the names`() {
        val czFirst = NameDayCalendar.combine(listOf(cz, sk))
        assertEquals(listOf("Adam(CZ, SK)", "Šárka(CZ)", "Eva(SK)", "Peter(SK)"), czFirst.on(day).show())
    }

    @Test
    fun `in turns takes one name from each calendar, then again`() {
        assertEquals(listOf("Adam(SK, CZ)", "Eva(SK)", "Šárka(CZ)", "Peter(SK)"), both.inTurns(day).show())
    }

    @Test
    fun `search finds names of every calendar once`() {
        val found = both.search("a", day.minusDays(1)).single()
        assertEquals(listOf("Adam(SK, CZ)"), found.show())
    }

    @Test
    fun `a reminder with one calendar lists all names as before`() {
        assertEquals("Adam, Eva, Peter", DailyReminder.namesText(sk.on(day).names, severalCalendars = false) { "and $it more" })
    }

    @Test
    fun `a reminder with two calendars shows three names with their codes, then a count`() {
        val text = DailyReminder.namesText(both.inTurns(day).names, severalCalendars = true) { "and $it more" }
        assertEquals("Adam (SK, CZ), Eva (SK), Šárka (CZ) and 1 more", text)
    }

    @Test
    fun `nothing is chosen before the first choice`() {
        assertNull(Calendars.read(null).choices)
    }

    @Test
    fun `saved calendars keep their order and new ones come at the end, off`() {
        val saved = Calendars.read("cz+").choices!!
        assertEquals(listOf(CalendarChoice(CalendarInfo.CZ, true), CalendarChoice(CalendarInfo.SK, false)), saved)
        assertEquals("cz+,sk-", Calendars.write(saved))
    }

    @Test
    fun `a calendar that is no longer in the app is dropped`() {
        val saved = Calendars.read("pl+,sk+,cz-")
        assertEquals(listOf(CalendarChoice(CalendarInfo.SK, true), CalendarChoice(CalendarInfo.CZ, false)), saved.choices)
        assertEquals(listOf("pl"), saved.gone)
    }

    @Test
    fun `when the only calendar that was on is gone, the app asks again`() {
        val saved = Calendars.read("pl+,sk-")
        assertNull(saved.choices)
        assertEquals(listOf("pl"), saved.gone)
    }
}
