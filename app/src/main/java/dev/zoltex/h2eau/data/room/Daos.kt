package dev.zoltex.h2eau.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface IntakeDao {
    @Query("SELECT * FROM intake WHERE timestamp >= :from AND timestamp < :to ORDER BY timestamp DESC")
    fun observeBetween(from: Long, to: Long): Flow<List<IntakeEntity>>

    @Query("SELECT * FROM intake WHERE timestamp >= :from AND timestamp < :to ORDER BY timestamp DESC")
    suspend fun between(from: Long, to: Long): List<IntakeEntity>

    @Query("SELECT * FROM intake WHERE id = :id")
    suspend fun get(id: Long): IntakeEntity?

    @Insert
    suspend fun insert(intake: IntakeEntity): Long

    @Upsert
    suspend fun update(intake: IntakeEntity)

    @Query("DELETE FROM intake WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM intake")
    suspend fun clear()
}

@Dao
interface DayRecordDao {
    @Query("SELECT * FROM day_record WHERE date = :date")
    suspend fun get(date: String): DayRecordEntity?

    @Query("SELECT * FROM day_record WHERE date = :date")
    fun observe(date: String): Flow<DayRecordEntity?>

    @Query("SELECT * FROM day_record WHERE date >= :from AND date <= :to ORDER BY date")
    fun observeRange(from: String, to: String): Flow<List<DayRecordEntity>>

    @Query("SELECT * FROM day_record WHERE date >= :from AND date <= :to ORDER BY date")
    suspend fun range(from: String, to: String): List<DayRecordEntity>

    @Upsert
    suspend fun upsert(record: DayRecordEntity)

    @Query("DELETE FROM day_record")
    suspend fun clear()
}

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory")
    fun observeAll(): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory")
    suspend fun all(): List<InventoryEntity>

    @Upsert
    suspend fun upsert(item: InventoryEntity)

    @Query("UPDATE inventory SET equipped = (skinId = :skinId)")
    suspend fun equip(skinId: String)

    @Query("DELETE FROM inventory")
    suspend fun clear()
}

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallet WHERE id = 0")
    fun observe(): Flow<WalletEntity?>

    @Query("SELECT * FROM wallet WHERE id = 0")
    suspend fun get(): WalletEntity?

    @Upsert
    suspend fun upsert(wallet: WalletEntity)

    @Query("DELETE FROM wallet")
    suspend fun clear()
}
