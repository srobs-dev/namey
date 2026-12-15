package io.github.srobs_dev.namey.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class NameDayCalendarTest {
    private val calendar =
        NameDayCalendar.parse(File("src/main/assets/calendars/sk.json").readText())

    // 2028 is a leap year, so this covers every possible day.
    private val leapYear = generateSequence(LocalDate.of(2028, 1, 1)) { it.plusDays(1) }
        .takeWhile { it.year == 2028 }
        .map(calendar::on)
        .toList()

    private fun namesOn(month: Int, day: Int) = calendar.on(LocalDate.of(2028, month, day)).names

    @Test
    fun `only the four official days have no names`() {
        val empty = leapYear.filter { it.names.isEmpty() }.map { it.date }
        assertEquals(
            listOf(1 to 1, 5 to 1, 11 to 2, 12 to 25).map { (m, d) -> LocalDate.of(2028, m, d) },
            empty,
        )
    }

    @Test
    fun `no name is listed twice`() {
        val repeated = leapYear.flatMap { it.names }.groupingBy { it }.eachCount().filterValues { it > 1 }
        assertTrue("Repeated: $repeated", repeated.isEmpty())
    }

    @Test
    fun `names keep the official order and diacritics`() {
        assertEquals(listOf("Ivica"), namesOn(12, 15))
        assertEquals(listOf("Adam", "Eva"), namesOn(12, 24))
        assertEquals(listOf("Eliáš", "Iľja", "Eliána"), namesOn(7, 20))
        assertEquals(listOf("Radomír"), namesOn(2, 29))
    }

    @Test
    fun `upcoming skips days without names and crosses the year`() {
        val upcoming = calendar.upcoming(LocalDate.of(2026, 12, 31), 3)
        assertEquals(
            listOf(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 2), LocalDate.of(2027, 1, 3)),
            upcoming.map { it.date },
        )
    }

    @Test
    fun `upcoming leaves out 29 February in ordinary years`() {
        val upcoming = calendar.upcoming(LocalDate.of(2027, 2, 28), 2)
        assertEquals(listOf("Zlatica", "Albín"), upcoming.flatMap { it.names })
    }
}
