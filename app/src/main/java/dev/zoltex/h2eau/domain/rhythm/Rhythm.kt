package dev.zoltex.h2eau.domain.rhythm

import kotlin.math.roundToInt

data class DayWindow(val wakeMinute: Int, val bedMinute: Int) {

    val awakeMinutes: Int
        get() = Math.floorMod(bedMinute - wakeMinute, 1440).let { if (it == 0) 1440 else it }

    val reminderEndMinute: Int
        get() = (wakeMinute + awakeMinutes - 60).coerceAtMost(1440)

    fun elapsedFraction(minuteOfDay: Int): Double =
        if (minuteOfDay < wakeMinute) 0.0
        else ((minuteOfDay - wakeMinute).toDouble() / awakeMinutes).coerceAtMost(1.0)
}

object Rhythm {

    fun expectedMl(goalMl: Int, window: DayWindow, minuteOfDay: Int): Int =
        (goalMl * window.elapsedFraction(minuteOfDay)).roundToInt()

    fun deficitMl(goalMl: Int, drunkMl: Int, window: DayWindow, minuteOfDay: Int): Int =
        expectedMl(goalMl, window, minuteOfDay) - drunkMl
}
