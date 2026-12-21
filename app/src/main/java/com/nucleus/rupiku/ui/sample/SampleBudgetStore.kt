package com.nucleus.rupiku.ui.sample

import androidx.compose.runtime.mutableStateListOf
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.model.FundSource
import java.time.LocalDate

/** Penyimpanan bajet sementara di memori untuk Fase 1 (sebelum Room & ViewModel di Fase 2–4). */
object SampleBudgetStore {
    val active = mutableStateListOf<BudgetUi>().apply { addAll(SampleData.budgets) }
    val finished = mutableStateListOf<BudgetUi>().apply { addAll(SampleData.finishedBudgets) }
    private var pendingCategory: Category? = null

    fun selectCategoryForNew(category: Category) {
        pendingCategory = category
    }

    fun consumePendingCategory(): Category? = pendingCategory.also { pendingCategory = null }

    fun find(id: Long?): BudgetUi? = (active + finished).firstOrNull { it.id == id }

    fun save(
        editingId: Long?,
        name: String,
        category: Category,
        limit: Long,
        period: BudgetPeriodType,
        repeat: Boolean,
        source: FundSource?,
        dailyMode: Boolean,
        today: LocalDate,
    ): BudgetUi {
        val periodImpl = period.toPeriod()
        val start = periodImpl.start(today)
        val end = periodImpl.end(today)
        val used = SampleData.transactions
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.category == category &&
                    !it.date.isBefore(start) &&
                    !it.date.isAfter(end)
            }
            .sumOf { it.amount }
        val daysLeft = periodImpl.remainingDays(today, end)
        val percent = BudgetCalculator.usedPercent(used, limit)
        val id = editingId ?: (((active + finished).maxOfOrNull { it.id } ?: 0L) + 1L)
        val entry = BudgetUi(
            id = id,
            name = name.trim(),
            category = category,
            used = used,
            limit = limit,
            period = period,
            repeat = repeat,
            start = start,
            end = end,
            source = source,
            dailyMode = dailyMode,
            dailyAllowance = BudgetCalculator.dailyAllowance(limit - used, daysLeft),
            daysLeft = daysLeft,
            percent = percent,
            status = BudgetCalculator.status(percent),
            finished = false,
        )
        val idx = active.indexOfFirst { it.id == id }
        if (idx >= 0) {
            active[idx] = entry
        } else {
            active.add(entry)
        }
        return entry
    }

    fun delete(id: Long) {
        active.removeAll { it.id == id }
        finished.removeAll { it.id == id }
    }
}
