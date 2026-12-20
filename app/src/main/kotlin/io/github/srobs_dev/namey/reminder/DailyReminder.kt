package io.github.srobs_dev.namey.reminder

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.srobs_dev.namey.NameyActivity
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Calendars
import io.github.srobs_dev.namey.data.Language
import io.github.srobs_dev.namey.data.Name
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.setAlarm
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** Shows today's names in a notification every day, if the user turned that on. */
class DailyReminder : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REMIND && Settings(context).dailyReminder) notify(context)
        // Every other action means that Android dropped the alarm or that the clock changed.
        schedule(context)
    }

    private fun notify(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return

        val enabled = Calendars(context).enabled() ?: return
        val calendar = NameDayCalendar.load(context, enabled.map { it.id })
        val localized = Language.apply(context)
        val more = { count: Int -> localized.resources.getQuantityString(R.plurals.widget_more, count, count) }
        val today = calendar.inTurns(LocalDate.now()).names
        val tomorrow = calendar.inTurns(LocalDate.now().plusDays(1)).names
        if (today.isEmpty()) return
        val codes = enabled.size > 1

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                localized.getString(R.string.settings_reminder),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(
                localized.resources.getQuantityString(
                    R.plurals.reminder_title,
                    today.size,
                    namesText(today, codes, more),
                ),
            )
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, NameyActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        if (tomorrow.isNotEmpty()) {
            notification.setContentText(
                localized.getString(R.string.reminder_tomorrow, namesText(tomorrow, codes, more)),
            )
        }
        manager.notify(NOTIFICATION_ID, notification.build())
    }

    companion object {
        private const val ACTION_REMIND = "io.github.srobs_dev.namey.action.REMIND"
        private const val CHANNEL = "daily_reminder"
        private const val NOTIFICATION_ID = 1

        /** Sets or cancels the next reminder to match the current setting. */
        fun schedule(context: Context) {
            val operation = PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, DailyReminder::class.java).setAction(ACTION_REMIND),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            if (Settings(context).dailyReminder) {
                val next = nextReminder(ZonedDateTime.now(), Settings(context).reminderTime).toInstant()
                context.setAlarm(AlarmManager.RTC_WAKEUP, next, operation)
            } else {
                context.getSystemService(AlarmManager::class.java).cancel(operation)
            }
        }

        /** How many names a reminder shows when two or more calendars are on. */
        private const val MAX_NAMES = 3

        /**
         * "Peter, Pavol" with one calendar, as before there were more. With two or more, each name has
         * its calendars in brackets and at most three names come, then "and 2 more":
         * "Adam (SK, CZ), Šárka (CZ)".
         */
        fun namesText(names: List<Name>, codes: Boolean, more: (Int) -> String): String {
            if (!codes) return names.joinToString { it.text }
            val shown = names.take(MAX_NAMES).joinToString { "${it.text} (${it.countries.joinToString()})" }
            return if (names.size > MAX_NAMES) "$shown ${more(names.size - MAX_NAMES)}" else shown
        }

        fun nextReminder(now: ZonedDateTime, time: LocalTime): ZonedDateTime {
            val today = now.toLocalDate().atTime(time).atZone(now.zone)
            return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
        }
    }
}
