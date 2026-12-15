package io.github.srobs_dev.namey.reminder

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime
import java.time.ZonedDateTime

class DailyReminderTest {
    private fun next(now: String, time: String = "08:00") =
        DailyReminder.nextReminder(ZonedDateTime.parse(now), LocalTime.parse(time)).toString()

    @Test
    fun `before eight the reminder comes today`() {
        assertEquals("2026-12-15T08:00+01:00[Europe/Bratislava]", next("2026-12-15T07:59:59+01:00[Europe/Bratislava]"))
    }

    @Test
    fun `from eight on the reminder comes tomorrow`() {
        assertEquals("2026-12-16T08:00+01:00[Europe/Bratislava]", next("2026-12-15T08:00+01:00[Europe/Bratislava]"))
    }

    @Test
    fun `the reminder comes at the chosen time`() {
        val noon = "2026-12-15T12:00+01:00[Europe/Bratislava]"
        assertEquals("2026-12-15T18:30+01:00[Europe/Bratislava]", next(noon, "18:30"))
        assertEquals("2026-12-16T00:00+01:00[Europe/Bratislava]", next(noon, "00:00"))
    }

    @Test
    fun `the reminder stays at eight when the clocks change`() {
        assertEquals("2027-03-28T08:00+02:00[Europe/Bratislava]", next("2027-03-27T20:00+01:00[Europe/Bratislava]"))
    }
}
