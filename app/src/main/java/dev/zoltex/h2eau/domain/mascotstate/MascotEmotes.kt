package dev.zoltex.h2eau.domain.mascotstate

import dev.zoltex.h2eau.domain.rhythm.DayWindow

enum class Emote { SLEEP, HEART, ALERT }

object MascotEmotes {
    const val FLAME_STREAK = 7

    fun isSleepy(window: DayWindow, minuteOfDay: Int): Boolean =
        Math.floorMod(minuteOfDay - window.wakeMinute, 1440) >= window.awakeMinutes - 60

    fun emote(mood: MascotMood, window: DayWindow, minuteOfDay: Int): Emote? = when {
        isSleepy(window, minuteOfDay) -> Emote.SLEEP
        mood == MascotMood.DONE -> Emote.HEART
        mood == MascotMood.CRACKED || mood == MascotMood.MELTING -> Emote.ALERT
        else -> null
    }

    fun hasFlame(streak: Int): Boolean = streak >= FLAME_STREAK
}
