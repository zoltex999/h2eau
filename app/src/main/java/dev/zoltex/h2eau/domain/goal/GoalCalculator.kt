package dev.zoltex.h2eau.domain.goal

import dev.zoltex.h2eau.domain.roundTo50

data class GoalBreakdown(
    val baseMl: Int,
    val sportMl: Int,
    val heatMl: Int,
    val totalMl: Int,
    val forced: Boolean,
)

object GoalCalculator {

    fun baseMl(weightKg: Int): Int = roundTo50(weightKg * 30).coerceIn(2000, 3500)

    fun compute(weightKg: Int, sportMinutes: Int, hotDay: Boolean, forcedGoalMl: Int?): GoalBreakdown {
        val base = baseMl(weightKg)
        val sport = sportMinutes.coerceAtLeast(0) * 500 / 60
        val heat = if (hotDay) 400 else 0
        val total = forcedGoalMl ?: roundTo50(base + sport + heat)
        return GoalBreakdown(base, sport, heat, total, forcedGoalMl != null)
    }
}
