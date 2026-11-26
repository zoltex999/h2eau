package dev.zoltex.h2eau.domain.scheduler

import dev.zoltex.h2eau.domain.formatMl
import java.time.LocalTime
import kotlin.random.Random

enum class MessageTone {
    ON_TRACK,
    SLIGHTLY_BEHIND,
    FAR_BEHIND,
    STREAK_DANGER,
    IGNORED,
    GOAL_REACHED,
    CHEST_READY,
}

object MessageTones {
    const val STREAK_DANGER_HOUR = 20

    fun forReminder(deficitMl: Int, time: LocalTime, streak: Int, ignoredInRow: Int): MessageTone = when {
        ignoredInRow == ReminderPlanner.IGNORED_LIMIT -> MessageTone.IGNORED
        time.hour >= STREAK_DANGER_HOUR && streak > 0 -> MessageTone.STREAK_DANGER
        deficitMl > 600 -> MessageTone.FAR_BEHIND
        deficitMl > 300 -> MessageTone.SLIGHTLY_BEHIND
        else -> MessageTone.ON_TRACK
    }
}

object MessagePicker {

    fun pick(tone: MessageTone, count: Int, lastKey: String?, random: Random): String {
        val lastIndex = lastKey?.takeIf { it.substringBefore(":") == tone.name }?.let(::indexOf)
        val choices = (0 until count).filter { it != lastIndex }.ifEmpty { listOf(0) }
        return "${tone.name}:${choices[random.nextInt(choices.size)]}"
    }

    fun indexOf(key: String): Int = key.substringAfter(":").toIntOrNull() ?: 0

    fun fill(template: String, rest: Int, streak: Int, suggested: Int): String =
        template
            .replace("{streak} jours", if (streak == 1) "1 jour" else "$streak jours")
            .replace("{reste}", formatMl(rest))
            .replace("{streak}", streak.toString())
            .replace("{suggere}", formatMl(suggested))
}
