package dev.zoltex.h2eau.domain.scheduler

import dev.zoltex.h2eau.domain.rhythm.DayWindow
import dev.zoltex.h2eau.domain.rhythm.Rhythm
import dev.zoltex.h2eau.domain.roundTo50
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

data class ReminderInput(
    val now: LocalDateTime,
    val window: DayWindow,
    val goalMl: Int,
    val drunkMl: Int,
    val lastIntakeAt: LocalDateTime?,
    val ignoredInRow: Int,
    val suspendedUntil: LocalDateTime?,
)

sealed interface DueDecision {
    data object Show : DueDecision
    data class Reschedule(val at: LocalDateTime) : DueDecision
}

object ReminderPlanner {
    const val BASE_INTERVAL = 75
    const val FAST_INTERVAL = 45
    const val IGNORED_INTERVAL = 120
    const val POSTPONE_MINUTES = 45
    const val RECENT_DRINK_MINUTES = 30
    const val SNOOZE_MINUTES = 15
    const val IGNORED_LIMIT = 3

    fun windowStart(date: LocalDate, window: DayWindow): LocalDateTime =
        date.atStartOfDay().plusMinutes(window.wakeMinute.toLong())

    fun windowEnd(date: LocalDate, window: DayWindow): LocalDateTime =
        date.atStartOfDay().plusMinutes(window.reminderEndMinute.toLong())

    fun deficit(input: ReminderInput): Int =
        Rhythm.deficitMl(input.goalMl, input.drunkMl, input.window, input.now.hour * 60 + input.now.minute)

    fun interval(deficitMl: Int, ignoredInRow: Int): Int = when {
        ignoredInRow >= IGNORED_LIMIT -> IGNORED_INTERVAL
        deficitMl > 300 -> FAST_INTERVAL
        else -> BASE_INTERVAL
    }

    fun next(input: ReminderInput): LocalDateTime {
        val date = input.now.toLocalDate()
        val start = windowStart(date, input.window)
        val tomorrow = windowStart(date.plusDays(1), input.window)
        if (input.drunkMl >= input.goalMl) return tomorrow
        if (input.now.isBefore(start)) return start
        var at = input.now.plusMinutes(interval(deficit(input), input.ignoredInRow).toLong())
        val suspended = input.suspendedUntil
        if (suspended != null && at.isBefore(suspended)) at = suspended
        return if (at.isAfter(windowEnd(date, input.window))) tomorrow else at
    }

    fun onDue(input: ReminderInput): DueDecision {
        val date = input.now.toLocalDate()
        val start = windowStart(date, input.window)
        val end = windowEnd(date, input.window)
        if (input.drunkMl >= input.goalMl || input.now.isBefore(start) || input.now.isAfter(end)) {
            return DueDecision.Reschedule(next(input))
        }
        val lastIntake = input.lastIntakeAt
        if (lastIntake != null && Duration.between(lastIntake, input.now).toMinutes() < RECENT_DRINK_MINUTES) {
            return capped(input.now.plusMinutes(POSTPONE_MINUTES.toLong()), end, input)
        }
        val suspended = input.suspendedUntil
        if (suspended != null && input.now.isBefore(suspended)) return capped(suspended, end, input)
        return DueDecision.Show
    }

    private fun capped(at: LocalDateTime, end: LocalDateTime, input: ReminderInput): DueDecision =
        DueDecision.Reschedule(if (at.isAfter(end)) windowStart(input.now.toLocalDate().plusDays(1), input.window) else at)

    fun suggestedMl(remainingMl: Int, at: LocalDateTime, window: DayWindow, intervalMinutes: Int): Int {
        val minutesLeft = Duration.between(at, windowEnd(at.toLocalDate(), window)).toMinutes().coerceAtLeast(0)
        val slots = (minutesLeft / intervalMinutes + 1).toInt()
        return roundTo50(remainingMl / slots).coerceIn(150, 400)
    }
}
