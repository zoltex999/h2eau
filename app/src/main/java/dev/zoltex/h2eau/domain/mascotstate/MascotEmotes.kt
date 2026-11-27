package dev.zoltex.h2eau.domain.mascotstate

import dev.zoltex.h2eau.domain.rhythm.DayWindow
import dev.zoltex.h2eau.domain.scheduler.MessageTones

enum class Emote { SLEEP, HEART, ALERT }

object MascotEmotes {
    const val FLAME_STREAK = 7

    fun emote(mood: MascotMood, window: DayWindow, minuteOfDay: Int): Emote? = when {
        minuteOfDay < window.wakeMinute && mood != MascotMood.DONE -> Emote.SLEEP
        mood == MascotMood.DONE -> Emote.HEART
        mood == MascotMood.CRACKED || mood == MascotMood.MELTING -> Emote.ALERT
        else -> null
    }

    fun hasFlame(streak: Int): Boolean = streak >= FLAME_STREAK

    fun minutesBeforeMidnight(minuteOfDay: Int, streak: Int, reached: Boolean): Int? =
        if (!reached && streak > 0 && minuteOfDay >= MessageTones.STREAK_DANGER_HOUR * 60) 1440 - minuteOfDay else null
}
