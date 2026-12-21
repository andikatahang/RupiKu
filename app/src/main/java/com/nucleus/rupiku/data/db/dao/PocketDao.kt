package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.nucleus.rupiku.data.db.entity.PocketEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PocketDao {
    @Query("SELECT * FROM pockets ORDER BY asset_id ASC, id ASC")
    fun observeAll(): Flow<List<PocketEntity>>

    @Query("SELECT * FROM pockets WHERE asset_id = :assetId ORDER BY id ASC")
    fun observeByAsset(assetId: Long): Flow<List<PocketEntity>>

    @Query("SELECT * FROM pockets ORDER BY asset_id ASC, id ASC")
    suspend fun getAll(): List<PocketEntity>

    @Query("SELECT * FROM pockets WHERE asset_id = :assetId ORDER BY id ASC")
    suspend fun getByAsset(assetId: Long): List<PocketEntity>

    @Query("SELECT * FROM pockets WHERE id = :id")
    suspend fun getById(id: Long): PocketEntity?

    @Insert
    suspend fun insert(entity: PocketEntity): Long

    @Update
    suspend fun update(entity: PocketEntity)

    @Query("UPDATE pockets SET balance = :balance WHERE id = :id")
    suspend fun updateBalance(id: Long, balance: Long)

    @Delete
    suspend fun delete(entity: PocketEntity)

    @Query("DELETE FROM pockets WHERE asset_id = :assetId")
    suspend fun deleteByAsset(assetId: Long)

    @Query("DELETE FROM pockets")
    suspend fun deleteAll()
}
