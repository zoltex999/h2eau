package dev.zoltex.h2eau.domain.rhythm

import org.junit.Assert.assertEquals
import org.junit.Test

class RhythmTest {

    private val day = DayWindow(wakeMinute = 7 * 60, bedMinute = 23 * 60)

    @Test
    fun awakeDurationForSameDayBedtime() {
        assertEquals(16 * 60, day.awakeMinutes)
    }

    @Test
    fun awakeDurationWhenBedtimeIsAfterMidnight() {
        assertEquals(16 * 60, DayWindow(wakeMinute = 9 * 60, bedMinute = 60).awakeMinutes)
    }

    @Test
    fun expectedIsZeroBeforeWake() {
        assertEquals(0, Rhythm.expectedMl(2400, day, 6 * 60))
    }

    @Test
    fun expectedGrowsLinearlyWithAwakeTime() {
        assertEquals(1200, Rhythm.expectedMl(2400, day, 15 * 60))
    }

    @Test
    fun expectedIsFullGoalAfterBedtime() {
        assertEquals(2400, Rhythm.expectedMl(2400, day, 23 * 60 + 30))
    }

    @Test
    fun deficitIsExpectedMinusDrunk() {
        assertEquals(400, Rhythm.deficitMl(2400, 800, day, 15 * 60))
    }

    @Test
    fun afterMidnightTheNewDayHasNotStartedYet() {
        val late = DayWindow(wakeMinute = 9 * 60, bedMinute = 60)
        assertEquals(0, Rhythm.expectedMl(2400, late, 30))
    }

    @Test
    fun reminderWindowEndsOneHourBeforeBed() {
        assertEquals(22 * 60, day.reminderEndMinute)
    }

    @Test
    fun reminderWindowIsCappedAtMidnightWhenBedIsLate() {
        assertEquals(24 * 60, DayWindow(9 * 60, 60).reminderEndMinute)
        assertEquals(24 * 60, DayWindow(9 * 60, 2 * 60).reminderEndMinute)
        assertEquals(23 * 60 + 30, DayWindow(9 * 60, 30).reminderEndMinute)
    }
}
