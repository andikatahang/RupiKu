package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.nucleus.rupiku.data.db.entity.CustomCategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomCategoryDao {
    @Query("SELECT * FROM custom_categories ORDER BY id ASC")
    fun observeAll(): Flow<List<CustomCategoryEntity>>

    @Query("SELECT * FROM custom_categories ORDER BY id ASC")
    suspend fun getAll(): List<CustomCategoryEntity>

    /** Mengembalikan id baru untuk membentuk kunci `custom_<id>`. */
    @Insert
    suspend fun insert(entity: CustomCategoryEntity): Long

    @Query("DELETE FROM custom_categories")
    suspend fun deleteAll()
}
