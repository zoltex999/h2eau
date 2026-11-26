package dev.zoltex.h2eau.domain.goal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalCalculatorTest {

    @Test
    fun baseGoalIs30MlPerKgRoundedTo50() {
        assertEquals(2150, GoalCalculator.baseMl(72))
        assertEquals(2400, GoalCalculator.baseMl(80))
    }

    @Test
    fun baseGoalIsClampedBetween2000And3500() {
        assertEquals(2000, GoalCalculator.baseMl(40))
        assertEquals(3500, GoalCalculator.baseMl(150))
    }

    @Test
    fun sportAdds500MlPerHourProportionally() {
        val goal = GoalCalculator.compute(weightKg = 80, sportMinutes = 45, hotDay = false, forcedGoalMl = null)
        assertEquals(375, goal.sportMl)
        assertEquals(2800, goal.totalMl)
    }

    @Test
    fun hotDayAdds400Ml() {
        val goal = GoalCalculator.compute(weightKg = 80, sportMinutes = 0, hotDay = true, forcedGoalMl = null)
        assertEquals(400, goal.heatMl)
        assertEquals(2800, goal.totalMl)
    }

    @Test
    fun forcedGoalWinsOverCalculation() {
        val goal = GoalCalculator.compute(weightKg = 80, sportMinutes = 60, hotDay = true, forcedGoalMl = 3000)
        assertEquals(3000, goal.totalMl)
        assertTrue(goal.forced)
    }

    @Test
    fun autoGoalIsNotForced() {
        assertFalse(GoalCalculator.compute(70, 0, false, null).forced)
    }
}
