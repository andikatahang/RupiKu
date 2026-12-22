package com.nucleus.rupiku.data.repository

import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.time.LocalDate

data class BudgetInput(
    val name: String,
    val category: String,
    val source: FundSource?,
    val limitType: LimitType,
    val limitValue: BigDecimal,
    val period: BudgetPeriodType,
    val repeat: Boolean,
    val dailyMode: Boolean,
)

interface BudgetRepository {
    fun observeBudgets(): Flow<List<BudgetWithUsage>>

    suspend fun add(input: BudgetInput, today: LocalDate): Long

    suspend fun update(id: Long, input: BudgetInput, today: LocalDate)

    suspend fun delete(id: Long)

    suspend fun refreshPeriods(today: LocalDate)

    /** Sumber dana bajet aktif pertama di kategori itu yang punya sumber (FR-006). */
    suspend fun sourceForCategory(category: String): FundSource?
}
