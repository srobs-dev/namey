package io.github.srobs_dev.namey.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/**
 * The star of a name with a star and the codes of its calendars, such as "SK · CZ", as a white picture: a pill at 14 % and the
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
    private val cache = HashMap<Triple<String, Boolean, Int>, Bitmap>()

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

    /** How large the star is, as a part of the name's size, as in the app. */
    private fun starSize(nameSize: Float) = (nameSize * STAR).coerceAtLeast(12 * density)

    /** How wide the pill is, without the space before it. */
    private fun pillWidth(codes: String, nameSize: Float): Float {
        codePaint.textSize = codeSize(nameSize)
        return codePaint.measureText(codes) + 2 * PADDING * density
    }

    /** The width of the star and the pill side by side, without the space before them. */
    private fun inner(codes: String, starred: Boolean, nameSize: Float): Float {
        val star = if (starred) starSize(nameSize) else 0f
        val pill = if (codes.isEmpty()) 0f else pillWidth(codes, nameSize)
        val gap = if (starred && codes.isNotEmpty()) GAP * density else 0f
        return star + gap + pill
    }

    /**
     * How wide the picture is, with the space before it, for a name of [nameSize] pixels: the star of a
     * name with a star, then the [codes], either of them may be missing.
     */
    fun width(codes: String, starred: Boolean, nameSize: Float): Float =
        if (codes.isEmpty() && !starred) 0f else inner(codes, starred, nameSize) + GAP * density

    fun bitmap(codes: String, starred: Boolean, nameSize: Float): Bitmap =
        cache.getOrPut(Triple(codes, starred, nameSize.toInt())) { draw(codes, starred, nameSize.toInt().toFloat()) }

    private fun draw(codes: String, starred: Boolean, nameSize: Float): Bitmap {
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
        val pillWidth = if (codes.isEmpty()) 0f else codePaint.measureText(codes) + 2 * PADDING * density
        val star = if (starred) starSize(nameSize) else 0f
        val pillStart = if (starred) star + (if (codes.isEmpty()) 0f else GAP * density) else 0f

        // The row centers the picture on the name, so the picture grows evenly when the pill is
        // higher than the name or sits off its center.
        val offset = middle - nameHeight / 2
        val height = ceil(maxOf(nameHeight, maxOf(pillHeight, star) + 2 * abs(offset) + 2)).toInt()
        val bitmap = Bitmap.createBitmap(ceil(pillStart + pillWidth).toInt().coerceAtLeast(1), height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = height / 2f + offset
        if (starred) canvas.drawPath(starPath(star / 2, center, star / 2), codePaint)
        if (codes.isNotEmpty()) {
            canvas.drawRoundRect(
                RectF(pillStart, center - pillHeight / 2, pillStart + pillWidth, center + pillHeight / 2),
                pillHeight / 2,
                pillHeight / 2,
                pillPaint,
            )
            val baseline = center - (code.ascent + code.descent) / 2
            canvas.drawText(codes, pillStart + PADDING * density, baseline, codePaint)
        }
        return bitmap
    }

    /** A five-pointed star around ([x], [y]), [radius] to its points, the same shape as the app's icon. */
    private fun starPath(x: Float, y: Float, radius: Float) = Path().apply {
        // The icon's star is a little lower than the middle of its box.
        val top = y - radius * 0.05f
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) radius else radius * 0.45f
            val angle = Math.PI / 5 * i - Math.PI / 2
            val px = x + r * cos(angle).toFloat()
            val py = top + radius * 0.1f + r * sin(angle).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }

    private companion object {
        /** The star's size as a part of the name's size, as in the app. */
        const val STAR = 0.72f

        /** Space inside the pill, left and right, in dp. */
        const val PADDING = 7

        /** Space between the name and the pill, in dp, as in the row layout. */
        const val GAP = 6
    }
}
