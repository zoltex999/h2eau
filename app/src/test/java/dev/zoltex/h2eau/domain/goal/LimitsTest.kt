package dev.zoltex.h2eau.domain.goal

import dev.zoltex.h2eau.domain.DrinkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LimitsTest {

    @Test
    fun zeroMlIsRefused() {
        assertEquals(IntakeError.EMPTY, Limits.checkIntake(0))
    }

    @Test
    fun moreThan3000MlAtOnceIsRefused() {
        assertEquals(IntakeError.TOO_MUCH, Limits.checkIntake(3001))
        assertNull(Limits.checkIntake(3000))
    }

    @Test
    fun weightMustBeBetween30And250() {
        assertFalse(Limits.isWeightValid(29))
        assertTrue(Limits.isWeightValid(30))
        assertTrue(Limits.isWeightValid(250))
        assertFalse(Limits.isWeightValid(251))
    }

    @Test
    fun containersCanBeAsSmallAs10Ml() {
        assertTrue(Limits.isContainerValid(10))
        assertFalse(Limits.isContainerValid(9))
        assertTrue(Limits.isContainerValid(3000))
    }

    @Test
    fun containerStepIs10BelowTenCentilitersAnd50Above() {
        assertEquals(20, Limits.nextContainer(10))
        assertEquals(150, Limits.nextContainer(100))
        assertEquals(90, Limits.previousContainer(100))
        assertEquals(100, Limits.previousContainer(150))
        assertEquals(10, Limits.previousContainer(10))
        assertEquals(3000, Limits.nextContainer(3000))
    }

    @Test
    fun effectiveVolumeFollowsTheDrinkCoefficient() {
        assertEquals(450, DrinkType.COFFEE.effective(500))
        assertEquals(500, DrinkType.WATER.effective(500))
        assertEquals(180, DrinkType.TEA.effective(200))
    }
}
