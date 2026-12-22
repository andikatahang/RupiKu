package com.nucleus.rupiku.data.repository

import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface SubscriptionRepository {
    fun observeAll(): Flow<List<SubscriptionEntity>>

    /** Jatuh tempo sampai akhir bulan [today], termasuk yang terlewat (FR-031). */
    fun observeUnpaid(today: LocalDate): Flow<List<SubscriptionEntity>>

    suspend fun add(
        name: String,
        amount: Long,
        period: BillingPeriod,
        dueDate: LocalDate,
        category: String,
        source: FundSource,
    ): Long

    /** [source] bisa berbeda dari sumber bawaan; tagihan berikutnya tetap memakai sumber bawaan. */
    suspend fun pay(id: Long, source: FundSource, today: LocalDate): Long
}
