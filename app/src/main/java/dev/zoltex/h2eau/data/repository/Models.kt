package dev.zoltex.h2eau.data.repository

import dev.zoltex.h2eau.data.datastore.UserSettings
import dev.zoltex.h2eau.data.room.DayRecordEntity
import dev.zoltex.h2eau.data.room.IntakeEntity
import dev.zoltex.h2eau.data.room.InventoryEntity
import dev.zoltex.h2eau.data.room.WalletEntity
import dev.zoltex.h2eau.domain.DrinkType
import dev.zoltex.h2eau.domain.Intake
import dev.zoltex.h2eau.domain.economy.ChestKind
import dev.zoltex.h2eau.domain.economy.ChestReward
import dev.zoltex.h2eau.domain.economy.DayFlags
import dev.zoltex.h2eau.domain.economy.SkinId
import dev.zoltex.h2eau.domain.economy.WheelReward
import dev.zoltex.h2eau.domain.goal.GoalBreakdown
import dev.zoltex.h2eau.domain.goal.GoalCalculator
import dev.zoltex.h2eau.domain.goal.IntakeError
import dev.zoltex.h2eau.domain.mascotstate.MascotMood
import dev.zoltex.h2eau.domain.mascotstate.MascotState
import dev.zoltex.h2eau.domain.streak.StreakEngine
import java.time.LocalDate
import java.time.LocalDateTime

data class Wallet(
    val gems: Int = 0,
    val freezes: Int = 0,
    val chestProgress: Int = 0,
    val bestStreak: Int = 0,
    val streak: Int = 0,
    val lastEvaluated: LocalDate = LocalDate.now().minusDays(1),
    val pendingChests: List<ChestKind> = emptyList(),
)

data class DayRecord(
    val date: LocalDate,
    val goalMl: Int,
    val effectiveTotalMl: Int,
    val reached: Boolean,
    val freezeUsed: Boolean,
    val flags: DayFlags,
    val remindersShown: Int,
    val remindersAnswered: Int,
)

data class Inventory(val owned: Set<SkinId>, val equipped: SkinId)

sealed interface AppEvent {
    data class GoalReached(val streak: Int) : AppEvent
    data class Milestone(val days: Int) : AppEvent
    data class FreezeSaved(val streak: Int) : AppEvent
    data class StreakLost(val previous: Int) : AppEvent

    fun encode(): String = when (this) {
        is GoalReached -> "GOAL:$streak"
        is Milestone -> "MILESTONE:$days"
        is FreezeSaved -> "FREEZE:$streak"
        is StreakLost -> "LOST:$previous"
    }

    companion object {
        fun decode(value: String): AppEvent? {
            val number = value.substringAfter(":").toIntOrNull() ?: return null
            return when (value.substringBefore(":")) {
                "GOAL" -> GoalReached(number)
                "MILESTONE" -> Milestone(number)
                "FREEZE" -> FreezeSaved(number)
                "LOST" -> StreakLost(number)
                else -> null
            }
        }
    }
}

sealed interface AddResult {
    data class Rejected(val error: IntakeError) : AddResult
    data class Added(
        val intakeId: Long,
        val crossedQuarters: List<Int>,
        val goalJustReached: Boolean,
        val overflow: Boolean,
        val remainingMl: Int,
        val streak: Int,
    ) : AddResult
}

data class OpenedChest(val kind: ChestKind, val reward: ChestReward)

data class WheelSpin(val index: Int, val reward: WheelReward)

data class TodaySnapshot(
    val now: LocalDateTime,
    val settings: UserSettings,
    val goal: GoalBreakdown,
    val intakes: List<Intake>,
    val drunkMl: Int,
    val wallet: Wallet,
    val inventory: Inventory,
    val nextReminderAt: Long?,
) {
    val date: LocalDate get() = now.toLocalDate()
    val remainingMl: Int get() = (goal.totalMl - drunkMl).coerceAtLeast(0)
    val reached: Boolean get() = drunkMl >= goal.totalMl
    val percent: Int get() = if (goal.totalMl == 0) 100 else (drunkMl * 100 / goal.totalMl).coerceAtMost(100)
    val waterLevel: Float get() = if (goal.totalMl == 0) 0f else (remainingMl.toFloat() / goal.totalMl).coerceIn(0f, 1f)
    val streak: Int get() = StreakEngine.displayed(wallet.streak, reached)
    val mood: MascotMood
        get() = MascotState.resolve(goal.totalMl, drunkMl, settings.window, now.hour * 60 + now.minute)

    companion object {
        fun build(
            now: LocalDateTime,
            settings: UserSettings,
            intakes: List<Intake>,
            wallet: Wallet,
            inventory: Inventory,
            nextReminderAt: Long?,
        ): TodaySnapshot {
            val date = now.toLocalDate()
            val goal = GoalCalculator.compute(settings.weightKg, settings.sportOn(date), settings.hotOn(date), settings.forcedGoalMl)
            return TodaySnapshot(now, settings, goal, intakes, intakes.sumOf { it.effectiveMl }, wallet, inventory, nextReminderAt)
        }
    }
}

fun IntakeEntity.toDomain() = Intake(
    id = id,
    timestamp = timestamp,
    volumeMl = volumeMl,
    drinkType = runCatching { DrinkType.valueOf(drinkType) }.getOrDefault(DrinkType.WATER),
    effectiveMl = effectiveMl,
)

fun WalletEntity.toDomain() = Wallet(
    gems = gems,
    freezes = freezes,
    chestProgress = chestProgress,
    bestStreak = bestStreak,
    streak = streak,
    lastEvaluated = LocalDate.parse(lastEvaluatedDate),
    pendingChests = pendingChests.split(",").mapNotNull { name -> ChestKind.entries.firstOrNull { it.name == name } },
)

fun Wallet.toEntity() = WalletEntity(
    gems = gems,
    freezes = freezes,
    chestProgress = chestProgress,
    bestStreak = bestStreak,
    streak = streak,
    lastEvaluatedDate = lastEvaluated.toString(),
    pendingChests = pendingChests.joinToString(",") { it.name },
)

fun DayRecordEntity.toDomain() = DayRecord(
    date = LocalDate.parse(date),
    goalMl = goalMl,
    effectiveTotalMl = effectiveTotalMl,
    reached = reached,
    freezeUsed = freezeUsed,
    flags = DayFlags.fromBits(rewardFlags),
    remindersShown = remindersShown,
    remindersAnswered = remindersAnswered,
)

fun List<InventoryEntity>.toInventory(): Inventory {
    val owned = mapNotNull { item -> SkinId.entries.firstOrNull { it.name == item.skinId && item.owned } }.toSet() + SkinId.CLASSIC
    val equipped = firstOrNull { it.equipped }?.let { item -> SkinId.entries.firstOrNull { it.name == item.skinId } }
    return Inventory(owned, equipped?.takeIf { it in owned } ?: SkinId.CLASSIC)
}
