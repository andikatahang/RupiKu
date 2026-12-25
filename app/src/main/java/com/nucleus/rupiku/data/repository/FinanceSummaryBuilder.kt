package com.nucleus.rupiku.data.repository

import com.nucleus.rupiku.ai.AssetSummary
import com.nucleus.rupiku.ai.BillSummary
import com.nucleus.rupiku.ai.BudgetSnapshot
import com.nucleus.rupiku.ai.BudgetSummary
import com.nucleus.rupiku.ai.FinanceSummary
import com.nucleus.rupiku.ai.MonthSummary
import com.nucleus.rupiku.ai.NameMask
import com.nucleus.rupiku.ai.PocketSummary
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.report.ReportCalculator
import java.time.LocalDate
import java.time.YearMonth

/**
 * Bajet yang boleh dibaca Tanya RupiKu: sumbernya diizinkan, dan pemakaiannya tidak memuat belanja dari aset
 * tanpa izin. Angka pemakaian tidak dipotong sebagian supaya selalu sama dengan layar Budget.
 */
internal fun List<BudgetWithUsage>.readable(
    allowed: Set<Long>,
    transactions: List<TransactionEntity>,
): List<BudgetWithUsage> = filter { (budget, _) ->
    (budget.sourceAssetId == null || budget.sourceAssetId in allowed) && transactions.none {
        it.type == TransactionType.EXPENSE && it.category == budget.category && it.assetId !in allowed &&
            it.date in budget.startDate..budget.endDate
    }
}

internal fun BudgetWithUsage.snapshot(today: LocalDate) = BudgetSnapshot(
    limit = budget.limitAmount,
    used = used,
    remainingDays = budget.period.toPeriod().remainingDays(today, budget.endDate),
)

/** [transactions] mencakup bulan lalu, bulan ini, dan periode semua [activeBudgets]. */
internal fun buildFinanceSummary(
    today: LocalDate,
    assets: List<AssetWithPockets>,
    allowed: Set<Long>,
    transactions: List<TransactionEntity>,
    activeBudgets: List<BudgetWithUsage>,
    unpaidBills: List<SubscriptionEntity>,
    mask: NameMask,
): FinanceSummary {
    val open = assets.filter { it.asset.id in allowed }
    val visible = transactions.filter { it.assetId in allowed }
    val budgets = activeBudgets.readable(allowed, transactions)
    fun totals(period: YearMonth, type: TransactionType): List<Pair<String, Long>> {
        val range = ReportCalculator.month(period)
        val rows = visible.filter { it.type == type && it.date in range.start..range.end }
        return ReportCalculator.summarize(rows.map { mask.category(it.category.orEmpty()) to it.amount }, 0)
            .slices.map { it.key to it.amount }
    }
    val thisMonth = YearMonth.from(today)
    return FinanceSummary(
        today = today,
        assets = open.map { item ->
            AssetSummary(
                name = mask.asset(item.asset.id),
                balance = item.asset.balance,
                unallocated = item.unallocated,
                pockets = item.pockets.map { PocketSummary(mask.pocket(it.id), it.balance) },
            )
        },
        closedAssets = assets.size - open.size,
        spentToday = visible.filter { it.type == TransactionType.EXPENSE && it.date == today }.sumOf { it.amount },
        months = listOf(thisMonth, thisMonth.minusMonths(1)).map {
            MonthSummary(IndoDate.monthYear(it), totals(it, TransactionType.INCOME), totals(it, TransactionType.EXPENSE))
        },
        budgets = budgets.map {
            BudgetSummary(mask.category(it.budget.category), it.budget.period.label, it.snapshot(today), it.budget.endDate)
        },
        closedBudgets = activeBudgets.size - budgets.size,
        unpaidBills = unpaidBills.filter { it.assetId in allowed }
            .map { BillSummary(mask.category(it.category), it.amount, it.nextDueDate) },
    )
}
