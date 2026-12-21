package io.github.srobs_dev.namey.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.SizeF
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.RequiresApi
import io.github.srobs_dev.namey.NameyActivity
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.CalendarInfo
import io.github.srobs_dev.namey.data.Calendars
import io.github.srobs_dev.namey.data.Language
import io.github.srobs_dev.namey.data.Name
import io.github.srobs_dev.namey.data.NameDay
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.data.Stars
import io.github.srobs_dev.namey.data.WidgetOrder
import io.github.srobs_dev.namey.data.Theme
import io.github.srobs_dev.namey.localized
import io.github.srobs_dev.namey.setAlarm
import java.time.LocalDate
import java.time.ZoneId
import kotlin.concurrent.thread

class NameDayWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, NameDayWidget::class.java))
                if (ids.isEmpty()) return
                // Measuring the names takes a while and must not hold up the open app.
                val result = goAsync()
                thread {
                    onUpdate(context, manager, ids)
                    result.finish()
                }
            }
        }
    }

    /** Android also calls this after a restart and after an app update, so the alarm is always set. */
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val source = WidgetSource(context)
        ids.forEach { manager.updateAppWidget(it, WidgetContent(source, it).viewsFor(manager.getAppWidgetOptions(it))) }
        scheduleNextDay(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        options: Bundle,
    ) {
        manager.updateAppWidget(id, WidgetContent(WidgetSource(context), id).viewsFor(options))
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val calendars = Calendars(context)
        val settings = Settings(context)
        ids.forEach {
            calendars.forgetWidget(it)
            settings.forgetWidget(it)
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(newDayIntent(context))
    }

    private fun scheduleNextDay(context: Context) {
        val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
        // RTC does not wake a sleeping phone: the update then runs as soon as it wakes up.
        context.setAlarm(AlarmManager.RTC, midnight, newDayIntent(context))
    }

    private fun newDayIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            refreshIntent(context),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    companion object {
        private const val ACTION_REFRESH = "io.github.srobs_dev.namey.action.REFRESH_WIDGET"

        /** Redraws all placed widgets, for example after a setting changed. */
        fun refresh(context: Context) = context.sendBroadcast(refreshIntent(context))

        /** Redraws one widget, after its calendar was chosen. */
        fun update(context: Context, id: Int) {
            val manager = AppWidgetManager.getInstance(context)
            manager.updateAppWidget(id, WidgetContent(WidgetSource(context), id).viewsFor(manager.getAppWidgetOptions(id)))
        }

        private fun refreshIntent(context: Context) =
            Intent(context, NameDayWidget::class.java).setAction(ACTION_REFRESH)
    }
}

/** What all widgets share: the settings and the calendars, each read only once. */
private class WidgetSource(context: Context) {
    /** In the language chosen in the app. */
    val context: Context = Language.apply(context)
    val calendars = Calendars(context)
    val enabled = calendars.enabled()
    private val stars = Stars(context).all()
    private val loaded = HashMap<Pair<List<CalendarInfo>, Boolean>, NameDayCalendar>()

    /**
     * The calendars [infos] with the names that have a star, first. With [others], also the names with a
     * star from the calendars that are off.
     */
    fun calendar(infos: List<CalendarInfo>, others: Boolean): NameDayCalendar =
        loaded.getOrPut(infos to others) {
            val rest = if (others) CalendarInfo.entries.filter { it !in infos }.map { NameDayCalendar.load(context, it.id) } else emptyList()
            NameDayCalendar.load(context, infos.map { it.id }).with(stars, rest)
        }
}

/**
 * Fills the widget layouts with the names for today and tomorrow. A widget shows the calendars that
 * are on in the app, each name with their codes, or only one calendar, with its code by the date.
 */
private class WidgetContent(source: WidgetSource, widgetId: Int) {
    private val context = source.context
    private val locale = context.resources.configuration.locales[0]
    private val showTomorrow = Settings(context).showTomorrow(widgetId)
    private val order = Settings(context).widgetOrder(widgetId)
    private val appearance = Settings(context).appearance
    private val theme = widgetTheme(Settings(context).theme)
    private val neon = Settings(context).theme == Theme.NEON
    private val text = WidgetText(context)
    private val chip = WidgetChip(context)

    /** The one calendar of this widget, or null when it shows the ones that are on in the app. */
    private val only = source.calendars.forWidget(widgetId)

    /** Null before the user chose any calendar: the widget then asks for a choice. */
    private val shown = only?.let(::listOf) ?: source.enabled

    /** Whether the widget shows two or more calendars; names then have their codes, see [Name.showsCodes]. */
    private val several = only == null && (shown?.size ?: 0) > 1
    private val today: NameDay
    private val tomorrow: NameDay

    init {
        val date = LocalDate.now()
        val calendar = shown?.let { source.calendar(it, others = only == null) }
        // In turns, one name from each calendar, so that the first ones show every calendar.
        fun day(date: LocalDate) = when {
            calendar == null -> NameDay(date, emptyList())
            order == WidgetOrder.TURNS -> calendar.inTurns(date)
            else -> calendar.on(date)
        }
        today = day(date)
        tomorrow = day(date.plusDays(1))
    }

    private val names = today.namesOrNobody()
    // Rows show the star of a name with a star and the codes, each lined up with the name.
    private val chips = today.names.any { it.inRow() }

    /** [value] with the code of the widget's one calendar, if it has one. */
    private fun tagged(value: String) = if (only != null) "$value · ${only.code}" else value

    fun viewsFor(options: Bundle): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return RemoteViews(sizes(options).associateWith { views(it.width.toInt(), it.height.toInt()) })
        }
        fun size(key: String) = options.getInt(key)
        val landscape = views(
            size(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH),
            size(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
        )
        val portrait = views(
            size(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
            size(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT),
        )
        return RemoteViews(landscape, portrait)
    }

    /** The sizes the launcher can show this widget in, or the smallest ones if it does not tell. */
    @RequiresApi(Build.VERSION_CODES.S)
    private fun sizes(options: Bundle): List<SizeF> {
        @Suppress("DEPRECATION") // The replacement needs Android 13.
        val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        return sizes?.distinct()?.take(MAX_SIZES)?.ifEmpty { null }
            ?: WidgetLayout.entries.map { SizeF(it.minWidth.toFloat(), it.minHeight.toFloat()) }
    }

    /** The widget for a place of [width] × [height] dp. */
    private fun views(width: Int, height: Int): RemoteViews {
        val layout = WidgetLayout.closestTo(width, height)
        // Before Android 12 a launcher may not know the size yet.
        val w = text.dp(width.coerceAtLeast(layout.minWidth))
        val h = text.dp(height.coerceAtLeast(layout.minHeight))
        return RemoteViews(
            context.packageName,
            when {
                neon -> layout.neonResource
                appearance == Appearance.SYSTEM && theme == null -> layout.resource
                else -> layout.fixedResource
            },
        ).apply {
            if (theme != null) {
                setTheme(layout, theme)
            } else if (appearance != Appearance.SYSTEM) {
                setColors(layout)
            }
            // Android applies these views to the widget as it is now, so every view starts again as in its layout.
            reset(layout)
            setOnClickPendingIntent(android.R.id.background, openApp())
            if (shown == null) {
                fillChoice(layout)
                return@apply
            }
            when (layout) {
                WidgetLayout.COMPACT -> fillCompact(w - text.dp(32), h - text.dp(12))
                WidgetLayout.SQUARE -> fillSquare(w - text.dp(32), h - text.dp(24))
                WidgetLayout.STRIP -> fillStrip(w - text.dp(40), h - text.dp(16))
                WidgetLayout.MEDIUM -> fillMedium(w - text.dp(124), h - text.dp(24))
            }
        }
    }

    /**
     * Puts every view that the fill functions change back as the layout has it. A launcher keeps the widget's
     * views and only applies the changes, so without this a name list or a hidden date would stay after
     * the widget switched to another calendar or size.
     */
    private fun RemoteViews.reset(layout: WidgetLayout) {
        setViewVisibility(R.id.widget_name, View.VISIBLE)
        setInt(R.id.widget_name, "setMaxLines", 1)
        setViewPadding(R.id.widget_name, 0, 0, 0, 0)
        setViewVisibility(R.id.widget_names, View.GONE)
        removeAllViews(R.id.widget_names)
        if (layout != WidgetLayout.MEDIUM) setViewVisibility(R.id.widget_date, View.VISIBLE)
        if (layout == WidgetLayout.STRIP) setTextViewTextSize(R.id.widget_date, TypedValue.COMPLEX_UNIT_SP, 14f)
        if (layout == WidgetLayout.SQUARE || layout == WidgetLayout.MEDIUM) {
            setViewVisibility(R.id.widget_more, View.GONE)
            setInt(R.id.widget_more, "setMaxLines", 1)
            setTextViewTextSize(R.id.widget_more, TypedValue.COMPLEX_UNIT_SP, 14f)
        }
        if (layout == WidgetLayout.MEDIUM) {
            setViewVisibility(R.id.widget_label, View.VISIBLE)
            setViewVisibility(R.id.widget_list, View.GONE)
            setViewVisibility(R.id.widget_divider, View.VISIBLE)
            setViewVisibility(R.id.widget_tomorrow_row, View.VISIBLE)
            setViewVisibility(R.id.widget_tomorrow, View.VISIBLE)
            setViewVisibility(R.id.widget_tomorrow_names, View.GONE)
            removeAllViews(R.id.widget_tomorrow_names)
        }
    }

    private fun RemoteViews.fillCompact(width: Float, height: Float) {
        val day = today.date.localized("dM", locale)
        val nameSize = text.sp(26).coerceAtMost(height * 0.6f / text.lineHeight)
        val isShort: Boolean
        if (chips) {
            isShort = names.size == 1
            val first = today.names.first()
            showRows(R.id.widget_name, R.id.widget_names, listOf(row(first, fit(first, nameSize, width), nameColor)))
        } else {
            isShort = names.size == 1 ||
                text.sizeFor(names.joinToString(), nameSize, width) >= text.dp(14).coerceAtMost(nameSize)
            setTextViewText(R.id.widget_name, if (isShort) names.joinToString() else names.first())
        }

        val more = text.more(names.size - 1)
        val dateSize = text.sp(12).coerceAtMost(height * 0.4f / text.lineHeight)
        setTextViewText(
            R.id.widget_date,
            when {
                isShort -> tagged(context.getString(R.string.widget_small_date, day))
                text.sizeFor(tagged("$more · $day"), dateSize, width) >= text.dp(10).coerceAtMost(dateSize) ->
                    tagged("$more · $day")
                else -> more
            },
        )
    }

    private fun RemoteViews.fillSquare(width: Float, height: Float) {
        val date = tagged(context.getString(R.string.widget_small_date, today.date.localized("dM", locale)))
        val dateSize = text.sizeFor(date, text.sp(12).coerceAtMost(height * 0.18f), width)
        setText(R.id.widget_date, date, dateSize)
        fillRows(width, height - dateSize * text.lineHeight - text.dp(4), text.sp(26))
    }

    private fun RemoteViews.fillStrip(width: Float, height: Float) {
        // The date keeps the room it needs, at most half, and the names get the rest.
        val date = tagged(today.date.localized("EEEdM", locale).replaceFirstChar { it.titlecase(locale) })
        val dateSize = text.sizeFor(date.toString(), text.sp(14).coerceAtMost(height / text.lineHeight), width / 2)
        setText(R.id.widget_date, date, dateSize)
        val namesWidth = width - text.width(date.toString(), dateSize) - text.dp(12)

        val max = text.sp(24).coerceAtMost(height / text.lineHeight)
        val min = text.sp(STRIP_MIN)
        if (chips) {
            showRows(
                R.id.widget_name,
                R.id.widget_names,
                listOf(firstWithMore(today.names, max, min, namesWidth, stripColor, toEnd = true)),
            )
        } else {
            setTextViewText(R.id.widget_name, text.oneLine(names, max, min, namesWidth).first)
        }
    }

    private fun RemoteViews.fillMedium(width: Float, height: Float) {
        setTextViewText(R.id.widget_weekday, today.date.localized("EEE", locale))
        setTextViewText(R.id.widget_day, today.date.dayOfMonth.toString())
        setTextViewText(R.id.widget_month, tagged(today.date.localized("LLL", locale)))

        val labelSize = text.sp(13).coerceAtMost(height * 0.14f)
        val tomorrowSize = text.sp(14).coerceAtMost(height * 0.14f)
        val tomorrowHeight = if (showTomorrow) tomorrowSize * text.lineHeight + text.dp(10) else 0f
        val namesHeight = height - labelSize * text.lineHeight - tomorrowHeight

        // A longer list scrolls rather than getting small. Up to three names stay in view if they can.
        val rowHeight = if (names.size > 3) text.sp(16) * text.lineHeight else minRowHeight
        val isList = names.size > 1 &&
            namesHeight / names.size < rowHeight &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        setViewVisibility(R.id.widget_list, if (isList) View.VISIBLE else View.GONE)
        if (isList) {
            setViewVisibility(R.id.widget_name, View.GONE)
            setViewVisibility(R.id.widget_more, View.GONE)
            // Half of the third name shows that the list goes on.
            fillList(width, text.sp(20).coerceAtMost(namesHeight / 2.5f / text.lineHeight))
        } else {
            fillRows(width, namesHeight, text.sp(32))
        }

        val label = if (today.names.isEmpty()) {
            context.getString(R.string.tab_today)
        } else {
            context.resources.getQuantityString(R.plurals.today_label, names.size)
        }
        val fullLabel = if (isList) "$label · ${names.size}" else label
        setText(R.id.widget_label, fullLabel, text.sizeFor(fullLabel, labelSize, width))

        val visibility = if (showTomorrow) View.VISIBLE else View.GONE
        setViewVisibility(R.id.widget_divider, visibility)
        setViewVisibility(R.id.widget_tomorrow_row, visibility)
        val tomorrowLabel = context.getString(R.string.widget_tomorrow)
        setText(R.id.widget_tomorrow_label, tomorrowLabel, tomorrowSize)
        val tomorrowWidth = width - text.width(tomorrowLabel, tomorrowSize) - text.dp(8)
        val tomorrowMin = text.sp(TOMORROW_MIN)
        if (tomorrow.names.any { it.inRow() }) {
            showRows(
                R.id.widget_tomorrow,
                R.id.widget_tomorrow_names,
                listOf(firstWithMore(tomorrow.names, tomorrowSize, tomorrowMin, tomorrowWidth, nameColor, toEnd = true)),
            )
        } else {
            val (line, size) = text.oneLine(tomorrow.namesOrNobody(), tomorrowSize, tomorrowMin, tomorrowWidth)
            setText(R.id.widget_tomorrow, line, size)
        }
    }

    /** A name per row, at most [max] high. What does not fit is counted in the last one. */
    private fun RemoteViews.fillRows(width: Float, height: Float, max: Float) {
        if (chips) {
            fillRowsWithCodes(width, height, max)
            return
        }
        val shown = names.take(namesInRows(names.size, (height / minRowHeight).toInt()))
        setViewVisibility(R.id.widget_name, View.VISIBLE)
        setTextViewText(R.id.widget_name, shown.joinToString("\n"))
        setInt(R.id.widget_name, "setMaxLines", shown.size)

        val hidden = names.size - shown.size
        // Names fill the space they get, so more space around them keeps several names from crowding it.
        val spare = if (hidden == 0 && names.size > 1) height - names.size * text.sp(24) * text.lineHeight else 0f
        val padding = (spare / 2).toInt().coerceAtLeast(0)
        setViewPadding(R.id.widget_name, 0, padding, 0, padding)
        setViewVisibility(R.id.widget_more, if (hidden > 0) View.VISIBLE else View.GONE)
        if (hidden > 0) {
            val more = text.more(hidden)
            val max = text.sp(14).coerceAtMost(height / (shown.size + 1) / text.lineHeight)
            setText(R.id.widget_more, more, text.sizeFor(more, max, width))
        }
    }

    /** As [fillRows], with the codes of the calendars by each name. */
    private fun RemoteViews.fillRowsWithCodes(width: Float, height: Float, max: Float) {
        val all = today.names
        val count = namesInRows(all.size, (height / minRowHeight).toInt())
        val hidden = all.size - count
        val moreSize = text.sp(14).coerceAtMost(height / (count + 1) / text.lineHeight)
        val rowsHeight = height - if (hidden > 0) moreSize * text.lineHeight else 0f
        // Several names get no larger than they would without the codes.
        val most = (if (all.size > 1) text.sp(24) else max).coerceAtMost(rowsHeight / count / text.lineHeight)
        val shownNames = all.take(count)
        val size = shownNames.minOf { fit(it, most, width) }
        showRows(R.id.widget_name, R.id.widget_names, shownNames.map { row(it, size, nameColor) })
        setViewVisibility(R.id.widget_more, if (hidden > 0) View.VISIBLE else View.GONE)
        if (hidden > 0) {
            val more = text.more(hidden)
            setText(R.id.widget_more, more, text.sizeFor(more, moreSize, width))
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun RemoteViews.fillList(width: Float, size: Float) {
        val items = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1)
        if (chips) {
            today.names.forEachIndexed { index, name ->
                val row = row(name, fit(name, size, width), nameColor)
                row.setOnClickFillInIntent(R.id.widget_row, Intent())
                items.addItem(index.toLong(), row)
            }
            setRemoteAdapter(R.id.widget_list, items.build())
            setPendingIntentTemplate(R.id.widget_list, openApp())
            return
        }
        names.forEachIndexed { index, name ->
            val row = RemoteViews(context.packageName, if (neon) R.layout.widget_list_name_neon else R.layout.widget_list_name)
            row.setText(R.id.widget_list_name, name, text.sizeFor(name, size, width))
            if (theme != null) {
                row.setThemedColor(R.id.widget_list_name, "setTextColor", theme.text)
            } else if (appearance != Appearance.SYSTEM) {
                row.setTextColor(R.id.widget_list_name, colors.getColor(R.color.widget_text))
            }
            row.setOnClickFillInIntent(R.id.widget_list_name, Intent())
            items.addItem(index.toLong(), row)
        }
        setRemoteAdapter(R.id.widget_list, items.build())
        // Rows do not pass taps on to the widget behind them.
        setPendingIntentTemplate(R.id.widget_list, openApp())
    }

    /** The widget before the first choice of calendars: a tap opens the app, which asks for one. */
    private fun RemoteViews.fillChoice(layout: WidgetLayout) {
        val choose = context.getString(R.string.widget_choose)
        when (layout) {
            WidgetLayout.COMPACT -> {
                setTextViewText(R.id.widget_name, choose)
                setViewVisibility(R.id.widget_date, View.GONE)
            }

            WidgetLayout.SQUARE -> {
                setViewVisibility(R.id.widget_date, View.GONE)
                setTextViewText(R.id.widget_name, choose)
                setInt(R.id.widget_name, "setMaxLines", 2)
                setViewVisibility(R.id.widget_more, View.VISIBLE)
                setTextViewText(R.id.widget_more, context.getString(R.string.widget_choose_tap))
            }

            WidgetLayout.STRIP -> {
                setTextViewText(
                    R.id.widget_date,
                    today.date.localized("EEEdM", locale).replaceFirstChar { it.titlecase(locale) },
                )
                val line = SpannableStringBuilder(choose)
                line.setSpan(StyleSpan(Typeface.BOLD), 0, line.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                line.append("\n" + context.getString(R.string.widget_choose_tap), RelativeSizeSpan(0.7f), 0)
                setTextViewText(R.id.widget_name, line)
                setInt(R.id.widget_name, "setMaxLines", 2)
            }

            WidgetLayout.MEDIUM -> {
                setTextViewText(R.id.widget_weekday, today.date.localized("EEE", locale))
                setTextViewText(R.id.widget_day, today.date.dayOfMonth.toString())
                setTextViewText(R.id.widget_month, today.date.localized("LLL", locale))
                setViewVisibility(R.id.widget_label, View.GONE)
                setTextViewText(R.id.widget_name, choose)
                setViewVisibility(R.id.widget_more, View.VISIBLE)
                setTextViewText(R.id.widget_more, context.getString(R.string.widget_choose_long))
                setInt(R.id.widget_more, "setMaxLines", 3)
                setViewVisibility(R.id.widget_divider, View.GONE)
                setViewVisibility(R.id.widget_tomorrow_row, View.GONE)
            }
        }
    }

    /** The color of names, and of the codes beside them. */
    private val nameColor = theme?.text
    private val stripColor = theme?.stripText

    /** The largest size up to [max] at which [name] and its codes fit into [width]. */
    private fun fit(name: Name, max: Float, width: Float): Float {
        val first = text.sizeFor(name.text, max, width - chipWidth(name, max))
        return text.sizeFor(name.text, max, width - chipWidth(name, first))
    }

    /**
     * The first of [names] with its codes, and how many more there are, on one line, never smaller than [min].
     * When that does not fit, the count goes first, and then the name gets shorter. The codes always stay.
     */
    private fun firstWithMore(
        names: List<Name>,
        max: Float,
        min: Float,
        width: Float,
        color: ThemedResource?,
        toEnd: Boolean,
    ): RemoteViews {
        val first = names.first()
        val more = if (names.size > 1) text.more(names.size - 1) else null
        val least = min.coerceAtMost(max)
        fun room(size: Float, withMore: Boolean): Float {
            val moreWidth = if (withMore && more != null) text.width(more, size * MORE) + text.dp(6) else 0f
            return width - chipWidth(first, size) - moreWidth
        }

        val withMore = more?.let { text.largest(max, least) { text.fits(first.text, it, room(it, true)) } }
        val alone = if (withMore == null) text.largest(max, least) { text.fits(first.text, it, room(it, false)) } else null
        val size = withMore ?: alone ?: least
        val shown = more.takeIf { withMore != null }
        // Only a name too long even at the least size is shortened.
        val nameWidth = if (withMore == null && alone == null) room(least, false) else null
        return row(first, size, color, shown?.let { it to size * MORE }, nameWidth).apply {
            if (toEnd) setInt(R.id.widget_row, "setGravity", Gravity.END or Gravity.CENTER_VERTICAL)
        }
    }

    /**
     * A name of [size] pixels with its codes, and perhaps a count of more names in a smaller size.
     * A name wider than [nameWidth] pixels is shortened, so that the codes after it stay in view.
     */
    private fun row(
        name: Name,
        size: Float,
        color: ThemedResource?,
        more: Pair<String, Float>? = null,
        nameWidth: Float? = null,
    ): RemoteViews =
        RemoteViews(context.packageName, if (neon) R.layout.widget_name_row_neon else R.layout.widget_name_row).apply {
            setText(R.id.widget_row_name, name.text, size)
            if (nameWidth != null) setInt(R.id.widget_row_name, "setMaxWidth", nameWidth.toInt().coerceAtLeast(0))
            val codes = name.codes()
            if (codes.isEmpty() && !name.starred) {
                setViewVisibility(R.id.widget_row_chip, View.GONE)
            } else {
                setImageViewBitmap(R.id.widget_row_chip, chip.bitmap(codes, name.starred, size))
                val star = if (name.starred) context.getString(R.string.star_label) else null
                setContentDescription(R.id.widget_row_chip, listOfNotNull(star, codes.ifEmpty { null }).joinToString(", "))
            }
            colorize(R.id.widget_row_name, "setTextColor", color)
            colorize(R.id.widget_row_chip, "setColorFilter", color)
            if (more != null) {
                setViewVisibility(R.id.widget_row_more, View.VISIBLE)
                setText(R.id.widget_row_more, more.first, more.second)
                colorize(R.id.widget_row_more, "setTextColor", color)
            }
        }

    /** Shows [rows] in the [box] instead of the text view [single]. */
    private fun RemoteViews.showRows(@IdRes single: Int, @IdRes box: Int, rows: List<RemoteViews>) {
        setViewVisibility(single, View.GONE)
        setViewVisibility(box, View.VISIBLE)
        removeAllViews(box)
        rows.forEach { addView(box, it) }
    }

    /** Gives a part of a row the color of the theme, or of the chosen appearance. */
    private fun RemoteViews.colorize(@IdRes id: Int, method: String, color: ThemedResource?) {
        when {
            color != null -> setThemedColor(id, method, color)
            // The layouts follow the phone by themselves.
            appearance != Appearance.SYSTEM -> setInt(id, method, colors.getColor(R.color.widget_text))
        }
    }

    /** The codes of the name's calendars, or nothing when the name does not show them. */
    private fun Name.codes() = if (showsCodes(several)) countries.joinToString(" · ") else ""

    private fun chipWidth(name: Name, size: Float) = chip.width(name.codes(), name.starred, size)

    /** Whether the name needs a row of its own: it has a star or shows its codes. */
    private fun Name.inRow() = starred || showsCodes(several)

    private fun RemoteViews.setText(@IdRes id: Int, value: CharSequence, size: Float) {
        setTextViewText(id, value)
        setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_PX, size)
    }

    /** The least height for a name among others. It follows the text size set in the phone. */
    private val minRowHeight = text.sp(12) * text.lineHeight

    private val isDark = appearance == Appearance.DARK

    /** Resources in the appearance chosen in the app. */
    private val colors: Context by lazy {
        val configuration = Configuration(context.resources.configuration).apply {
            val night = if (isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        }
        context.createConfigurationContext(configuration)
    }
    /** The layouts follow the phone, so another appearance has to replace all of their colors. */
    private fun RemoteViews.setColors(layout: WidgetLayout) {
        fun color(@IdRes id: Int, @ColorRes color: Int) = setTextColor(id, colors.getColor(color))
        fun background(@IdRes id: Int, @DrawableRes light: Int, @DrawableRes night: Int) =
            setInt(id, "setBackgroundResource", if (isDark) night else light)

        color(R.id.widget_name, R.color.widget_text)
        when (layout) {
            WidgetLayout.COMPACT, WidgetLayout.SQUARE -> {
                background(android.R.id.background, R.drawable.widget_background_light, R.drawable.widget_background_dark)
                color(R.id.widget_date, R.color.widget_accent)
                if (layout == WidgetLayout.SQUARE) color(R.id.widget_more, R.color.widget_text_muted)
            }

            WidgetLayout.STRIP -> {
                background(
                    android.R.id.background,
                    R.drawable.widget_background_strip_light,
                    R.drawable.widget_background_strip_dark,
                )
                color(R.id.widget_date, R.color.widget_strip_date)
            }

            WidgetLayout.MEDIUM -> {
                background(android.R.id.background, R.drawable.widget_background_light, R.drawable.widget_background_dark)
                background(
                    R.id.widget_date_box,
                    R.drawable.widget_background_date_light,
                    R.drawable.widget_background_date_dark,
                )
                color(R.id.widget_weekday, R.color.widget_date_text)
                color(R.id.widget_day, R.color.widget_date_text)
                color(R.id.widget_month, R.color.widget_date_text)
                color(R.id.widget_label, R.color.widget_text_muted)
                color(R.id.widget_more, R.color.widget_text_muted)
                setInt(R.id.widget_divider, "setBackgroundColor", colors.getColor(R.color.widget_divider))
                color(R.id.widget_tomorrow_label, R.color.widget_text_muted)
                color(R.id.widget_tomorrow, R.color.widget_text)
            }
        }
    }

    /** The colors and backgrounds of a theme. Following the phone, Android picks light or dark itself. */
    private fun RemoteViews.setTheme(layout: WidgetLayout, theme: WidgetTheme) {
        fun text(@IdRes id: Int, color: ThemedResource) = setThemedColor(id, "setTextColor", color)
        fun background(@IdRes id: Int, drawable: ThemedResource) =
            setInt(
                id,
                "setBackgroundResource",
                when (appearance) {
                    Appearance.SYSTEM -> drawable.system
                    Appearance.LIGHT -> drawable.light
                    Appearance.DARK -> drawable.dark
                },
            )

        text(R.id.widget_name, theme.text)
        when (layout) {
            WidgetLayout.COMPACT -> {
                background(android.R.id.background, theme.compact)
                text(R.id.widget_date, theme.accent)
            }

            WidgetLayout.SQUARE -> {
                background(android.R.id.background, theme.square)
                text(R.id.widget_date, theme.accent)
                text(R.id.widget_more, theme.muted)
            }

            WidgetLayout.STRIP -> {
                background(android.R.id.background, theme.strip)
                text(R.id.widget_date, theme.stripDate)
                text(R.id.widget_name, theme.stripText)
            }

            WidgetLayout.MEDIUM -> {
                background(android.R.id.background, theme.medium)
                background(R.id.widget_date_box, theme.date)
                text(R.id.widget_weekday, theme.dateText)
                text(R.id.widget_day, theme.dateText)
                text(R.id.widget_month, theme.dateText)
                text(R.id.widget_label, theme.muted)
                text(R.id.widget_more, theme.muted)
                setThemedColor(R.id.widget_divider, "setBackgroundColor", theme.divider)
                text(R.id.widget_tomorrow_label, theme.muted)
                text(R.id.widget_tomorrow, theme.text)
            }
        }
    }

    private fun RemoteViews.setThemedColor(@IdRes id: Int, method: String, color: ThemedResource) {
        if (appearance == Appearance.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setColor(id, method, color.system)
        } else {
            val dark = when (appearance) {
                // Older Android cannot switch by itself; the widget is redrawn when the app opens.
                Appearance.SYSTEM ->
                    context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                        Configuration.UI_MODE_NIGHT_YES
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            setInt(id, method, context.getColor(if (dark) color.dark else color.light))
        }
    }

    private fun NameDay.namesOrNobody(): List<String> =
        names.map { it.text }.ifEmpty { listOf(context.getString(R.string.nobody)) }

    private fun openApp(): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, NameyActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private companion object {
        /** Android allows no more sizes for one widget. */
        const val MAX_SIZES = 16

        /** How large "and 2 more" is beside a name. */
        const val MORE = 0.8f

        /** The least sizes in sp of names in the strip and of tomorrow's names. Below them, less is shown. */
        const val STRIP_MIN = 16
        const val TOMORROW_MIN = 13
    }
}
