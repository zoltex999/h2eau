package dev.zoltex.h2eau.domain.mascotstate

import dev.zoltex.h2eau.domain.rhythm.DayWindow
import dev.zoltex.h2eau.domain.rhythm.Rhythm

enum class MascotMood { NORMAL, TIRED, CRACKED, MELTING, DONE }

object MascotState {

    fun resolve(goalMl: Int, drunkMl: Int, window: DayWindow, minuteOfDay: Int): MascotMood {
        if (drunkMl >= goalMl) return MascotMood.DONE
        if (minuteOfDay >= 21 * 60) return MascotMood.MELTING
        val deficit = Rhythm.deficitMl(goalMl, drunkMl, window, minuteOfDay)
        return when {
            deficit > 900 -> MascotMood.MELTING
            deficit > 600 -> MascotMood.CRACKED
            deficit > 300 -> MascotMood.TIRED
            else -> MascotMood.NORMAL
        }
    }
}

object OverflowGuard {
    const val WINDOW_MILLIS = 60 * 60_000L
    const val LIMIT_ML = 1000

    fun isOverflow(intakes: List<Pair<Long, Int>>, nowMillis: Long): Boolean =
        intakes.filter { it.first > nowMillis - WINDOW_MILLIS && it.first <= nowMillis }.sumOf { it.second } > LIMIT_ML
}
