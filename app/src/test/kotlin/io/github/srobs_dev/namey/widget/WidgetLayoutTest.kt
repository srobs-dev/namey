package io.github.srobs_dev.namey.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLayoutTest {
    @Test
    fun `typical home-screen sizes get the layout made for them`() {
        assertEquals(WidgetLayout.COMPACT, WidgetLayout.closestTo(150, 60))
        assertEquals(WidgetLayout.SMALL, WidgetLayout.closestTo(180, 84))
        assertEquals(WidgetLayout.SMALL, WidgetLayout.closestTo(180, 200))
        assertEquals(WidgetLayout.STRIP, WidgetLayout.closestTo(360, 72))
        assertEquals(WidgetLayout.MEDIUM, WidgetLayout.closestTo(360, 180))
    }

    @Test
    fun `a size smaller than every layout still gets one`() {
        assertEquals(WidgetLayout.COMPACT, WidgetLayout.closestTo(0, 0))
    }
}
