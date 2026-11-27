package dev.zoltex.h2eau.domain.mascotstate

import dev.zoltex.h2eau.domain.rhythm.DayWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotEmoteTest {

    private val day = DayWindow(7 * 60, 23 * 60)

    @Test
    fun sleepsBeforeWake() {
        assertEquals(Emote.SLEEP, MascotEmotes.emote(MascotMood.NORMAL, day, 6 * 60))
    }

    @Test
    fun heartOnceTheGoalIsReached() {
        assertEquals(Emote.HEART, MascotEmotes.emote(MascotMood.DONE, day, 15 * 60))
    }

    @Test
    fun alertWhenFarBehind() {
        assertEquals(Emote.ALERT, MascotEmotes.emote(MascotMood.CRACKED, day, 15 * 60))
        assertEquals(Emote.ALERT, MascotEmotes.emote(MascotMood.MELTING, day, 15 * 60))
    }

    @Test
    fun noEmoteWhenOnTrack() {
        assertNull(MascotEmotes.emote(MascotMood.NORMAL, day, 15 * 60))
        assertNull(MascotEmotes.emote(MascotMood.TIRED, day, 15 * 60))
    }

    @Test
    fun flameFrom7DaysOfStreak() {
        assertFalse(MascotEmotes.hasFlame(6))
        assertTrue(MascotEmotes.hasFlame(7))
    }

    @Test
    fun countdownToMidnightOnlyWhenTheStreakIsAtRiskInTheEvening() {
        assertEquals(150, MascotEmotes.minutesBeforeMidnight(21 * 60 + 30, streak = 4, reached = false))
        assertNull(MascotEmotes.minutesBeforeMidnight(19 * 60, streak = 4, reached = false))
        assertNull(MascotEmotes.minutesBeforeMidnight(21 * 60, streak = 4, reached = true))
        assertNull(MascotEmotes.minutesBeforeMidnight(21 * 60, streak = 0, reached = false))
    }
}
