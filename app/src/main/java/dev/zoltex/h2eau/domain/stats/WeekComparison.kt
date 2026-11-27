package dev.zoltex.h2eau.domain.stats

import kotlin.math.roundToInt

object WeekComparison {

    fun change(current: Int, previous: Int): Int? =
        if (previous <= 0) null else ((current - previous) * 100.0 / previous).roundToInt()
}
