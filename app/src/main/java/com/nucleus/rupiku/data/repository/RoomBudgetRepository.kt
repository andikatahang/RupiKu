package com.nucleus.rupiku.data.repository

import androidx.room.withTransaction
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.LimitType
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.time.LocalDate

class RoomBudgetRepository(
    private val db: RupiKuDatabase,
    private val assets: AssetRepository,
) : BudgetRepository {
    private val dao = db.budgetDao()

    override fun observeBudgets(): Flow<List<BudgetWithUsage>> = dao.observeWithUsage()

    override suspend fun add(input: BudgetInput, today: LocalDate): Long {
        validate(input)
        return db.withTransaction {
            val period = input.period.toPeriod()
            val budget = BudgetEntity(
                name = input.name.trim(),
                category = input.category,
                sourceAssetId = input.source?.assetId,
                sourcePocketId = input.source?.pocketId,
                limitType = input.limitType,
                limitValue = input.limitValue,
                limitAmount = 0,
                period = input.period,
                repeat = input.repeat,
                dailyMode = input.dailyMode,
                startDate = period.start(today),
                endDate = period.end(today),
            )
            dao.insert(budget.copy(limitAmount = positiveLimitOf(budget))).also { adoptExpenses(it) }
        }
    }

    override suspend fun update(id: Long, input: BudgetInput, today: LocalDate) {
        validate(input)
        db.withTransaction {
            val old = checkNotNull(dao.getById(id)) { "Bajet $id tidak ada" }
            val newDates = old.finished || input.period != old.period
            val newLimit = newDates ||
                input.limitType != old.limitType ||
                input.limitValue.compareTo(old.limitValue) != 0 ||
                input.source?.assetId != old.sourceAssetId ||
                input.source?.pocketId != old.sourcePocketId
            val period = input.period.toPeriod()
            val edited = old.copy(
                name = input.name.trim(),
                category = input.category,
                sourceAssetId = input.source?.assetId,
                sourcePocketId = input.source?.pocketId,
                limitType = input.limitType,
                limitValue = input.limitValue,
                period = input.period,
                repeat = input.repeat,
                dailyMode = input.dailyMode,
                finished = false,
                startDate = if (newDates) period.start(today) else old.startDate,
                endDate = if (newDates) period.end(today) else old.endDate,
            )
            dao.update(if (newLimit) edited.copy(limitAmount = positiveLimitOf(edited)) else edited)
            val newCategory = input.category != old.category
            if (newCategory) db.transactionDao().clearBudget(id)
            if (newCategory || newDates) adoptExpenses(id)
        }
    }

    override suspend fun delete(id: Long) = db.withTransaction {
        dao.getById(id)?.let { dao.delete(it) } ?: Unit
    }

    override suspend fun refreshPeriods(today: LocalDate) = db.withTransaction {
        dao.getActive().filter { today > it.endDate }.forEach { budget ->
            val renewed = if (budget.repeat) {
                val period = budget.period.toPeriod()
                budget.copy(startDate = period.start(today), endDate = period.end(today), limitAmount = limitOf(budget))
            } else {
                budget.copy(finished = true)
            }
            dao.update(renewed)
            if (!renewed.finished) adoptExpenses(budget.id)
        }
    }

    /** Dua bajet aktif di kategori yang sama tidak bisa ditebak, jadi pengeluarannya dibiarkan tanpa bajet. */
    private suspend fun adoptExpenses(id: Long) {
        val budget = checkNotNull(dao.getById(id))
        if (dao.getActiveByCategory(budget.category).singleOrNull()?.id != id) return
        db.transactionDao().assignBudget(id, budget.category, budget.startDate, budget.endDate)
    }

    override suspend fun sourceForCategory(category: String): FundSource? =
        dao.getActiveByCategory(category).firstNotNullOfOrNull { budget ->
            budget.sourceAssetId?.let { FundSource(it, budget.sourcePocketId) }
        }

    private fun validate(input: BudgetInput) {
        require(input.name.isNotBlank()) { "Nama bajet kosong" }
        require(input.limitValue > BigDecimal.ZERO) { "Batas bajet harus lebih dari 0" }
        when (input.limitType) {
            LimitType.RUPIAH -> require(runCatching { input.limitValue.longValueExact() }.isSuccess) {
                "Nominal batas bukan Rupiah bulat: ${input.limitValue}"
            }
            LimitType.VALUE -> {
                require(input.limitValue <= BigDecimal.ONE) { "Value di atas 1" }
                require(input.source != null) { "Bajet value butuh sumber dana" }
            }
        }
    }

    /** Hanya pergantian periode yang boleh menghasilkan batas Rp0. */
    private suspend fun positiveLimitOf(budget: BudgetEntity): Long =
        limitOf(budget).also { require(it > 0) { "Batas bajet Rp0" } }

    private suspend fun limitOf(b: BudgetEntity): Long = when (b.limitType) {
        LimitType.RUPIAH -> b.limitValue.toLong()
        LimitType.VALUE -> BudgetCalculator.limitFromValue(
            b.limitValue,
            assets.balanceOf(FundSource(requireNotNull(b.sourceAssetId), b.sourcePocketId)),
        )
    }
}
