package com.nucleus.rupiku.data.repository

import com.nucleus.rupiku.data.db.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface TransactionRepository {
    fun observeRange(start: LocalDate, end: LocalDate): Flow<List<TransactionEntity>>

    fun observeByAsset(assetId: Long): Flow<List<TransactionEntity>>

    fun observeAvailableYears(): Flow<List<Int>>

    /** Tanggal lokal `recorded_at` untuk StreakCalculator. */
    fun observeRecordedDates(): Flow<List<LocalDate>>

    suspend fun getById(id: Long): TransactionEntity?

    suspend fun add(transaction: TransactionEntity): Long

    suspend fun update(transaction: TransactionEntity)

    suspend fun delete(id: Long)
}
