package io.github.srobs_dev.namey.widget

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.CalendarInfo
import io.github.srobs_dev.namey.data.Calendars
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.data.Theme

/**
 * Only in debug builds: hosts the widget in its four sizes, as a launcher would, for tests in the emulator.
 * Needs `adb shell appwidget grantbind --package <package>` once. Extras: theme, appearance, sizes (like "170x64,360x180", in dp), calendar (an id such as "cz" for widgets with one calendar).
 * Started again with `--activity-single-top`, it changes the widgets already shown, as a launcher does: calendar
 * ("app" for the calendars on in the app) and sizes.
 */
class WidgetPreviewActivity : Activity() {
    private lateinit var host: AppWidgetHost
    private val shown = mutableListOf<Pair<Int, View>>()

    @SuppressLint("SetTextI18n") // A message for the developer only.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            setContentView(TextView(this).apply { text = "Needs Android 12 or newer." })
            return
        }
        val settings = Settings(this)
        intent.getStringExtra("theme")?.let { settings.theme = Theme.valueOf(it) }
        intent.getStringExtra("appearance")?.let { settings.appearance = Appearance.valueOf(it) }

        host = AppWidgetHost(this, HOST_ID).apply { deleteHost() }
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, NameDayWidget::class.java)
        val scale = resources.displayMetrics.density
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(0x6E, 0x7B, 0x8A))
            setPadding((16 * scale).toInt(), (48 * scale).toInt(), (16 * scale).toInt(), 0)
        }
        val sizes = (intent.getStringExtra("sizes") ?: "170x64,170x170,360x70,360x180").split(",").map { size ->
            size.split("x").let { it[0].toInt() to it[1].toInt() }
        }
        for ((width, height) in sizes) {
            val id = host.allocateAppWidgetId()
            if (!manager.bindAppWidgetIdIfAllowed(id, provider)) {
                column.addView(TextView(this).apply { text = "Run: adb shell appwidget grantbind --package $packageName" })
                break
            }
            intent.getStringExtra("calendar")?.let { Calendars(this).setForWidget(id, CalendarInfo.find(it)) }
            val view = host.createView(this, id, manager.getAppWidgetInfo(id)).apply { setPadding(0, 0, 0, 0) }
            column.addView(
                view,
                LinearLayout.LayoutParams((width * scale).toInt(), (height * scale).toInt()).apply {
                    bottomMargin = (16 * scale).toInt()
                },
            )
            view.updateAppWidgetSize(Bundle(), listOf(SizeF(width.toFloat(), height.toFloat())))
            shown += id to view
        }
        setContentView(column)
        NameDayWidget.refresh(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!::host.isInitialized) return
        val scale = resources.displayMetrics.density
        intent.getStringExtra("calendar")?.let { id ->
            val calendars = Calendars(this)
            shown.forEach { (widget, _) ->
                if (id == "app") calendars.forgetWidget(widget) else calendars.setForWidget(widget, CalendarInfo.find(id))
                NameDayWidget.update(this, widget)
            }
        }
        intent.getStringExtra("sizes")?.split(",")?.zip(shown)?.forEach { (size, widget) ->
            val (width, height) = size.split("x").map { it.toInt() }
            widget.second.layoutParams = widget.second.layoutParams.apply {
                this.width = (width * scale).toInt()
                this.height = (height * scale).toInt()
            }
            (widget.second as AppWidgetHostView).updateAppWidgetSize(Bundle(), listOf(SizeF(width.toFloat(), height.toFloat())))
        }
    }

    override fun onStart() {
        super.onStart()
        if (::host.isInitialized) host.startListening()
    }

    override fun onStop() {
        if (::host.isInitialized) host.stopListening()
        super.onStop()
    }

    override fun onDestroy() {
        if (::host.isInitialized) host.deleteHost()
        super.onDestroy()
    }

    private companion object {
        const val HOST_ID = 4711
    }
}
