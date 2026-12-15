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

    private fun namesOn(month: Int, day: Int) = calendar.on(LocalDate.of(2028, month, day)).texts()

    private fun NameDay.texts() = names.map { it.text }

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
        val repeated = leapYear.flatMap { it.texts() }.groupingBy { it }.eachCount().filterValues { it > 1 }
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
    fun `search ignores case and diacritics and lists the soonest first`() {
        val found = calendar.search(" lub", LocalDate.of(2026, 12, 15))
        assertEquals(
            listOf("Ľubica", "Ľubomíra", "Ľubomír", "Ľuboslav", "Ľuboslava", "Ľubor", "Ľuboš"),
            found.flatMap { it.texts() },
        )
        assertEquals(LocalDate.of(2027, 3, 17), found.first().date)
    }

    @Test
    fun `search finds today as today`() {
        val today = LocalDate.of(2026, 12, 15)
        assertEquals(
            listOf(NameDay(today, listOf(Name("Ivica", setOf("SK"))))),
            calendar.search("IVICA", today),
        )
    }

    @Test
    fun `search keeps the found names of one day together and leaves out the others`() {
        val today = LocalDate.of(2027, 3, 10)
        assertEquals(listOf("Branislav", "Bronislav", "Bruno"), calendar.search("br", today).first().texts())
        assertEquals(listOf("Angelika"), calendar.search("angelik", today).single().texts())
    }

    @Test
    fun `search finds the next leap day`() {
        val found = calendar.search("Radomir", LocalDate.of(2026, 12, 15))
        assertEquals(listOf(LocalDate.of(2028, 2, 29)), found.map { it.date })
    }

    @Test
    fun `search finds nothing for an empty or unknown name`() {
        val today = LocalDate.of(2026, 12, 15)
        assertTrue(calendar.search("  ", today).isEmpty())
        assertTrue(calendar.search("Xyz", today).isEmpty())
    }

    @Test
    fun `upcoming leaves out 29 February in ordinary years`() {
        val upcoming = calendar.upcoming(LocalDate.of(2027, 2, 28), 2)
        assertEquals(listOf("Zlatica", "Albín"), upcoming.flatMap { it.texts() })
    }
}
