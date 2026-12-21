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
import io.github.srobs_dev.namey.data.NameDay
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.data.ReminderMode
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.localized
import io.github.srobs_dev.namey.setAlarm
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * At most one notification a day, at the time the user chose: every day with today's and tomorrow's
 * names, or only when a name with a star has its name day today or a few days from now.
 */
class DailyReminder : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REMIND && Settings(context).reminderMode != ReminderMode.OFF) notify(context)
        // Every other action means that Android dropped the alarm or that the clock changed.
        schedule(context)
    }

    private fun notify(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return

        val settings = Settings(context)
        val enabled = Calendars(context).enabled() ?: return
        val calendar = NameDayCalendar.loadWithStars(context, enabled.map { it.id })
        val date = LocalDate.now()
        val ahead = settings.starredAhead
        val plan = plan(
            mode = settings.reminderMode,
            today = calendar.inTurns(date),
            tomorrow = calendar.inTurns(date.plusDays(1)),
            ahead = if (ahead > 1) calendar.on(date.plusDays(ahead.toLong())) else null,
            aheadDays = ahead,
        ) ?: return

        val localized = Language.apply(context)
        val resources = localized.resources
        val locale = resources.configuration.locales[0]
        val several = enabled.size > 1
        val more = { count: Int -> resources.getQuantityString(R.plurals.widget_more, count, count) }
        fun names(part: Part) = namesText(part.names, several, more)
        val title = when (plan.title.days) {
            0 -> if (plan.title.names.isEmpty()) {
                localized.getString(R.string.reminder_nobody_today)
            } else {
                resources.getQuantityString(R.plurals.reminder_title, plan.title.names.size, names(plan.title))
            }
            1 -> resources.getQuantityString(R.plurals.reminder_title_tomorrow, plan.title.names.size, names(plan.title))
            3 -> resources.getQuantityString(R.plurals.reminder_title_in_3, plan.title.names.size, names(plan.title))
            else -> resources.getQuantityString(R.plurals.reminder_title_in_7, plan.title.names.size, names(plan.title))
        }
        val lines = plan.lines.map { part ->
            when (part.days) {
                -1 -> part.date.localized("EEEEdMMMM", locale).replaceFirstChar { it.titlecase(locale) }
                1 -> localized.getString(R.string.reminder_tomorrow, names(part))
                3 -> localized.getString(R.string.reminder_in_3, names(part), part.date.localized("EEEdM", locale))
                else -> localized.getString(R.string.reminder_in_7, names(part), part.date.localized("EEEdM", locale))
            }
        }

        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, localized.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, NameyActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        if (lines.isNotEmpty()) {
            val text = lines.joinToString(" · ")
            notification.setContentText(text).setStyle(Notification.BigTextStyle().bigText(text))
        }
        manager.notify(NOTIFICATION_ID, notification.build())
    }

    /**
     * Names on a day [days] from today, or a line with only the [date] when [days] is -1.
     */
    data class Part(val days: Int, val date: LocalDate, val names: List<Name>)

    /** What one notification says: a title and the lines under it. */
    data class Plan(val title: Part, val lines: List<Part>)

    companion object {
        private const val ACTION_REMIND = "io.github.srobs_dev.namey.action.REMIND"

        /** The channel of the daily reminder since the first version; its new name is "Name days". */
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
            val settings = Settings(context)
            if (settings.reminderMode != ReminderMode.OFF) {
                val next = nextReminder(ZonedDateTime.now(), settings.reminderTime).toInstant()
                context.setAlarm(AlarmManager.RTC_WAKEUP, next, operation)
            } else {
                context.getSystemService(AlarmManager::class.java).cancel(operation)
            }
        }

        /**
         * What today's notification says, or null when none comes. [ahead] is the day [aheadDays] from
         * today, when that is more than one day; tomorrow's names with a star are in [tomorrow].
         */
        fun plan(mode: ReminderMode, today: NameDay, tomorrow: NameDay, ahead: NameDay?, aheadDays: Int): Plan? {
            val aheadPart = ahead?.names?.filter { it.starred }?.takeIf { it.isNotEmpty() }
                ?.let { Part(aheadDays, ahead.date, it) }
            return when (mode) {
                ReminderMode.OFF -> null

                ReminderMode.DAILY -> {
                    // On a day without names, only a name with a star ahead makes it worth a notification.
                    val starredTomorrow = aheadDays == 1 && tomorrow.names.any { it.starred }
                    if (today.names.isEmpty() && aheadPart == null && !starredTomorrow) return null
                    val lines = listOfNotNull(
                        tomorrow.names.takeIf { it.isNotEmpty() }?.let { Part(1, tomorrow.date, it) },
                        aheadPart,
                    )
                    Plan(Part(0, today.date, today.names), lines)
                }

                ReminderMode.STARRED -> {
                    val todays = today.names.filter { it.starred }
                    val tomorrows = if (aheadDays == 1) tomorrow.names.filter { it.starred } else emptyList()
                    val tomorrowPart = tomorrows.takeIf { it.isNotEmpty() }?.let { Part(1, tomorrow.date, it) }
                    when {
                        todays.isNotEmpty() -> Plan(Part(0, today.date, todays), listOfNotNull(tomorrowPart, aheadPart))
                        tomorrowPart != null -> Plan(tomorrowPart, listOf(Part(-1, tomorrow.date, emptyList())))
                        aheadPart != null -> Plan(aheadPart, listOf(Part(-1, aheadPart.date, emptyList())))
                        else -> null
                    }
                }
            }
        }

        /** How many names a reminder shows when some of them have codes. */
        private const val MAX_NAMES = 3

        /**
         * "Peter, Pavol" when no name needs a code. Otherwise each name has its calendars in brackets
         * and at most three names come, then "and 2 more": "Adam (SK, CZ), Šárka ★ (CZ)".
         * A name with a star has it after the name.
         */
        fun namesText(names: List<Name>, severalCalendars: Boolean, more: (Int) -> String): String {
            fun Name.label() = if (starred) "$text ★" else text
            if (names.none { it.showsCodes(severalCalendars) }) return names.joinToString { it.label() }
            val shown = names.take(MAX_NAMES).joinToString {
                if (it.showsCodes(severalCalendars)) "${it.label()} (${it.countries.joinToString()})" else it.label()
            }
            return if (names.size > MAX_NAMES) "$shown ${more(names.size - MAX_NAMES)}" else shown
        }

        fun nextReminder(now: ZonedDateTime, time: LocalTime): ZonedDateTime {
            val today = now.toLocalDate().atTime(time).atZone(now.zone)
            return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
        }
    }
}
