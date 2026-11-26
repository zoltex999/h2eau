package dev.zoltex.h2eau.domain.scheduler

import dev.zoltex.h2eau.domain.rhythm.DayWindow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ReminderPlannerTest {

    private val date = LocalDate.of(2026, 3, 10)
    private val day = DayWindow(7 * 60, 23 * 60)

    private fun at(hour: Int, minute: Int = 0): LocalDateTime = date.atTime(hour, minute)

    private fun input(
        now: LocalDateTime,
        drunk: Int = 450,
        window: DayWindow = day,
        lastIntake: LocalDateTime? = null,
        ignored: Int = 0,
        suspendedUntil: LocalDateTime? = null,
    ) = ReminderInput(
        now = now,
        window = window,
        goalMl = 2400,
        drunkMl = drunk,
        lastIntakeAt = lastIntake,
        ignoredInRow = ignored,
        suspendedUntil = suspendedUntil,
    )

    @Test
    fun beforeWakeTheFirstReminderIsAtWake() {
        assertEquals(at(7), ReminderPlanner.next(input(now = at(5), drunk = 0)))
    }

    @Test
    fun onTrackUsesThe75MinuteInterval() {
        assertEquals(at(11, 15), ReminderPlanner.next(input(now = at(10))))
    }

    @Test
    fun moreThan300BehindSpeedsUpTo45Minutes() {
        assertEquals(at(10, 45), ReminderPlanner.next(input(now = at(10), drunk = 0)))
    }

    @Test
    fun threeIgnoredRemindersWaitTwoHours() {
        assertEquals(at(12), ReminderPlanner.next(input(now = at(10), ignored = 3)))
    }

    @Test
    fun nothingAfterTheWindowUntilTomorrowWake() {
        assertEquals(at(7).plusDays(1), ReminderPlanner.next(input(now = at(21, 30), drunk = 2000)))
    }

    @Test
    fun goalReachedStopsRemindersForTheDay() {
        assertEquals(at(7).plusDays(1), ReminderPlanner.next(input(now = at(12), drunk = 2400)))
    }

    @Test
    fun overflowSuspendsRemindersForTheNextHour() {
        val next = ReminderPlanner.next(input(now = at(10), suspendedUntil = at(11, 45)))
        assertEquals(at(11, 45), next)
    }

    @Test
    fun lateBedtimeKeepsRemindersUntilMidnight() {
        val late = DayWindow(9 * 60, 60)
        assertEquals(at(23, 15), ReminderPlanner.next(input(now = at(22), drunk = 2000, window = late)))
    }

    @Test
    fun lateBedtimeDoesNotRemindAfterMidnight() {
        val late = DayWindow(9 * 60, 60)
        assertEquals(at(9).plusDays(1), ReminderPlanner.next(input(now = at(23, 30), drunk = 2300, window = late)))
    }

    @Test
    fun lateBedtimeAfterMidnightWaitsForWake() {
        val late = DayWindow(9 * 60, 60)
        val now = date.plusDays(1).atTime(0, 20)
        assertEquals(date.plusDays(1).atTime(9, 0), ReminderPlanner.next(input(now = now, drunk = 0, window = late)))
    }

    @Test
    fun dueReminderIsPostponed45MinutesWhenUserJustDrank() {
        val decision = ReminderPlanner.onDue(input(now = at(10), lastIntake = at(9, 40)))
        assertEquals(DueDecision.Reschedule(at(10, 45)), decision)
    }

    @Test
    fun dueReminderIsShownWhenLastDrinkIsOlderThan30Minutes() {
        assertEquals(DueDecision.Show, ReminderPlanner.onDue(input(now = at(10), lastIntake = at(9, 20))))
    }

    @Test
    fun dueReminderOutsideTheWindowIsMovedToTomorrow() {
        assertEquals(DueDecision.Reschedule(at(7).plusDays(1)), ReminderPlanner.onDue(input(now = at(22, 30), drunk = 2000)))
    }

    @Test
    fun dueReminderWithGoalReachedIsNotShown() {
        assertEquals(DueDecision.Reschedule(at(7).plusDays(1)), ReminderPlanner.onDue(input(now = at(15), drunk = 2400)))
    }

    @Test
    fun suggestedVolumeSplitsTheRestOverRemainingSlots() {
        assertEquals(200, ReminderPlanner.suggestedMl(1200, at(15), day, 75))
    }

    @Test
    fun suggestedVolumeIsClampedBetween150And400() {
        assertEquals(400, ReminderPlanner.suggestedMl(3000, at(21), day, 75))
        assertEquals(150, ReminderPlanner.suggestedMl(100, at(10), day, 75))
    }

    @Test
    fun suggestedVolumeIsRoundedTo50() {
        assertEquals(300, ReminderPlanner.suggestedMl(1450, at(16), day, 75))
    }

    @Test
    fun streakDangerToneStartsAt20h() {
        assertEquals(MessageTone.STREAK_DANGER, MessageTones.forReminder(100, LocalTime.of(20, 0), streak = 4, ignoredInRow = 0))
        assertEquals(MessageTone.ON_TRACK, MessageTones.forReminder(100, LocalTime.of(19, 59), streak = 4, ignoredInRow = 0))
    }

    @Test
    fun toneFollowsTheDeficit() {
        assertEquals(MessageTone.SLIGHTLY_BEHIND, MessageTones.forReminder(350, LocalTime.of(14, 0), 0, 0))
        assertEquals(MessageTone.FAR_BEHIND, MessageTones.forReminder(650, LocalTime.of(14, 0), 0, 0))
        assertEquals(MessageTone.IGNORED, MessageTones.forReminder(650, LocalTime.of(14, 0), 0, 3))
    }
}
