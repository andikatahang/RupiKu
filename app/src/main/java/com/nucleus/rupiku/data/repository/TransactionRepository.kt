package com.nucleus.rupiku.data.repository

import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.db.entity.TransactionItemEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface TransactionRepository {
    fun observeRange(start: LocalDate, end: LocalDate): Flow<List<TransactionEntity>>

    fun observeByAsset(assetId: Long): Flow<List<TransactionEntity>>

    fun observeAvailableYears(): Flow<List<Int>>

    /** Tanggal lokal `recorded_at` untuk StreakCalculator. */
    fun observeRecordedDates(): Flow<List<LocalDate>>

    suspend fun getById(id: Long): TransactionEntity?

    suspend fun getItems(transactionId: Long): List<TransactionItemEntity>

    /** [items]: barang di struknya; `id` dan `transactionId` diisi repository. */
    suspend fun add(transaction: TransactionEntity, items: List<TransactionItemEntity> = emptyList()): Long

    /** [items] null: barang yang tersimpan tidak diubah. */
    suspend fun update(transaction: TransactionEntity, items: List<TransactionItemEntity>? = null)

    suspend fun delete(id: Long)
}
