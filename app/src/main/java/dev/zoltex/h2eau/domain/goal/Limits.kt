package dev.zoltex.h2eau.domain.goal

enum class IntakeError { EMPTY, TOO_MUCH }

object Limits {
    const val MIN_WEIGHT_KG = 30
    const val MAX_WEIGHT_KG = 250
    const val MAX_INTAKE_ML = 3000
    const val MIN_FORCED_GOAL_ML = 1000
    const val MAX_FORCED_GOAL_ML = 6000
    const val MAX_SPORT_MINUTES = 600
    const val MIN_AWAKE_MINUTES = 6 * 60

    fun checkIntake(volumeMl: Int): IntakeError? = when {
        volumeMl <= 0 -> IntakeError.EMPTY
        volumeMl > MAX_INTAKE_ML -> IntakeError.TOO_MUCH
        else -> null
    }

    fun isWeightValid(weightKg: Int): Boolean = weightKg in MIN_WEIGHT_KG..MAX_WEIGHT_KG

    fun isForcedGoalValid(goalMl: Int): Boolean = goalMl in MIN_FORCED_GOAL_ML..MAX_FORCED_GOAL_ML

    const val MIN_CONTAINER_ML = 10

    fun isContainerValid(volumeMl: Int): Boolean = volumeMl in MIN_CONTAINER_ML..MAX_INTAKE_ML

    fun nextContainer(volumeMl: Int): Int = (volumeMl + if (volumeMl < 100) 10 else 50).coerceAtMost(MAX_INTAKE_ML)

    fun previousContainer(volumeMl: Int): Int = (volumeMl - if (volumeMl <= 100) 10 else 50).coerceAtLeast(MIN_CONTAINER_ML)
}
