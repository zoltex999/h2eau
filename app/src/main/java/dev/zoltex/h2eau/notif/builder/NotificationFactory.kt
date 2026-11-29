package dev.zoltex.h2eau.notif.builder

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.widget.RemoteViews
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.zoltex.h2eau.MainActivity
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.domain.scheduler.MessageTone
import dev.zoltex.h2eau.notif.channels.NotificationChannels
import dev.zoltex.h2eau.notif.receivers.ActionReceiver
import dev.zoltex.h2eau.ui.pixel.MascotLook

class NotificationFactory(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    fun canPost(): Boolean =
        manager.areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    fun accentTitle(text: String): CharSequence = SpannableString(text).apply {
        setSpan(ForegroundColorSpan(ACCENT), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    fun titles(tone: MessageTone): Array<String> = context.resources.getStringArray(
        when (tone) {
            MessageTone.ON_TRACK -> R.array.notif_on_track_titles
            MessageTone.SLIGHTLY_BEHIND -> R.array.notif_slightly_behind_titles
            MessageTone.FAR_BEHIND -> R.array.notif_far_behind_titles
            MessageTone.STREAK_DANGER -> R.array.notif_streak_titles
            MessageTone.IGNORED -> R.array.notif_ignored_titles
            MessageTone.GOAL_REACHED -> R.array.notif_goal_titles
            MessageTone.CHEST_READY -> R.array.notif_chest_titles
        },
    )

    fun bodies(tone: MessageTone): Array<String> = context.resources.getStringArray(
        when (tone) {
            MessageTone.ON_TRACK -> R.array.notif_on_track_bodies
            MessageTone.SLIGHTLY_BEHIND -> R.array.notif_slightly_behind_bodies
            MessageTone.FAR_BEHIND -> R.array.notif_far_behind_bodies
            MessageTone.STREAK_DANGER -> R.array.notif_streak_bodies
            MessageTone.IGNORED -> R.array.notif_ignored_bodies
            MessageTone.GOAL_REACHED -> R.array.notif_goal_bodies
            MessageTone.CHEST_READY -> R.array.notif_chest_bodies
        },
    )

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_DAY)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(action: String, volumeMl: Int, requestCode: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, ActionReceiver::class.java).setAction(action).putExtra(ActionReceiver.EXTRA_VOLUME, volumeMl),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun contentView(layout: Int, title: String, body: String, mascot: Bitmap) =
        RemoteViews(context.packageName, layout).apply {
            setTextViewText(R.id.notif_title, title)
            setTextViewText(R.id.notif_body, body)
            setImageViewBitmap(R.id.notif_mascot, mascot)
        }

    private fun builder(channel: String, title: String, body: String, look: MascotLook): NotificationCompat.Builder {
        val mascot = MascotBitmap.render(look)
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_drop)
            .setColor(ACCENT)
            .setContentTitle(accentTitle(title))
            .setContentText(body)
            .setLargeIcon(mascot)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(contentView(R.layout.notif_collapsed, title, body, mascot))
            .setCustomBigContentView(contentView(R.layout.notif_expanded, title, body, mascot))
            .setContentIntent(openApp())
            .setAutoCancel(true)
    }

    fun reminder(channel: String, title: String, body: String, look: MascotLook, containers: List<Int>): Notification =
        builder(channel, title, body, look)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, context.getString(R.string.notif_action_add, formatMl(containers[0])), action(ActionReceiver.ACTION_ADD, containers[0], 10))
            .addAction(0, context.getString(R.string.notif_action_add, formatMl(containers[1])), action(ActionReceiver.ACTION_ADD, containers[1], 11))
            .addAction(0, context.getString(R.string.notif_action_snooze), action(ActionReceiver.ACTION_SNOOZE, 0, 12))
            .build()

    fun confirmation(volumeMl: Int, remainingMl: Int, look: MascotLook): Notification {
        val body = if (remainingMl == 0) context.getString(R.string.notif_confirm_done)
        else context.getString(R.string.notif_confirm_body, formatMl(remainingMl))
        return builder(NotificationChannels.REMINDERS, context.getString(R.string.notif_confirm_title, formatMl(volumeMl)), body, look)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(CONFIRMATION_TIMEOUT_MILLIS)
            .build()
    }

    fun reward(title: String, body: String, look: MascotLook): Notification =
        builder(NotificationChannels.REWARDS, title, body, look)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

    @RequiresApi(36)
    fun progress(snapshot: TodaySnapshot, look: MascotLook): Notification {
        val goal = snapshot.goal.totalMl.coerceAtLeast(1)
        val style = Notification.ProgressStyle()
            .setProgressSegments(listOf(Notification.ProgressStyle.Segment(goal).setColor(ACCENT)))
            .setProgress(snapshot.drunkMl.coerceIn(0, goal))
            .setProgressTrackerIcon(Icon.createWithBitmap(MascotBitmap.render(look, 96, background = false)))
        val builder = Notification.Builder(context, NotificationChannels.PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_drop)
            .setColor(ACCENT)
            .setContentTitle(accentTitle(context.getString(R.string.notif_progress_title, formatMl(snapshot.remainingMl))))
            .setContentText(context.getString(R.string.notif_progress_text, formatMl(snapshot.drunkMl), formatMl(snapshot.goal.totalMl)))
            .setContentIntent(openApp())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setStyle(style)
        builder.setShortCriticalText("${formatMl(snapshot.remainingMl)} ${context.getString(R.string.unit_ml)}")
        if (Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1) builder.setRequestPromotedOngoing(true)
        return builder.build()
    }

    @SuppressLint("MissingPermission")
    fun post(id: Int, notification: Notification): Boolean {
        if (!canPost()) return false
        manager.notify(id, notification)
        return true
    }

    fun cancel(id: Int) = manager.cancel(id)

    companion object {
        const val ID_REMINDER = 1
        const val ID_REWARD = 2
        const val ID_PROGRESS = 3
        const val ID_TEST = 100
        const val ACCENT = 0xFF6EC1FF.toInt()
        const val CONFIRMATION_TIMEOUT_MILLIS = 4_000L
    }
}
