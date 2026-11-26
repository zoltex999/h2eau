package dev.zoltex.h2eau.data.room

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "intake", indices = [Index("timestamp")])
data class IntakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val volumeMl: Int,
    val drinkType: String,
    val effectiveMl: Int,
)

@Entity(tableName = "day_record")
data class DayRecordEntity(
    @PrimaryKey val date: String,
    val goalMl: Int,
    val effectiveTotalMl: Int,
    val reached: Boolean,
    val freezeUsed: Boolean,
    val rewardFlags: Int = 0,
    val remindersShown: Int = 0,
    val remindersAnswered: Int = 0,
)

@Entity(tableName = "inventory")
data class InventoryEntity(
    @PrimaryKey val skinId: String,
    val owned: Boolean,
    val equipped: Boolean,
)

@Entity(tableName = "wallet")
data class WalletEntity(
    @PrimaryKey val id: Int = 0,
    val gems: Int,
    val freezes: Int,
    val chestProgress: Int,
    val bestStreak: Int,
    val streak: Int,
    val lastEvaluatedDate: String,
    val pendingChests: String,
)
