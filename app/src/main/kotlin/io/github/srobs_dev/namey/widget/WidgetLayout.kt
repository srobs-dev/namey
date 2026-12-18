package io.github.srobs_dev.namey.widget

import androidx.annotation.LayoutRes
import io.github.srobs_dev.namey.R

/**
 * Widget layouts with the smallest size, in dp, that each one is meant for.
 *
 * A name never breaks in the middle: it gets smaller, and names that do not fit are only counted.
 */
enum class WidgetLayout(
    val minWidth: Int,
    val minHeight: Int,
    @param:LayoutRes val resource: Int,
    @param:LayoutRes val fixedResource: Int,
    /** With glowing text, for the Neon theme. */
    @param:LayoutRes val neonResource: Int,
) {
    COMPACT(110, 40, R.layout.widget_small, R.layout.widget_small_fixed, R.layout.widget_small_neon),
    SQUARE(110, 80, R.layout.widget_square, R.layout.widget_square_fixed, R.layout.widget_square_neon),
    STRIP(250, 40, R.layout.widget_strip, R.layout.widget_strip_fixed, R.layout.widget_strip_neon),
    MEDIUM(250, 110, R.layout.widget_medium, R.layout.widget_medium_fixed, R.layout.widget_medium_neon),
    ;

    companion object {
        /** The closest layout that fits, which is also how Android 12 and newer choose. */
        fun closestTo(width: Int, height: Int): WidgetLayout =
            entries
                .filter { it.minWidth <= width && it.minHeight <= height }
                .minByOrNull {
                    val dx = width - it.minWidth
                    val dy = height - it.minHeight
                    dx * dx + dy * dy
                }
                ?: COMPACT
    }
}

/**
 * How many of [count] names to show when there is room for [rows] of them. If some are left out,
 * the last row is for their number.
 */
fun namesInRows(count: Int, rows: Int): Int = if (count <= rows) count else (rows - 1).coerceAtLeast(1)
