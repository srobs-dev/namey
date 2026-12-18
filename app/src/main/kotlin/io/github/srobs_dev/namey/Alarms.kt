package io.github.srobs_dev.namey

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import java.time.Duration
import java.time.Instant

// The shortest window Android accepts for an alarm that is not exact.
private val MAX_DELAY = Duration.ofMinutes(10)

/** Runs [operation] at [time], even when the app is closed; [type] is one of the [AlarmManager] types. */
fun Context.setAlarm(type: Int, time: Instant, operation: PendingIntent) {
    val alarms = getSystemService(AlarmManager::class.java)
    // Android 12 lets people turn exact alarms off.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
        alarms.setExactAndAllowWhileIdle(type, time.toEpochMilli(), operation)
    } else {
        alarms.setWindow(type, time.toEpochMilli(), MAX_DELAY.toMillis(), operation)
    }
}
