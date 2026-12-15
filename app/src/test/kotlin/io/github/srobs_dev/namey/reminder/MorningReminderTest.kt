package io.github.srobs_dev.namey.reminder

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZonedDateTime

class MorningReminderTest {
    private fun next(now: String) = MorningReminder.nextReminder(ZonedDateTime.parse(now)).toString()

    @Test
    fun `before eight the reminder comes today`() {
        assertEquals("2026-12-15T08:00+01:00[Europe/Bratislava]", next("2026-12-15T07:59:59+01:00[Europe/Bratislava]"))
    }

    @Test
    fun `from eight on the reminder comes tomorrow`() {
        assertEquals("2026-12-16T08:00+01:00[Europe/Bratislava]", next("2026-12-15T08:00+01:00[Europe/Bratislava]"))
    }

    @Test
    fun `the reminder stays at eight when the clocks change`() {
        assertEquals("2027-03-28T08:00+02:00[Europe/Bratislava]", next("2027-03-27T20:00+01:00[Europe/Bratislava]"))
    }
}
