package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY next_due_date ASC, id ASC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE next_due_date <= :endDate ORDER BY next_due_date ASC, id ASC")
    fun observeDueUntil(endDate: LocalDate): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions ORDER BY next_due_date ASC, id ASC")
    suspend fun getAll(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun getById(id: Long): SubscriptionEntity?

    @Query("SELECT * FROM subscriptions WHERE asset_id = :assetId")
    suspend fun getByAsset(assetId: Long): List<SubscriptionEntity>

    @Delete
    suspend fun delete(entities: List<SubscriptionEntity>)

    @Insert
    suspend fun insert(entity: SubscriptionEntity): Long

    @Update
    suspend fun update(entity: SubscriptionEntity)

    @Query("UPDATE subscriptions SET pocket_id = NULL WHERE pocket_id = :pocketId")
    suspend fun clearPocketReferences(pocketId: Long)

    @Delete
    suspend fun delete(entity: SubscriptionEntity)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()
}
