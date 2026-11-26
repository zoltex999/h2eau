package dev.zoltex.h2eau.domain.economy

import java.time.LocalTime
import kotlin.random.Random

enum class Rarity(val dots: Int) { COMMON(1), RARE(2), EPIC(3), LEGENDARY(4) }

enum class SkinId(val rarity: Rarity, val price: Int?, val streakDays: Int?) {
    CLASSIC(Rarity.COMMON, null, null),
    CAP(Rarity.COMMON, null, null),
    BEANIE(Rarity.COMMON, null, null),
    BOWTIE(Rarity.COMMON, 150, null),
    GLASSES(Rarity.RARE, 300, null),
    HEADPHONES(Rarity.RARE, 450, null),
    NINJA(Rarity.RARE, 500, null),
    PIRATE(Rarity.EPIC, null, 14),
    FROST(Rarity.EPIC, 900, null),
    NEON(Rarity.EPIC, null, 30),
    CROWN(Rarity.LEGENDARY, 1200, null),
    ANGEL(Rarity.LEGENDARY, null, 100),
}

enum class ChestKind(val skin: SkinId?) {
    STANDARD(null),
    PIRATE(SkinId.PIRATE),
    NEON(SkinId.NEON),
    ANGEL(SkinId.ANGEL),
}

sealed interface Purchase {
    data class Done(val gemsLeft: Int) : Purchase
    data object NotEnoughGems : Purchase
    data object Full : Purchase
    data object AlreadyOwned : Purchase
    data object NotForSale : Purchase
}

data class ChestReward(val gems: Int, val skin: SkinId?)

data class DayFlags(
    val goalRewarded: Boolean = false,
    val earlyRewarded: Boolean = false,
    val milestoneShown: Boolean = false,
) {
    fun toBits(): Int =
        (if (goalRewarded) 1 else 0) or (if (earlyRewarded) 2 else 0) or (if (milestoneShown) 4 else 0)

    companion object {
        fun fromBits(bits: Int) = DayFlags(bits and 1 != 0, bits and 2 != 0, bits and 4 != 0)
    }
}

data class IntakeRewards(val gems: Int, val flags: DayFlags)

object Economy {
    const val GOAL_GEMS = 20
    const val EARLY_GEMS = 5
    const val PERFECT_REMINDERS_GEMS = 10
    const val FREEZE_PRICE = 200
    const val MAX_FREEZES = 2
    const val EARLY_HOUR = 10
    const val SKIN_CHANCE = 0.25

    fun buyFreeze(gems: Int, freezes: Int): Purchase = when {
        freezes >= MAX_FREEZES -> Purchase.Full
        gems < FREEZE_PRICE -> Purchase.NotEnoughGems
        else -> Purchase.Done(gems - FREEZE_PRICE)
    }

    fun buySkin(skin: SkinId, gems: Int, owned: Set<SkinId>): Purchase {
        val price = skin.price ?: return Purchase.NotForSale
        return when {
            skin in owned -> Purchase.AlreadyOwned
            gems < price -> Purchase.NotEnoughGems
            else -> Purchase.Done(gems - price)
        }
    }

    fun openChest(kind: ChestKind, owned: Set<SkinId>, random: Random): ChestReward {
        val gems = random.nextInt(60, 151)
        val guaranteed = kind.skin
        if (guaranteed != null) return ChestReward(gems, guaranteed.takeIf { it !in owned })
        if (random.nextDouble() >= SKIN_CHANCE) return ChestReward(gems, null)
        val candidates = SkinId.entries.filter { (it.rarity == Rarity.COMMON || it.rarity == Rarity.RARE) && it !in owned }
        return ChestReward(gems, candidates.takeIf { it.isNotEmpty() }?.let { it[random.nextInt(it.size)] })
    }

    fun intakeRewards(firstOfDay: Boolean, time: LocalTime, goalReached: Boolean, flags: DayFlags): IntakeRewards {
        var gems = 0
        var updated = flags
        if (goalReached && !flags.goalRewarded) {
            gems += GOAL_GEMS
            updated = updated.copy(goalRewarded = true)
        }
        if (firstOfDay && time.hour < EARLY_HOUR && !flags.earlyRewarded) {
            gems += EARLY_GEMS
            updated = updated.copy(earlyRewarded = true)
        }
        return IntakeRewards(gems, updated)
    }

    fun crossedQuarters(goalMl: Int, beforeMl: Int, afterMl: Int): List<Int> =
        listOf(25, 50, 75).filter { beforeMl * 100L < it.toLong() * goalMl && afterMl * 100L >= it.toLong() * goalMl }
}
