package dev.zoltex.h2eau.notif

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dev.zoltex.h2eau.notif.receivers.AlarmReceiver

class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    fun scheduleReminder(atMillis: Long) = set(atMillis, pending(AlarmReceiver.ACTION_REMINDER, 1))

    fun cancelReminder() = alarmManager.cancel(pending(AlarmReceiver.ACTION_REMINDER, 1))

    fun scheduleMidnight(atMillis: Long) = set(atMillis, pending(AlarmReceiver.ACTION_MIDNIGHT, 2))

    private fun set(atMillis: Long, intent: PendingIntent) {
        if (canScheduleExact()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
                return
            } catch (_: SecurityException) {
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
    }

    private fun pending(action: String, requestCode: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, AlarmReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
