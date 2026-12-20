package io.github.srobs_dev.namey.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.ceil

/**
 * The codes of a name's calendars, such as "SK · CZ", as a white picture: a pill at 14 % and the
 * letters in full. The widget tints it with the color of the name beside it, so it reads on every
 * background. A widget cannot draw a pill around text, so this is the way to get the same look as
 * in the app.
 *
 * The picture is as high as the name's text, and the middle of the pill is at the middle of the
 * name's capital letters.
 */
internal class WidgetChip(context: Context) {
    private val density = context.resources.displayMetrics.density
    private val scaledDensity = context.resources.displayMetrics.scaledDensity
    private val cache = HashMap<Pair<String, Int>, Bitmap>()

    private val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(WidgetText.font(context), Typeface.BOLD)
    }
    private val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = Color.WHITE
    }
    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        alpha = (0.14f * 255).toInt()
    }

    /** The size of the codes beside a name of [nameSize] pixels: as in the app, 11 to 13 sp. */
    private fun codeSize(nameSize: Float) = (nameSize * 0.75f).coerceIn(11 * scaledDensity, 13 * scaledDensity)
        .coerceAtMost(nameSize.coerceAtLeast(9 * scaledDensity))

    /** How wide the picture is, with the space before it, for a name of [nameSize] pixels. */
    fun width(codes: String, nameSize: Float): Float {
        codePaint.textSize = codeSize(nameSize)
        return codePaint.measureText(codes) + 2 * PADDING * density + GAP * density
    }

    fun bitmap(codes: String, nameSize: Float): Bitmap =
        cache.getOrPut(codes to nameSize.toInt()) { draw(codes, nameSize.toInt().toFloat()) }

    private fun draw(codes: String, nameSize: Float): Bitmap {
        namePaint.textSize = nameSize
        val name = namePaint.fontMetrics
        val nameHeight = name.descent - name.ascent
        val capitals = Rect().also { namePaint.getTextBounds("H", 0, 1, it) }.height()
        // Where the middle of the capitals is, from the top of the name's text.
        val middle = -name.ascent - capitals / 2f

        val size = codeSize(nameSize)
        codePaint.textSize = size
        val code = codePaint.fontMetrics
        val pillHeight = size * 1.4f + 2 * density
        val pillWidth = codePaint.measureText(codes) + 2 * PADDING * density

        // The row centers the picture on the name, so the picture grows evenly when the pill is
        // higher than the name or sits off its center.
        val offset = middle - nameHeight / 2
        val height = ceil(maxOf(nameHeight, pillHeight + 2 * abs(offset) + 2)).toInt()
        val bitmap = Bitmap.createBitmap(ceil(pillWidth).toInt(), height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = height / 2f + offset
        canvas.drawRoundRect(
            RectF(0f, center - pillHeight / 2, pillWidth, center + pillHeight / 2),
            pillHeight / 2,
            pillHeight / 2,
            pillPaint,
        )
        val baseline = center - (code.ascent + code.descent) / 2
        canvas.drawText(codes, PADDING * density, baseline, codePaint)
        return bitmap
    }

    private companion object {
        /** Space inside the pill, left and right, in dp. */
        const val PADDING = 7

        /** Space between the name and the pill, in dp, as in the row layout. */
        const val GAP = 6
    }
}
