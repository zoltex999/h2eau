package dev.zoltex.h2eau.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [IntakeEntity::class, DayRecordEntity::class, InventoryEntity::class, WalletEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class H2eauDatabase : RoomDatabase() {
    abstract fun intakeDao(): IntakeDao
    abstract fun dayRecordDao(): DayRecordDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun walletDao(): WalletDao

    companion object {
        fun create(context: Context): H2eauDatabase =
            Room.databaseBuilder(context, H2eauDatabase::class.java, "h2eau.db").build()
    }
}
