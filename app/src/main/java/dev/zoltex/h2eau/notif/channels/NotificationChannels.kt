package dev.zoltex.h2eau.notif.channels

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import dev.zoltex.h2eau.R

object NotificationChannels {
    const val REMINDERS = "reminders"
    const val STREAK = "streak"
    const val REWARDS = "rewards"
    const val PROGRESS = "progress"

    fun ensure(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                channel(context, REMINDERS, R.string.channel_reminders, R.string.channel_reminders_desc, NotificationManager.IMPORTANCE_HIGH),
                channel(context, STREAK, R.string.channel_streak, R.string.channel_streak_desc, NotificationManager.IMPORTANCE_HIGH),
                channel(context, REWARDS, R.string.channel_rewards, R.string.channel_rewards_desc, NotificationManager.IMPORTANCE_DEFAULT),
                channel(context, PROGRESS, R.string.channel_progress, R.string.channel_progress_desc, NotificationManager.IMPORTANCE_LOW),
            ),
        )
    }

    private fun channel(context: Context, id: String, name: Int, description: Int, importance: Int) =
        NotificationChannel(id, context.getString(name), importance).apply {
            this.description = context.getString(description)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(id != PROGRESS)
        }
}
