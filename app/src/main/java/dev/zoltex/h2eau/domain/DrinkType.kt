package dev.zoltex.h2eau.domain

enum class DrinkType(val percent: Int) {
    WATER(100),
    SPARKLING(100),
    TEA(90),
    COFFEE(90),
    MILK(100),
    JUICE(90),
    SODA(90);

    fun effective(volumeMl: Int): Int = volumeMl * percent / 100
}
