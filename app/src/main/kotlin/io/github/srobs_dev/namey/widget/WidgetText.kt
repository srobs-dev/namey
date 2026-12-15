package io.github.srobs_dev.namey.widget

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import io.github.srobs_dev.namey.R

/** Measures widget text, because a widget cannot find out by itself what fits. All sizes are in pixels. */
internal class WidgetText(private val context: Context) {
    private val metrics = context.resources.displayMetrics
    private val paint = TextPaint().apply { typeface = Typeface.DEFAULT_BOLD }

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

    /** All [names] on one line if they can be at least [min] high, otherwise the first one and a count. */
    fun oneLine(names: List<String>, max: Float, min: Float, width: Float): CharSequence {
        val all = names.joinToString()
        val isShort = names.size == 1 || sizeFor(all, max, width) >= min.coerceAtMost(max)
        val line = SpannableStringBuilder(if (isShort) all else names.first())
        line.setSpan(StyleSpan(Typeface.BOLD), 0, line.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (!isShort) {
            line.append(" " + more(names.size - 1), RelativeSizeSpan(0.8f), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return line
    }

    private companion object {
        /** Measured widths can differ a little from what the launcher draws. */
        const val ROUNDING = 0.98f
    }
}
