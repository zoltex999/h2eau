package dev.zoltex.h2eau.domain.mascotstate

import dev.zoltex.h2eau.domain.rhythm.DayWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotStateTest {

    private val day = DayWindow(7 * 60, 23 * 60)

    @Test
    fun onTrackIsNormal() {
        assertEquals(MascotMood.NORMAL, MascotState.resolve(2400, 1200, day, 15 * 60))
    }

    @Test
    fun moreThan300BehindIsTired() {
        assertEquals(MascotMood.TIRED, MascotState.resolve(2400, 850, day, 15 * 60))
    }

    @Test
    fun exactly300BehindIsStillNormal() {
        assertEquals(MascotMood.NORMAL, MascotState.resolve(2400, 900, day, 15 * 60))
    }

    @Test
    fun moreThan600BehindIsCracked() {
        assertEquals(MascotMood.CRACKED, MascotState.resolve(2400, 550, day, 15 * 60))
    }

    @Test
    fun moreThan900BehindIsMelting() {
        assertEquals(MascotMood.MELTING, MascotState.resolve(2400, 250, day, 15 * 60))
    }

    @Test
    fun goalMissedAt21IsMelting() {
        assertEquals(MascotMood.MELTING, MascotState.resolve(2400, 2300, day, 21 * 60))
    }

    @Test
    fun goalReachedIsDone() {
        assertEquals(MascotMood.DONE, MascotState.resolve(2400, 2400, day, 22 * 60))
    }

    @Test
    fun overflowWhenMoreThan1000MlWithinAnHour() {
        val now = 10_000_000L
        val recent = listOf(now - 50 * 60_000L to 600, now - 10 * 60_000L to 500)
        assertTrue(OverflowGuard.isOverflow(recent, now))
    }

    @Test
    fun noOverflowWhenIntakesAreSpreadOut() {
        val now = 10_000_000L
        val spread = listOf(now - 70 * 60_000L to 600, now - 10 * 60_000L to 500)
        assertFalse(OverflowGuard.isOverflow(spread, now))
    }
}
