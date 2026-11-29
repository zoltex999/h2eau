package dev.zoltex.h2eau.notif.receivers

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dev.zoltex.h2eau.container
import dev.zoltex.h2eau.data.repository.AddResult
import dev.zoltex.h2eau.notif.QuickAdd
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("H2eau", "Background work failed", e)
        } finally {
            pending.finish()
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminders = context.container.reminders
        when (intent.action) {
            ACTION_REMINDER -> runAsync { reminders.onReminderAlarm() }
            ACTION_MIDNIGHT -> runAsync { reminders.onMidnight() }
        }
    }

    companion object {
        const val ACTION_REMINDER = "dev.zoltex.h2eau.REMINDER"
        const val ACTION_MIDNIGHT = "dev.zoltex.h2eau.MIDNIGHT"
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = context.container
        when (intent.action) {
            ACTION_ADD -> {
                val volume = intent.getIntExtra(EXTRA_VOLUME, 0)
                runAsync {
                    if (QuickAdd.record(context, volume) is AddResult.Added) {
                        container.reminders.postConfirmation(container.repository.snapshot(), volume)
                    }
                }
            }
            ACTION_SNOOZE -> runAsync { container.reminders.snooze() }
        }
    }

    companion object {
        const val ACTION_ADD = "dev.zoltex.h2eau.ADD"
        const val ACTION_SNOOZE = "dev.zoltex.h2eau.SNOOZE"
        const val EXTRA_VOLUME = "volume"
    }
}

class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        val container = context.container
        runAsync {
            container.reminders.scheduleMidnight()
            container.repository.closeDays()
            container.reminders.refreshAll()
        }
    }

    companion object {
        private val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}
