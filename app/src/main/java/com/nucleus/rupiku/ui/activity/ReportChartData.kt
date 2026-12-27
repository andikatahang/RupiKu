package com.nucleus.rupiku.ui.activity

import androidx.compose.ui.graphics.Color
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.components.DonutIcon
import com.nucleus.rupiku.ui.components.DonutPalette
import com.nucleus.rupiku.ui.components.DonutSlice
import com.nucleus.rupiku.ui.components.groupSmallSlices
import com.nucleus.rupiku.ui.model.TransactionUi

internal data class ReportDonutSlice(
    override val key: String,
    override val label: String,
    override val amount: Long,
    override val percent: Int,
    override val color: Color,
    override val icon: DonutIcon,
    val transactions: List<TransactionUi>,
) : DonutSlice

internal data class ReportChartData(
    val kind: ReportChartKind,
    val totalLabel: String,
    val total: Long,
    val previousLabel: String?,
    val previousTotal: Long?,
    val changePercent: Double?,
    val slices: List<ReportDonutSlice>,
    val donutSlices: List<ReportDonutSlice>,
) {
    /** Irisan kecil dari daftar menyorot irisan gabungan "Lainnya" di donut. */
    fun donutKeyOf(sliceKey: String?): String? = when {
        sliceKey == null || donutSlices.any { it.key == sliceKey } -> sliceKey
        slices.any { it.key == sliceKey } -> donutSlices.last().key
        else -> sliceKey
    }

    fun sliceOf(key: String?): ReportDonutSlice? = (slices + donutSlices).firstOrNull { it.key == key }
}

internal fun buildChartData(state: ActivityUiState, kind: ReportChartKind): ReportChartData =
    if (kind == ReportChartKind.EXPENSE) expenseChartData(state) else incomeChartData(state)

private fun expenseChartData(state: ActivityUiState): ReportChartData {
    val report = state.report
    val transactions = state.reportTransactions(TransactionType.EXPENSE)
    val slices = report.items.mapIndexed { index, item ->
        ReportDonutSlice(
            key = "exp_${item.category.key}",
            label = item.category.label,
            amount = item.amount,
            percent = item.percent,
            color = DonutPalette.Expense.colorAt(index),
            icon = DonutIcon.OfCategory(item.category),
            transactions = transactions.filter { (it.category ?: Category.LAINNYA) == item.category },
        )
    }
    return ReportChartData(
        kind = ReportChartKind.EXPENSE,
        totalLabel = "Total Pengeluaran",
        total = report.total,
        previousLabel = report.previousLabel,
        previousTotal = report.previousTotal,
        changePercent = report.changePercent,
        slices = slices,
        donutSlices = slices.groupSmallSlices { rest, amount, percent -> othersSlice("exp_others", rest, amount, percent, DonutPalette.Expense) },
    )
}

private fun incomeChartData(state: ActivityUiState): ReportChartData {
    val report = state.incomeReport
    val transactions = state.reportTransactions(TransactionType.INCOME)
    val slices = report.items.mapIndexed { index, item ->
        ReportDonutSlice(
            key = "inc_${item.assetId}",
            label = item.assetName,
            amount = item.amount,
            percent = item.percent,
            color = DonutPalette.Income.colorAt(index),
            icon = DonutIcon.OfAsset(item.source),
            transactions = transactions.filter { it.source.assetId == item.assetId },
        )
    }
    val previous = report.previousTotal
    return ReportChartData(
        kind = ReportChartKind.INCOME,
        totalLabel = "Total Pemasukan",
        total = report.total,
        previousLabel = report.previousLabel,
        previousTotal = previous,
        changePercent = if (previous == 0L) null else (report.total - previous) * 100.0 / previous,
        slices = slices,
        donutSlices = slices.groupSmallSlices { rest, amount, percent -> othersSlice("inc_others", rest, amount, percent, DonutPalette.Income) },
    )
}

private fun othersSlice(key: String, rest: List<ReportDonutSlice>, amount: Long, percent: Int, palette: DonutPalette) =
    ReportDonutSlice(
        key = key,
        label = "Lainnya",
        amount = amount,
        percent = percent,
        color = palette.others,
        icon = DonutIcon.OfCategory(Category.LAINNYA),
        transactions = rest.flatMap { it.transactions }.sortedByDescending { it.date },
    )
