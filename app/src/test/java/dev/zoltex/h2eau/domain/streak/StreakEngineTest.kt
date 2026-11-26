package dev.zoltex.h2eau.domain.streak

import dev.zoltex.h2eau.domain.economy.ChestKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakEngineTest {

    private val d0 = LocalDate.of(2026, 5, 1)

    private fun state(
        streak: Int = 5,
        freezes: Int = 0,
        chestProgress: Int = 5,
        gems: Int = 0,
    ) = StreakState(
        streak = streak,
        bestStreak = streak,
        freezes = freezes,
        chestProgress = chestProgress,
        pendingChests = emptyList(),
        gems = gems,
        lastEvaluated = d0,
    )

    private fun reached(date: LocalDate, shown: Int = 0, answered: Int = 0) =
        DayResult(date, reached = true, remindersShown = shown, remindersAnswered = answered)

    private fun missed(date: LocalDate) = DayResult(date, reached = false, remindersShown = 0, remindersAnswered = 0)

    @Test
    fun reachedDayAddsOneToTheStreak() {
        val result = StreakEngine.closeDays(state(), today = d0.plusDays(2), results = mapOf(d0.plusDays(1) to reached(d0.plusDays(1))))
        assertEquals(6, result.state.streak)
        assertEquals(6, result.state.bestStreak)
        assertEquals(d0.plusDays(1), result.state.lastEvaluated)
    }

    @Test
    fun missedDayWithoutFreezeResetsTheStreak() {
        val result = StreakEngine.closeDays(state(), d0.plusDays(2), mapOf(d0.plusDays(1) to missed(d0.plusDays(1))))
        assertEquals(0, result.state.streak)
        assertEquals(0, result.state.chestProgress)
        assertEquals(5, result.state.bestStreak)
        assertEquals(listOf(StreakEvent.StreakLost(5)), result.events)
    }

    @Test
    fun dayWithoutAnyRecordCountsAsMissed() {
        val result = StreakEngine.closeDays(state(), d0.plusDays(2), emptyMap())
        assertEquals(0, result.state.streak)
    }

    @Test
    fun freezeSavesAMissedDayWithoutAddingToTheStreak() {
        val day = d0.plusDays(1)
        val result = StreakEngine.closeDays(state(freezes = 2), d0.plusDays(2), mapOf(day to missed(day)))
        assertEquals(5, result.state.streak)
        assertEquals(1, result.state.freezes)
        assertEquals(listOf(day), result.frozenDates)
        assertEquals(listOf(StreakEvent.FreezeUsed(5)), result.events)
    }

    @Test
    fun oneFreezeCoversOnlyOneOfTwoMissedDays() {
        val result = StreakEngine.closeDays(state(freezes = 1), d0.plusDays(3), emptyMap())
        assertEquals(0, result.state.streak)
        assertEquals(0, result.state.freezes)
        assertEquals(listOf(StreakEvent.FreezeUsed(5), StreakEvent.StreakLost(5)), result.events)
    }

    @Test
    fun lostStreakOfZeroRaisesNoEvent() {
        val result = StreakEngine.closeDays(state(streak = 0), d0.plusDays(2), emptyMap())
        assertTrue(result.events.isEmpty())
    }

    @Test
    fun alreadyEvaluatedDaysAreNotEvaluatedTwice() {
        val initial = state()
        val result = StreakEngine.closeDays(initial, d0.plusDays(1), emptyMap())
        assertSame(initial, result.state)
    }

    @Test
    fun seventhReachedDayGivesAChest() {
        val day = d0.plusDays(1)
        val result = StreakEngine.closeDays(state(chestProgress = 6), d0.plusDays(2), mapOf(day to reached(day)))
        assertEquals(0, result.state.chestProgress)
        assertEquals(listOf(ChestKind.STANDARD), result.state.pendingChests)
        assertTrue(result.events.contains(StreakEvent.ChestReady(ChestKind.STANDARD)))
    }

    @Test
    fun streakOf14GivesThePirateChest() {
        val day = d0.plusDays(1)
        val result = StreakEngine.closeDays(state(streak = 13, chestProgress = 6), d0.plusDays(2), mapOf(day to reached(day)))
        assertEquals(listOf(ChestKind.STANDARD, ChestKind.PIRATE), result.state.pendingChests)
    }

    @Test
    fun streakOf30And100GiveNeonAndAngel() {
        val day = d0.plusDays(1)
        val thirty = StreakEngine.closeDays(state(streak = 29, chestProgress = 1), d0.plusDays(2), mapOf(day to reached(day)))
        assertEquals(listOf(ChestKind.NEON), thirty.state.pendingChests)
        val hundred = StreakEngine.closeDays(state(streak = 99, chestProgress = 1), d0.plusDays(2), mapOf(day to reached(day)))
        assertEquals(listOf(ChestKind.ANGEL), hundred.state.pendingChests)
    }

    @Test
    fun everyReminderAnsweredGives10Gems() {
        val day = d0.plusDays(1)
        val result = StreakEngine.closeDays(state(gems = 100), d0.plusDays(2), mapOf(day to reached(day, shown = 4, answered = 4)))
        assertEquals(110, result.state.gems)
    }

    @Test
    fun noReminderBonusWhenOneWasMissed() {
        val day = d0.plusDays(1)
        val result = StreakEngine.closeDays(state(gems = 100), d0.plusDays(2), mapOf(day to reached(day, shown = 4, answered = 3)))
        assertEquals(100, result.state.gems)
    }

    @Test
    fun todayCountsInTheDisplayedStreakOnceReached() {
        assertEquals(6, StreakEngine.displayed(5, todayReached = true))
        assertEquals(5, StreakEngine.displayed(5, todayReached = false))
    }

    @Test
    fun nextMilestone() {
        assertEquals(3, StreakEngine.nextMilestone(0))
        assertEquals(14, StreakEngine.nextMilestone(12))
        assertEquals(null, StreakEngine.nextMilestone(365))
    }

    @Test
    fun milestoneIsReachedOnlyOnTheExactDay() {
        assertTrue(StreakEngine.isMilestone(7))
        assertEquals(false, StreakEngine.isMilestone(8))
    }
}
