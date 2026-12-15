package io.github.srobs_dev.namey.widget

import androidx.annotation.LayoutRes
import io.github.srobs_dev.namey.R

/**
 * Widget layouts with the smallest size, in dp, that each one is meant for.
 *
 * All text shrinks to fit. Names are either all on one line or each on its own line, with no
 * spare lines, so a long name gets smaller instead of breaking in the middle.
 */
enum class WidgetLayout(
    val minWidth: Int,
    val minHeight: Int,
    @param:LayoutRes val resource: Int,
    @param:LayoutRes val fixedResource: Int,
    val nameSeparator: String = ", ",
) {
    COMPACT(110, 40, R.layout.widget_small, R.layout.widget_small_fixed),
    SMALL(110, 80, R.layout.widget_small, R.layout.widget_small_fixed, nameSeparator = "\n"),
    STRIP(250, 40, R.layout.widget_strip, R.layout.widget_strip_fixed),
    MEDIUM(250, 110, R.layout.widget_medium, R.layout.widget_medium_fixed),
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
