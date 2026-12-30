package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.db.entity.TransactionItemEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query(
        "SELECT * FROM transactions " +
            "WHERE date BETWEEN :startOfMonth AND :endOfMonth " +
            "ORDER BY date DESC, id DESC",
    )
    fun observeByMonth(startOfMonth: LocalDate, endOfMonth: LocalDate): Flow<List<TransactionEntity>>

    @Query("SELECT DISTINCT CAST(substr(date, 1, 4) AS INTEGER) FROM transactions ORDER BY 1 DESC")
    fun observeAvailableYears(): Flow<List<Int>>

    @Query("SELECT * FROM transactions WHERE asset_id = :assetId OR to_asset_id = :assetId ORDER BY date DESC, id DESC")
    fun observeByAsset(assetId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT recorded_at FROM transactions")
    fun observeRecordedAt(): Flow<List<Long>>

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query(
        "SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE type = 'EXPENSE' AND category = :category AND date BETWEEN :startDate AND :endDate",
    )
    suspend fun getExpenseSumByCategory(
        category: String,
        startDate: LocalDate,
        endDate: LocalDate,
    ): Long

    @Query(
        "SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE type = 'EXPENSE' AND category = :category AND date BETWEEN :startDate AND :endDate",
    )
    fun observeExpenseSumByCategory(
        category: String,
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<Long>

    @Query("SELECT * FROM transactions WHERE asset_id = :assetId OR to_asset_id = :assetId")
    suspend fun getByAsset(assetId: Long): List<TransactionEntity>

    @Delete
    suspend fun delete(entities: List<TransactionEntity>)

    @Query("SELECT COUNT(*) FROM transactions WHERE asset_id = :assetId OR to_asset_id = :assetId")
    suspend fun countByAsset(assetId: Long): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE date = :date")
    suspend fun countByDate(date: LocalDate): Int

    @Query(
        "UPDATE transactions " +
            "SET pocket_id = CASE WHEN pocket_id = :pocketId THEN NULL ELSE pocket_id END, " +
            "to_pocket_id = CASE WHEN to_pocket_id = :pocketId THEN NULL ELSE to_pocket_id END " +
            "WHERE pocket_id = :pocketId OR to_pocket_id = :pocketId",
    )
    suspend fun clearPocketReferences(pocketId: Long)

    @Query("SELECT * FROM transaction_items WHERE transaction_id = :transactionId ORDER BY id")
    suspend fun getItems(transactionId: Long): List<TransactionItemEntity>

    @Insert
    suspend fun insertItems(items: List<TransactionItemEntity>)

    @Query("DELETE FROM transaction_items WHERE transaction_id = :transactionId")
    suspend fun deleteItems(transactionId: Long)

    /** Bajet yang menjadi satu-satunya di kategorinya mengambil pengeluaran periodenya yang belum punya bajet. */
    @Query(
        "UPDATE transactions SET budget_id = :budgetId WHERE type = 'EXPENSE' AND budget_id IS NULL " +
            "AND category = :category AND date BETWEEN :startDate AND :endDate",
    )
    suspend fun assignBudget(budgetId: Long, category: String, startDate: LocalDate, endDate: LocalDate)

    @Query("UPDATE transactions SET budget_id = NULL WHERE budget_id = :budgetId")
    suspend fun clearBudget(budgetId: Long)

    @Insert
    suspend fun insert(entity: TransactionEntity): Long

    @Update
    suspend fun update(entity: TransactionEntity)

    @Delete
    suspend fun delete(entity: TransactionEntity)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
