package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import kotlinx.coroutines.flow.Flow

@Dao
interface AssetDao {
    @Query("SELECT * FROM assets ORDER BY id ASC")
    fun observeAll(): Flow<List<AssetEntity>>

    @Transaction
    @Query("SELECT * FROM assets ORDER BY id ASC")
    fun observeWithPockets(): Flow<List<AssetWithPockets>>

    @Query("SELECT * FROM assets WHERE id = :id")
    fun observeById(id: Long): Flow<AssetEntity?>

    @Query("SELECT * FROM assets ORDER BY id ASC")
    suspend fun getAll(): List<AssetEntity>

    @Query("SELECT * FROM assets WHERE id = :id")
    suspend fun getById(id: Long): AssetEntity?

    /** Mengembalikan id aset baru agar AddAsset bisa membuka `asset/{newAssetId}`. */
    @Insert
    suspend fun insert(entity: AssetEntity): Long

    @Update
    suspend fun update(entity: AssetEntity)

    @Query("UPDATE assets SET balance = :balance WHERE id = :id")
    suspend fun updateBalance(id: Long, balance: Long)

    @Query("UPDATE assets SET name = :name WHERE id = :id")
    suspend fun updateName(id: Long, name: String)

    @Delete
    suspend fun delete(entity: AssetEntity)

    @Query("DELETE FROM assets")
    suspend fun deleteAll()
}
