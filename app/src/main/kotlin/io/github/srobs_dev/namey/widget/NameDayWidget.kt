package io.github.srobs_dev.namey.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.RequiresApi
import io.github.srobs_dev.namey.NameyActivity
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.NameDay
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.data.Settings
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
        val content = WidgetContent(context)
        ids.forEach { manager.updateAppWidget(it, content.viewsFor(manager.getAppWidgetOptions(it))) }
        scheduleNextDay(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        options: Bundle,
    ) {
        manager.updateAppWidget(id, WidgetContent(context).viewsFor(options))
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

        private fun refreshIntent(context: Context) =
            Intent(context, NameDayWidget::class.java).setAction(ACTION_REFRESH)
    }
}

/** Fills the widget layouts with the names for today and tomorrow. */
private class WidgetContent(private val context: Context) {
    private val locale = context.resources.configuration.locales[0]
    private val showTomorrow = Settings(context).showTomorrow
    private val appearance = Settings(context).appearance
    private val theme = widgetTheme(Settings(context).theme)
    private val neon = Settings(context).theme == Theme.NEON
    private val text = WidgetText(context)
    private val today: NameDay
    private val tomorrow: NameDay

    init {
        val calendar = NameDayCalendar.load(context)
        val date = LocalDate.now()
        today = calendar.on(date)
        tomorrow = calendar.on(date.plusDays(1))
    }

    private val names = today.namesOrNobody()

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
            setOnClickPendingIntent(android.R.id.background, openApp())
            when (layout) {
                WidgetLayout.COMPACT -> fillCompact(w - text.dp(32), h - text.dp(12))
                WidgetLayout.SQUARE -> fillSquare(w - text.dp(32), h - text.dp(24))
                WidgetLayout.STRIP -> fillStrip((w - text.dp(52)) * 2 / 3, h - text.dp(16))
                WidgetLayout.MEDIUM -> fillMedium(w - text.dp(124), h - text.dp(24))
            }
        }
    }

    private fun RemoteViews.fillCompact(width: Float, height: Float) {
        val day = today.date.localized("dM", locale)
        val nameSize = text.sp(26).coerceAtMost(height * 0.6f / text.lineHeight)
        val isShort = names.size == 1 ||
            text.sizeFor(names.joinToString(), nameSize, width) >= text.dp(14).coerceAtMost(nameSize)
        setTextViewText(R.id.widget_name, if (isShort) names.joinToString() else names.first())

        val more = text.more(names.size - 1)
        val dateSize = text.sp(12).coerceAtMost(height * 0.4f / text.lineHeight)
        setTextViewText(
            R.id.widget_date,
            when {
                isShort -> context.getString(R.string.widget_small_date, day)
                text.sizeFor("$more · $day", dateSize, width) >= text.dp(10).coerceAtMost(dateSize) -> "$more · $day"
                else -> more
            },
        )
    }

    private fun RemoteViews.fillSquare(width: Float, height: Float) {
        val date = context.getString(R.string.widget_small_date, today.date.localized("dM", locale))
        val dateSize = text.sizeFor(date, text.sp(12).coerceAtMost(height * 0.18f), width)
        setText(R.id.widget_date, date, dateSize)
        fillRows(width, height - dateSize * text.lineHeight - text.dp(4))
    }

    private fun RemoteViews.fillStrip(width: Float, height: Float) {
        setTextViewText(
            R.id.widget_date,
            today.date.localized("EEEdM", locale).replaceFirstChar { it.titlecase(locale) },
        )
        val max = text.sp(24).coerceAtMost(height / text.lineHeight)
        setTextViewText(R.id.widget_name, text.oneLine(names, max, text.dp(16), width))
    }

    private fun RemoteViews.fillMedium(width: Float, height: Float) {
        setTextViewText(R.id.widget_weekday, today.date.localized("EEE", locale))
        setTextViewText(R.id.widget_day, today.date.dayOfMonth.toString())
        setTextViewText(R.id.widget_month, today.date.localized("LLL", locale))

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
            fillRows(width, namesHeight)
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
        val line = text.oneLine(tomorrow.namesOrNobody(), tomorrowSize, tomorrowSize * 0.85f, tomorrowWidth)
        setText(R.id.widget_tomorrow, line, text.sizeFor(line.toString(), tomorrowSize, tomorrowWidth))
    }

    /** A name per row. What does not fit is counted in the last one. */
    private fun RemoteViews.fillRows(width: Float, height: Float) {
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

    @RequiresApi(Build.VERSION_CODES.S)
    private fun RemoteViews.fillList(width: Float, size: Float) {
        val items = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1)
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
    }
}
