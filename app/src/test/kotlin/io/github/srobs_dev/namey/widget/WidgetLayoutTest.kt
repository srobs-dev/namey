package io.github.srobs_dev.namey.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLayoutTest {
    @Test
    fun `typical home-screen sizes get the layout made for them`() {
        assertEquals(WidgetLayout.COMPACT, WidgetLayout.closestTo(150, 60))
        assertEquals(WidgetLayout.SQUARE, WidgetLayout.closestTo(180, 84))
        assertEquals(WidgetLayout.SQUARE, WidgetLayout.closestTo(180, 200))
        assertEquals(WidgetLayout.STRIP, WidgetLayout.closestTo(360, 72))
        assertEquals(WidgetLayout.MEDIUM, WidgetLayout.closestTo(360, 180))
    }

    @Test
    fun `a size smaller than every layout still gets one`() {
        assertEquals(WidgetLayout.COMPACT, WidgetLayout.closestTo(0, 0))
    }

    @Test
    fun `names that do not fit leave the last row for their number`() {
        assertEquals(3, namesInRows(count = 3, rows = 3))
        assertEquals(2, namesInRows(count = 4, rows = 3))
        assertEquals(1, namesInRows(count = 2, rows = 1))
    }
}
