package io.github.srobs_dev.namey.widget

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.widget.TextView
import io.github.srobs_dev.namey.R

/** Measures widget text, because a widget cannot find out by itself what fits. All sizes are in pixels. */
internal class WidgetText(private val context: Context) {
    private val metrics = context.resources.displayMetrics
    private val paint = TextPaint().apply { typeface = Typeface.create(font(context), Typeface.BOLD) }

    fun dp(value: Int): Float = value * metrics.density

    /** [value] follows the text size set in the phone. */
    fun sp(value: Int): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value.toFloat(), metrics)

    fun width(text: String, size: Float): Float {
        paint.textSize = size
        return paint.measureText(text)
    }

    /** How high one line of text is, as a multiple of its size. */
    val lineHeight: Float = paint.run {
        textSize = 100f
        fontSpacing / textSize
    }

    /** The largest size up to [max] at which [text] fits into [width]. */
    fun sizeFor(text: String, max: Float, width: Float): Float =
        (max * width / width(text, max) * ROUNDING).coerceAtMost(max)

    fun more(count: Int): String =
        context.resources.getQuantityString(R.plurals.widget_more, count, count)

    /** Whether [text] at [size] fits into [width]. */
    fun fits(text: String, size: Float, width: Float): Boolean = width(text, size) <= width * ROUNDING

    /** The largest size from [max] down to [min] at which [fits] says yes, or null if none does. */
    fun largest(max: Float, min: Float, fits: (Float) -> Boolean): Float? {
        var size = max
        while (size >= min) {
            if (fits(size)) return size
            size -= dp(1) / 2
        }
        return null
    }

    /**
     * [names] on one line, with its size, never smaller than [min]: all of them if they fit, otherwise the first
     * one and a count, otherwise the first one alone, which the text view shortens if it has to.
     */
    fun oneLine(names: List<String>, max: Float, min: Float, width: Float): Pair<CharSequence, Float> {
        val least = min.coerceAtMost(max)
        val first = names.first()
        val all = names.joinToString()
        val count = if (names.size > 1) " " + more(names.size - 1) else null

        largest(max, least) { fits(all, it, width) }?.let { return bold(all) to it }
        if (count != null) {
            largest(max, least) { width(first, it) + width(count, it * MORE) <= width * ROUNDING }?.let { size ->
                val line = bold(first)
                line.append(count, RelativeSizeSpan(MORE), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                return line to size
            }
        }
        return bold(first) to (largest(max, least) { fits(first, it, width) } ?: least)
    }

    private fun bold(text: String) = SpannableStringBuilder(text).apply {
        setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    companion object {
        /**
         * The font a launcher draws widget text in. Launchers use the phone's own theme, whose font can be wider
         * than the plain default one, and measuring with the wrong one leaves names too long for their place.
         */
        fun font(context: Context): Typeface = runCatching {
            TextView(ContextThemeWrapper(context, android.R.style.Theme_DeviceDefault)).typeface
        }.getOrNull() ?: Typeface.DEFAULT

        /** Measured widths can differ a little from what the launcher draws. */
        private const val ROUNDING = 0.98f

        /** How big a count of more names is, next to a name. */
        private const val MORE = 0.8f
    }
}
