package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY finished ASC, id ASC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query(
        "SELECT b.*, COALESCE(SUM(t.amount), 0) AS used FROM budgets b " +
            "LEFT JOIN transactions t ON t.type = 'EXPENSE' AND t.budget_id = b.id " +
            "AND t.date BETWEEN b.start_date AND b.end_date " +
            "GROUP BY b.id ORDER BY b.finished ASC, b.id ASC",
    )
    fun observeWithUsage(): Flow<List<BudgetWithUsage>>

    @Query("SELECT * FROM budgets WHERE finished = 0 ORDER BY id ASC")
    fun observeActive(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE id = :id")
    fun observeById(id: Long): Flow<BudgetEntity?>

    @Query("SELECT * FROM budgets ORDER BY finished ASC, id ASC")
    suspend fun getAll(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE finished = 0 ORDER BY id ASC")
    suspend fun getActive(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE finished = 0 AND category = :category ORDER BY id ASC")
    suspend fun getActiveByCategory(category: String): List<BudgetEntity>

    @Query(
        "SELECT b.*, COALESCE(SUM(t.amount), 0) AS used FROM budgets b " +
            "LEFT JOIN transactions t ON t.type = 'EXPENSE' AND t.budget_id = b.id " +
            "AND t.date BETWEEN b.start_date AND b.end_date " +
            "WHERE b.finished = 0 AND b.category = :category GROUP BY b.id ORDER BY b.id ASC",
    )
    suspend fun getActiveUsage(category: String): List<BudgetWithUsage>

    @Query("SELECT * FROM budgets WHERE id = :id")
    suspend fun getById(id: Long): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE source_asset_id = :assetId")
    suspend fun getBySourceAsset(assetId: Long): List<BudgetEntity>

    @Insert
    suspend fun insert(entity: BudgetEntity): Long

    @Update
    suspend fun update(entity: BudgetEntity)

    @Query("UPDATE budgets SET source_pocket_id = NULL WHERE source_pocket_id = :pocketId")
    suspend fun clearSourcePocket(pocketId: Long)

    @Delete
    suspend fun delete(entity: BudgetEntity)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}
