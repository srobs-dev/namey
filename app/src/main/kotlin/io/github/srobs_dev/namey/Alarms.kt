package io.github.srobs_dev.namey

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import java.time.Duration
import java.time.Instant

// The shortest window Android accepts without the exact-alarm permission.
private val MAX_DELAY = Duration.ofMinutes(10)

/** Runs [operation] at [time] or a few minutes later; [type] is one of the [AlarmManager] types. */
fun Context.setAlarm(type: Int, time: Instant, operation: PendingIntent) {
    getSystemService(AlarmManager::class.java)
        .setWindow(type, time.toEpochMilli(), MAX_DELAY.toMillis(), operation)
}
