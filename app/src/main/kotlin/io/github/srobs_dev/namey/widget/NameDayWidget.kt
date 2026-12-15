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
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import io.github.srobs_dev.namey.MainActivity
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.NameDay
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.localized
import io.github.srobs_dev.namey.setAlarm
import java.time.LocalDate
import java.time.ZoneId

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
                if (ids.isNotEmpty()) onUpdate(context, manager, ids)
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
    private val today: NameDay
    private val tomorrow: NameDay

    init {
        val calendar = NameDayCalendar.load(context)
        val date = LocalDate.now()
        today = calendar.on(date)
        tomorrow = calendar.on(date.plusDays(1))
    }

    fun viewsFor(options: Bundle): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return RemoteViews(
                WidgetLayout.entries.associate {
                    SizeF(it.minWidth.toFloat(), it.minHeight.toFloat()) to views(it)
                },
            )
        }
        fun size(key: String) = options.getInt(key)
        val landscape = WidgetLayout.closestTo(
            size(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH),
            size(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
        )
        val portrait = WidgetLayout.closestTo(
            size(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
            size(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT),
        )
        return RemoteViews(views(landscape), views(portrait))
    }

    private fun views(layout: WidgetLayout) =
        RemoteViews(
            context.packageName,
            if (appearance == Appearance.SYSTEM) layout.resource else layout.fixedResource,
        ).apply {
            if (appearance != Appearance.SYSTEM) setColors(layout, dark = appearance == Appearance.DARK)
            setOnClickPendingIntent(android.R.id.background, openApp())
            setTextViewText(R.id.widget_name, today.names(layout.nameSeparator))
            if (layout.nameSeparator == "\n") {
                setInt(R.id.widget_name, "setMaxLines", today.names.size.coerceAtLeast(1))
            }
            when (layout) {
                WidgetLayout.COMPACT, WidgetLayout.SMALL -> setTextViewText(
                    R.id.widget_date,
                    context.getString(R.string.widget_small_date, today.date.localized("dM", locale)),
                )

                WidgetLayout.STRIP -> setTextViewText(
                    R.id.widget_date,
                    today.date.localized("EEEdM", locale).replaceFirstChar { it.titlecase(locale) },
                )

                WidgetLayout.MEDIUM -> {
                    setTextViewText(R.id.widget_weekday, today.date.localized("EEE", locale))
                    setTextViewText(R.id.widget_day, today.date.dayOfMonth.toString())
                    setTextViewText(R.id.widget_month, today.date.localized("LLL", locale))
                    setTextViewText(
                        R.id.widget_label,
                        if (today.names.isEmpty()) {
                            context.getString(R.string.tab_today)
                        } else {
                            context.resources.getQuantityString(R.plurals.today_label, today.names.size)
                        },
                    )
                    val visibility = if (showTomorrow) View.VISIBLE else View.GONE
                    setViewVisibility(R.id.widget_divider, visibility)
                    setViewVisibility(R.id.widget_tomorrow_row, visibility)
                    setTextViewText(R.id.widget_tomorrow_label, context.getString(R.string.widget_tomorrow))
                    setTextViewText(R.id.widget_tomorrow, tomorrow.names(", "))
                }
            }
        }

    /** The layouts follow the phone, so another appearance has to replace all of their colors. */
    private fun RemoteViews.setColors(layout: WidgetLayout, dark: Boolean) {
        val configuration = Configuration(context.resources.configuration).apply {
            val night = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        }
        val colors = context.createConfigurationContext(configuration)
        fun text(@IdRes id: Int, @ColorRes color: Int) = setTextColor(id, colors.getColor(color))
        fun background(@IdRes id: Int, @DrawableRes light: Int, @DrawableRes night: Int) =
            setInt(id, "setBackgroundResource", if (dark) night else light)

        text(R.id.widget_name, R.color.widget_text)
        when (layout) {
            WidgetLayout.COMPACT, WidgetLayout.SMALL -> {
                background(android.R.id.background, R.drawable.widget_background_light, R.drawable.widget_background_dark)
                text(R.id.widget_date, R.color.widget_accent)
            }

            WidgetLayout.STRIP -> {
                background(
                    android.R.id.background,
                    R.drawable.widget_background_strip_light,
                    R.drawable.widget_background_strip_dark,
                )
                text(R.id.widget_date, R.color.widget_strip_date)
            }

            WidgetLayout.MEDIUM -> {
                background(android.R.id.background, R.drawable.widget_background_light, R.drawable.widget_background_dark)
                background(
                    R.id.widget_date_box,
                    R.drawable.widget_background_date_light,
                    R.drawable.widget_background_date_dark,
                )
                text(R.id.widget_weekday, R.color.widget_date_text)
                text(R.id.widget_day, R.color.widget_date_text)
                text(R.id.widget_month, R.color.widget_date_text)
                text(R.id.widget_label, R.color.widget_text_muted)
                setInt(R.id.widget_divider, "setBackgroundColor", colors.getColor(R.color.widget_divider))
                text(R.id.widget_tomorrow_label, R.color.widget_text_muted)
                text(R.id.widget_tomorrow, R.color.widget_text)
            }
        }
    }

    private fun NameDay.names(separator: String): String =
        names.joinToString(separator).ifEmpty { context.getString(R.string.nobody) }

    private fun openApp(): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}
