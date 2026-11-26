package dev.zoltex.h2eau.domain

data class Intake(
    val id: Long,
    val timestamp: Long,
    val volumeMl: Int,
    val drinkType: DrinkType,
    val effectiveMl: Int,
)

fun roundTo50(value: Int): Int = Math.floorDiv(value + 25, 50) * 50

fun formatMl(value: Int): String {
    val digits = kotlin.math.abs(value).toString()
    val grouped = digits.reversed().chunked(3).joinToString(" ").reversed()
    return if (value < 0) "-$grouped" else grouped
}
