package io.github.srobs_dev.namey.data

import io.github.srobs_dev.namey.reminder.DailyReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

class StarsTest {
    private val day = LocalDate.of(2027, 1, 2)
    private val md = MonthDay.from(day)
    private val sk = NameDayCalendar("SK", mapOf(md to listOf("Karina", "Peter"), MonthDay.of(6, 29) to listOf("Peter")))
    private val cz = NameDayCalendar("CZ", mapOf(md to listOf("Karina", "Ota"), MonthDay.of(6, 30) to listOf("Šárka")))

    private fun NameDay.show(several: Boolean) = names.map { name ->
        name.text + (if (name.starred) "*" else "") + (if (name.showsCodes(several)) name.countries.joinToString(prefix = "(", postfix = ")") else "")
    }

    @Test
    fun `a name with a star from a calendar that is off shows, first and with its code`() {
        val calendar = sk.with(setOf(Star(md, "Ota")), listOf(cz))
        assertEquals(listOf("Ota*(CZ)", "Karina", "Peter"), calendar.on(day).show(several = false))
    }

    @Test
    fun `a star belongs to the name on that day, whichever calendar has it`() {
        // Only SK on: Karina is in both calendars, so she is one name without a code, with or without a star.
        val plain = sk.with(emptySet(), listOf(cz))
        assertEquals(listOf("Karina", "Peter"), plain.on(day).show(several = false))
        val starred = sk.with(setOf(Star(md, "Karina")), listOf(cz))
        assertEquals(listOf("Karina*", "Peter"), starred.on(day).show(several = false))
        // The day of the Czech calendar, which is off, lists only what is not shown already.
        assertEquals(listOf("Ota(CZ)"), NameDay(day, plain.offNames(day, "CZ")).show(several = false))
        assertEquals(listOf("Ota(CZ)"), NameDay(day, starred.offNames(day, "CZ")).show(several = false))
        // With both calendars on, the star stays.
        val both = NameDayCalendar.combine(listOf(sk, cz)).with(setOf(Star(md, "Karina")))
        assertEquals(listOf("Karina*(SK, CZ)", "Peter(SK)", "Ota(CZ)"), both.on(day).show(several = true))
    }

    @Test
    fun `with two calendars on every name shows its codes`() {
        val both = NameDayCalendar.combine(listOf(sk, cz)).with(setOf(Star(md, "Peter")))
        assertEquals(listOf("Peter*(SK)", "Karina(SK, CZ)", "Ota(CZ)"), both.on(day).show(several = true))
    }

    @Test
    fun `a calendar that is off lists the names that are not shown yet`() {
        val calendar = sk.with(setOf(Star(md, "Ota")), listOf(cz))
        assertEquals(emptyList<String>(), NameDay(day, calendar.offNames(day, "CZ")).show(several = false))
    }

    @Test
    fun `search lists names of calendars that are off apart`() {
        val calendar = sk.with(emptySet(), listOf(cz))
        assertEquals(listOf("Karina"), calendar.search("kar", day).flatMap { it.show(false) })
        // Karina is in the Slovak calendar that day too, so she is not listed again.
        assertEquals(emptyList<String>(), calendar.searchOthers("kar", day).flatMap { it.show(false) })
        assertEquals(listOf("Ota(CZ)"), calendar.searchOthers("ot", day).flatMap { it.show(false) })
        assertEquals(emptyList<String>(), calendar.searchOthers("pet", day).flatMap { it.show(false) })
    }

    @Test
    fun `the starred days come soonest first`() {
        val calendar = sk.with(setOf(Star(MonthDay.of(6, 30), "Šárka"), Star(md, "Peter")), listOf(cz))
        val days = calendar.starred(LocalDate.of(2027, 3, 1))
        assertEquals(listOf(LocalDate.of(2027, 6, 30), LocalDate.of(2028, 1, 2)), days.map { it.date })
    }

    @Test
    fun `a star moves with its name to its one new day, or goes`() {
        val calendar = NameDayCalendar.combine(listOf(sk, cz))
        val stars = setOf(
            Star(md, "Peter"), // still there
            Star(MonthDay.of(7, 1), "Šárka"), // moved to 30.6
            Star(MonthDay.of(7, 1), "Nikto"), // gone
            Star(md, "Karina"), // still there, in both calendars
        )
        // Peter of SK is on 2.1 and 29.6, so a moved Peter would be dropped; this one stays.
        assertEquals(setOf(Star(md, "Peter"), Star(md, "Karina"), Star(MonthDay.of(6, 30), "Šárka")), Stars.cleaned(stars, calendar))
        assertEquals(emptySet<Star>(), Stars.cleaned(setOf(Star(MonthDay.of(7, 1), "Peter")), calendar))
    }

    @Test
    fun `a star is written and read back`() {
        val star = Star(MonthDay.of(2, 29), "Horymír")
        assertEquals(star, Star.read(star.write()))
        assertNull(Star.read("broken"))
        // The first test builds wrote the country in front.
        assertEquals(Star(MonthDay.of(6, 30), "Šárka"), Star.read("CZ|06-30|Šárka"))
    }

    @Test
    fun `the reminder with only names with a star comes for today, then tomorrow, then ahead`() {
        val today = NameDay(day, listOf(Name("Peter", setOf("SK")), Name("Ota", setOf("CZ"), starred = true, off = true)))
        val tomorrow = NameDay(day.plusDays(1), listOf(Name("Adam", setOf("SK"), starred = true)))
        val none = NameDay(day, listOf(Name("Peter", setOf("SK"))))
        val ahead = NameDay(day.plusDays(3), listOf(Name("Eva", setOf("SK"), starred = true)))

        val todays = DailyReminder.plan(ReminderMode.STARRED, today, tomorrow, null, 1)!!
        assertEquals(listOf("Ota"), todays.title.names.map { it.text })
        assertEquals(listOf(1), todays.lines.map { it.days })

        val tomorrows = DailyReminder.plan(ReminderMode.STARRED, none, tomorrow, null, 1)!!
        assertEquals(1, tomorrows.title.days)

        val aheads = DailyReminder.plan(ReminderMode.STARRED, none, tomorrow, ahead, 3)!!
        assertEquals(3, aheads.title.days)

        assertNull(DailyReminder.plan(ReminderMode.STARRED, none, none, null, 0))
        assertNull(DailyReminder.plan(ReminderMode.OFF, today, tomorrow, ahead, 3))
    }

    @Test
    fun `the daily reminder adds a name with a star ahead, and comes for it on an empty day`() {
        val empty = NameDay(day, emptyList())
        val tomorrow = NameDay(day.plusDays(1), listOf(Name("Adam", setOf("SK"))))
        val ahead = NameDay(day.plusDays(3), listOf(Name("Eva", setOf("SK"), starred = true), Name("Ema", setOf("SK"))))
        val plan = DailyReminder.plan(ReminderMode.DAILY, empty, tomorrow, ahead, 3)!!
        assertEquals(0, plan.title.days)
        assertEquals(emptyList<Name>(), plan.title.names)
        assertEquals(listOf(1, 3), plan.lines.map { it.days })
        assertEquals(listOf("Eva"), plan.lines[1].names.map { it.text })
        assertNull(DailyReminder.plan(ReminderMode.DAILY, empty, tomorrow, null, 1))
        // With "1 day ahead", a name with a star tomorrow brings the reminder on an empty day too.
        val starredTomorrow = NameDay(day.plusDays(1), listOf(Name("Adam", setOf("SK"), starred = true)))
        val one = DailyReminder.plan(ReminderMode.DAILY, empty, starredTomorrow, null, 1)!!
        assertEquals(listOf(1), one.lines.map { it.days })
        assertNull(DailyReminder.plan(ReminderMode.DAILY, empty, starredTomorrow, null, 0))
    }

    @Test
    fun `a reminder name with a star has it, and a name from a calendar that is off has its code`() {
        val names = listOf(Name("Ota", setOf("CZ"), starred = true, off = true), Name("Peter", setOf("SK")))
        assertEquals("Ota ★ (CZ), Peter", DailyReminder.namesText(names, severalCalendars = false) { "+$it" })
    }
}
