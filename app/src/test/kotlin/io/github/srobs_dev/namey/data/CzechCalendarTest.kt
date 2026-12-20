package io.github.srobs_dev.namey.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class CzechCalendarTest {
    private val calendar =
        NameDayCalendar.parse(File("src/main/assets/calendars/cz.json").readText())

    // 2028 is a leap year, so this covers every possible day.
    private val leapYear = generateSequence(LocalDate.of(2028, 1, 1)) { it.plusDays(1) }
        .takeWhile { it.year == 2028 }
        .map(calendar::on)
        .toList()

    private fun namesOn(month: Int, day: Int) = calendar.on(LocalDate.of(2028, month, day)).names.map { it.text }

    @Test
    fun `holidays and the days agreed with the user have no names`() {
        val empty = leapYear.filter { it.names.isEmpty() }.map { it.date }
        assertEquals(
            listOf(1 to 1, 1 to 6, 5 to 1, 5 to 8, 7 to 6, 10 to 28, 11 to 2, 12 to 25)
                .map { (m, d) -> LocalDate.of(2028, m, d) },
            empty,
        )
    }

    @Test
    fun `only Petr is listed twice`() {
        // The Czech calendar has Petr on 22 Feb and again with Pavel on 29 Jun.
        val repeated = leapYear.flatMap { day -> day.names.map { it.text } }
            .groupingBy { it }.eachCount().filterValues { it > 1 }
        assertEquals(mapOf("Petr" to 2), repeated)
        assertEquals(listOf("Petr"), namesOn(2, 22))
        assertEquals(listOf("Petr", "Pavel"), namesOn(6, 29))
    }

    @Test
    fun `names keep Czech spelling and the agreed corrections`() {
        assertEquals(listOf("Čestmír"), namesOn(1, 8))
        assertEquals(listOf("Hynek", "Jasmína"), namesOn(2, 1))
        assertEquals(listOf("Horymír"), namesOn(2, 29))
        assertEquals(listOf("Heřman"), namesOn(4, 7))
        assertEquals(listOf("Evženie"), namesOn(4, 22))
        assertEquals(listOf("Maxmilián"), namesOn(5, 29))
        assertEquals(listOf("Michaela"), namesOn(10, 19))
        assertEquals(listOf("Mahulena"), namesOn(11, 17))
        assertEquals(listOf("Adam", "Eva"), namesOn(12, 24))
    }

    @Test
    fun `every name is marked as Czech`() {
        assertTrue(leapYear.flatMap { it.names }.all { it.countries == setOf("CZ") })
    }
}
