package dev.zoltex.h2eau.domain.streak

import dev.zoltex.h2eau.domain.economy.ChestKind
import dev.zoltex.h2eau.domain.economy.Economy
import java.time.LocalDate

data class DayResult(
    val date: LocalDate,
    val reached: Boolean,
    val remindersShown: Int,
    val remindersAnswered: Int,
)

data class StreakState(
    val streak: Int,
    val bestStreak: Int,
    val freezes: Int,
    val chestProgress: Int,
    val pendingChests: List<ChestKind>,
    val gems: Int,
    val lastEvaluated: LocalDate,
)

sealed interface StreakEvent {
    data class FreezeUsed(val streak: Int) : StreakEvent
    data class StreakLost(val previous: Int) : StreakEvent
    data class ChestReady(val kind: ChestKind) : StreakEvent
}

data class Closing(
    val state: StreakState,
    val events: List<StreakEvent>,
    val frozenDates: List<LocalDate>,
)

object StreakEngine {
    val MILESTONES = listOf(3, 7, 14, 30, 50, 100, 200, 365)
    const val CHEST_DAYS = 7

    fun closeDays(state: StreakState, today: LocalDate, results: Map<LocalDate, DayResult>): Closing {
        val lastDay = today.minusDays(1)
        if (!state.lastEvaluated.isBefore(lastDay)) return Closing(state, emptyList(), emptyList())
        var current = state
        val events = mutableListOf<StreakEvent>()
        val frozen = mutableListOf<LocalDate>()
        var day = state.lastEvaluated.plusDays(1)
        while (!day.isAfter(lastDay)) {
            val result = results[day]
            if (result != null && result.remindersShown > 0 && result.remindersAnswered >= result.remindersShown) {
                current = current.copy(gems = current.gems + Economy.PERFECT_REMINDERS_GEMS)
            }
            current = when {
                result?.reached == true -> reachedDay(current, events)
                current.freezes > 0 && current.streak > 0 -> {
                    frozen += day
                    events += StreakEvent.FreezeUsed(current.streak)
                    current.copy(freezes = current.freezes - 1)
                }
                else -> {
                    if (current.streak > 0) events += StreakEvent.StreakLost(current.streak)
                    current.copy(streak = 0, chestProgress = 0)
                }
            }
            day = day.plusDays(1)
        }
        return Closing(current.copy(lastEvaluated = lastDay), events, frozen)
    }

    private fun reachedDay(state: StreakState, events: MutableList<StreakEvent>): StreakState {
        val streak = state.streak + 1
        var progress = state.chestProgress + 1
        val chests = state.pendingChests.toMutableList()
        if (progress >= CHEST_DAYS) {
            progress = 0
            chests += ChestKind.STANDARD
            events += StreakEvent.ChestReady(ChestKind.STANDARD)
        }
        ChestKind.entries.firstOrNull { it.skin?.streakDays == streak }?.let {
            chests += it
            events += StreakEvent.ChestReady(it)
        }
        return state.copy(
            streak = streak,
            bestStreak = maxOf(state.bestStreak, streak),
            chestProgress = progress,
            pendingChests = chests,
        )
    }

    fun displayed(storedStreak: Int, todayReached: Boolean): Int = storedStreak + if (todayReached) 1 else 0

    fun nextMilestone(streak: Int): Int? = MILESTONES.firstOrNull { it > streak }

    fun isMilestone(streak: Int): Boolean = streak in MILESTONES
}
