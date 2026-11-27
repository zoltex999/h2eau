package dev.zoltex.h2eau.domain.economy

import dev.zoltex.h2eau.domain.stats.WeekComparison
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WheelTest {

    @Test
    fun wheelHasEightSegments() {
        assertEquals(8, Wheel.SEGMENTS.size)
    }

    @Test
    fun spinAlwaysLandsOnASegment() {
        repeat(1000) { seed -> assertTrue(Wheel.spin(Random(seed)) in Wheel.SEGMENTS.indices) }
    }

    @Test
    fun hundredGemsIsTheRarestPrize() {
        val random = Random(42)
        val hits = (0 until 10_000).count { Wheel.SEGMENTS[Wheel.spin(random)] == WheelPrize.GEMS_100 }
        assertTrue(hits in 200..600)
    }

    @Test
    fun freezeIsGivenWhenThereIsRoom() {
        assertEquals(WheelReward(gems = 0, freeze = true), Wheel.reward(WheelPrize.FREEZE, freezes = 1))
    }

    @Test
    fun freezeTurnsInto50GemsWhenAlreadyFull() {
        assertEquals(WheelReward(gems = 50, freeze = false), Wheel.reward(WheelPrize.FREEZE, freezes = 2))
    }

    @Test
    fun gemPrizesGiveTheirGems() {
        assertEquals(WheelReward(gems = 30, freeze = false), Wheel.reward(WheelPrize.GEMS_30, freezes = 0))
    }

    @Test
    fun weekChangeIsARoundedPercentage() {
        assertEquals(10, WeekComparison.change(current = 2200, previous = 2000))
        assertEquals(-25, WeekComparison.change(current = 1500, previous = 2000))
        assertNull(WeekComparison.change(current = 1500, previous = 0))
    }
}
