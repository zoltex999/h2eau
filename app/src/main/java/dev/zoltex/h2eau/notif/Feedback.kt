package dev.zoltex.h2eau.notif

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dev.zoltex.h2eau.data.datastore.UserSettings

class Feedback(private val context: Context) {

    fun play(settings: UserSettings) {
        val notifications = context.getSystemService(NotificationManager::class.java)
        if (notifications.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) return
        val ringer = context.getSystemService(AudioManager::class.java).ringerMode
        if (settings.sound && ringer == AudioManager.RINGER_MODE_NORMAL) {
            RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.play()
        }
        if (settings.vibration && ringer != AudioManager.RINGER_MODE_SILENT) {
            vibrator().vibrate(VibrationEffect.createWaveform(longArrayOf(0, 40, 90, 60), -1))
        }
    }

    private fun vibrator(): Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.getSystemService(VibratorManager::class.java).defaultVibrator
        else context.getSystemService(Vibrator::class.java)
}
