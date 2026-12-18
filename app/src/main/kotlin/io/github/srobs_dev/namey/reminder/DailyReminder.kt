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

        val calendar = NameDayCalendar.load(context)
        val today = calendar.on(LocalDate.now()).names.map { it.text }
        val tomorrow = calendar.on(LocalDate.now().plusDays(1)).names.map { it.text }
        if (today.isEmpty()) return

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.settings_reminder),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(
                context.resources.getQuantityString(
                    R.plurals.reminder_title,
                    today.size,
                    today.joinToString(),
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
                context.getString(R.string.reminder_tomorrow, tomorrow.joinToString()),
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

        fun nextReminder(now: ZonedDateTime, time: LocalTime): ZonedDateTime {
            val today = now.toLocalDate().atTime(time).atZone(now.zone)
            return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
        }
    }
}
