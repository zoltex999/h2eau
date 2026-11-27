package dev.zoltex.h2eau.domain.economy

import kotlin.random.Random

enum class WheelPrize(val gems: Int) {
    GEMS_10(10),
    GEMS_15(15),
    GEMS_20(20),
    GEMS_30(30),
    GEMS_50(50),
    GEMS_100(100),
    FREEZE(0),
}

data class WheelReward(val gems: Int, val freeze: Boolean)

object Wheel {
    const val FULL_FREEZE_GEMS = 50

    val SEGMENTS = listOf(
        WheelPrize.GEMS_10,
        WheelPrize.GEMS_30,
        WheelPrize.GEMS_20,
        WheelPrize.FREEZE,
        WheelPrize.GEMS_15,
        WheelPrize.GEMS_50,
        WheelPrize.GEMS_10,
        WheelPrize.GEMS_100,
    )

    private val WEIGHTS = listOf(18, 12, 16, 8, 18, 8, 16, 4)

    fun spin(random: Random): Int {
        var roll = random.nextInt(WEIGHTS.sum())
        WEIGHTS.forEachIndexed { index, weight ->
            if (roll < weight) return index
            roll -= weight
        }
        return WEIGHTS.lastIndex
    }

    fun reward(prize: WheelPrize, freezes: Int): WheelReward = when {
        prize != WheelPrize.FREEZE -> WheelReward(prize.gems, freeze = false)
        freezes < Economy.MAX_FREEZES -> WheelReward(0, freeze = true)
        else -> WheelReward(FULL_FREEZE_GEMS, freeze = false)
    }
}
