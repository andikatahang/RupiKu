package com.nucleus.rupiku.ui.activity

import androidx.compose.ui.graphics.Color
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.components.DonutIcon
import com.nucleus.rupiku.ui.components.DonutPalette
import com.nucleus.rupiku.ui.components.DonutSlice
import com.nucleus.rupiku.ui.components.groupSmallSlices
import com.nucleus.rupiku.ui.model.TransactionUi
import com.nucleus.rupiku.ui.model.previousDates
import java.time.temporal.ChronoUnit

internal data class ReportDonutSlice(
    override val key: String,
    override val label: String,
    override val amount: Long,
    override val percent: Int,
    override val color: Color,
    override val icon: DonutIcon,
    val transactions: List<TransactionUi>,
    /** Selisih nominal kategori/sumber ini terhadap periode sebelumnya (null jika periode lalu kosong). */
    val deltaFromPrevious: Long? = null,
) : DonutSlice

/** Selisih kategori/sumber terhadap periode sebelumnya untuk kartu Hemat & Boros. */
internal data class ReportCategoryDelta(
    val sliceKey: String?,
    val label: String,
    val icon: DonutIcon,
    val deltaAmount: Long,
)

/** Ringkasan gabungan Hemat/Boros berbasis sisa uang (pemasukan - pengeluaran) vs periode sebelumnya. */
internal data class ReportNetSavings(
    val currentNet: Long,
    val currentIncome: Long,
    val savingsRatePercent: Int?,
    val previousLabel: String?,
    val previousNet: Long?,
    /** Positif = sisa uang lebih banyak dari periode lalu (Hemat), negatif = lebih sedikit (Boros). */
    val diffFromPrevious: Long?,
    val diffPercent: Double?,
)

internal data class ReportChartData(
    val kind: ReportChartKind,
    val totalLabel: String,
    val periodLabel: String,
    val total: Long,
    val previousLabel: String?,
    val previousTotal: Long?,
    val changePercent: Double?,
    val transactionCount: Int,
    val daysInPeriod: Int,
    val dailyAverage: Long,
    val netSavings: ReportNetSavings?,
    val hasPreviousCategoryData: Boolean,
    val mostSaved: ReportCategoryDelta?,
    val mostOverspent: ReportCategoryDelta?,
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

private fun buildNetSavings(state: ActivityUiState): ReportNetSavings? {
    val curIncome = state.incomeReport.total
    val curExpense = state.report.total
    val prevIncome = state.incomeReport.previousTotal
    val prevExpense = state.report.previousTotal
    val hasCur = curIncome > 0L || curExpense > 0L
    val hasPrev = prevIncome > 0L || prevExpense > 0L
    if (!hasCur && !hasPrev) return null

    val curNet = curIncome - curExpense
    val prevNet = if (hasPrev) prevIncome - prevExpense else null
    val diff = prevNet?.let { curNet - it }
    val diffPct = if (prevNet != null && prevNet != 0L) {
        (curNet - prevNet) * 100.0 / kotlin.math.abs(prevNet)
    } else {
        null
    }
    val savingsRate = if (curIncome > 0L) ((curNet * 100.0) / curIncome).toInt() else null
    val prevLabel = state.report.previousLabel ?: state.incomeReport.previousLabel
    return ReportNetSavings(
        currentNet = curNet,
        currentIncome = curIncome,
        savingsRatePercent = savingsRate,
        previousLabel = prevLabel,
        previousNet = prevNet,
        diffFromPrevious = diff,
        diffPercent = diffPct,
    )
}

private fun expenseChartData(state: ActivityUiState): ReportChartData {
    val report = state.report
    val transactions = state.reportTransactions(TransactionType.EXPENSE)
    val prevDates = previousDates(state.reportRange, state.selectedPeriod, state.today)
    val prevTransactions = state.transactions.filter {
        it.type == TransactionType.EXPENSE && it.date in prevDates.start..prevDates.end
    }
    val days = ChronoUnit.DAYS.between(state.reportDates.start, state.reportDates.end).toInt().coerceAtLeast(0) + 1
    val hasPrev = prevTransactions.isNotEmpty() || report.previousTotal > 0L
    val prevByCat = prevTransactions.groupBy { it.category ?: Category.LAINNYA }.mapValues { (_, list) -> list.sumOf { it.amount } }
    val slices = report.items.mapIndexed { index, item ->
        val prevAmt = prevByCat[item.category] ?: 0L
        ReportDonutSlice(
            key = "exp_${item.category.key}",
            label = item.category.label,
            amount = item.amount,
            percent = item.percent,
            color = DonutPalette.Expense.colorAt(index),
            icon = DonutIcon.OfCategory(item.category),
            transactions = transactions.filter { (it.category ?: Category.LAINNYA) == item.category },
            deltaFromPrevious = if (hasPrev) item.amount - prevAmt else null,
        )
    }
    val sliceKeys = slices.map { it.key }.toSet()
    val currentByCat = transactions.groupBy { it.category ?: Category.LAINNYA }.mapValues { (_, list) -> list.sumOf { it.amount } }
    val allCats = (currentByCat.keys + prevByCat.keys)
    val deltas = if (hasPrev) {
        allCats.map { cat ->
            val diff = (currentByCat[cat] ?: 0L) - (prevByCat[cat] ?: 0L)
            val key = "exp_${cat.key}"
            ReportCategoryDelta(
                sliceKey = key.takeIf { it in sliceKeys },
                label = cat.label,
                icon = DonutIcon.OfCategory(cat),
                deltaAmount = diff,
            )
        }
    } else {
        emptyList()
    }
    val mostSaved = deltas.filter { it.deltaAmount < 0L }.minByOrNull { it.deltaAmount }
    val mostOverspent = deltas.filter { it.deltaAmount > 0L }.maxByOrNull { it.deltaAmount }

    return ReportChartData(
        kind = ReportChartKind.EXPENSE,
        totalLabel = "Total Pengeluaran",
        periodLabel = IndoDate.monthYear(state.selectedPeriod),
        total = report.total,
        previousLabel = report.previousLabel,
        previousTotal = report.previousTotal,
        changePercent = report.changePercent,
        transactionCount = transactions.size,
        daysInPeriod = days,
        dailyAverage = if (days > 0) report.total / days else 0L,
        netSavings = buildNetSavings(state),
        hasPreviousCategoryData = hasPrev,
        mostSaved = mostSaved,
        mostOverspent = mostOverspent,
        slices = slices,
        donutSlices = slices.groupSmallSlices { rest, amount, percent -> othersSlice("exp_others", rest, amount, percent, DonutPalette.Expense) },
    )
}

private fun incomeChartData(state: ActivityUiState): ReportChartData {
    val report = state.incomeReport
    val transactions = state.reportTransactions(TransactionType.INCOME)
    val prevDates = previousDates(state.reportRange, state.selectedPeriod, state.today)
    val prevTransactions = state.transactions.filter {
        it.type == TransactionType.INCOME && it.date in prevDates.start..prevDates.end
    }
    val days = ChronoUnit.DAYS.between(state.reportDates.start, state.reportDates.end).toInt().coerceAtLeast(0) + 1
    val previous = report.previousTotal
    val hasPrev = prevTransactions.isNotEmpty() || previous > 0L
    val prevByCat = prevTransactions.groupBy { it.category ?: Category.PEMASUKAN_LAINNYA }.mapValues { (_, list) -> list.sumOf { it.amount } }
    val slices = report.items.mapIndexed { index, item ->
        val prevAmt = prevByCat[item.category] ?: 0L
        ReportDonutSlice(
            key = "inc_${item.category.key}",
            label = item.category.label,
            amount = item.amount,
            percent = item.percent,
            color = DonutPalette.Income.colorAt(index),
            icon = DonutIcon.OfCategory(item.category),
            transactions = transactions.filter { (it.category ?: Category.PEMASUKAN_LAINNYA) == item.category },
            deltaFromPrevious = if (hasPrev) item.amount - prevAmt else null,
        )
    }
    val sliceKeys = slices.map { it.key }.toSet()
    val currentByCat = transactions.groupBy { it.category ?: Category.PEMASUKAN_LAINNYA }.mapValues { (_, list) -> list.sumOf { it.amount } }
    val deltas = if (hasPrev) {
        (currentByCat.keys + prevByCat.keys).map { cat ->
            val diff = (currentByCat[cat] ?: 0L) - (prevByCat[cat] ?: 0L)
            val key = "inc_${cat.key}"
            ReportCategoryDelta(
                sliceKey = key.takeIf { it in sliceKeys },
                label = cat.label,
                icon = DonutIcon.OfCategory(cat),
                deltaAmount = diff,
            )
        }
    } else {
        emptyList()
    }
    // Untuk pemasukan: positif = naik (baik), negatif = turun.
    val mostIncreased = deltas.filter { it.deltaAmount > 0L }.maxByOrNull { it.deltaAmount }
    val mostDecreased = deltas.filter { it.deltaAmount < 0L }.minByOrNull { it.deltaAmount }

    return ReportChartData(
        kind = ReportChartKind.INCOME,
        totalLabel = "Total Pemasukan",
        periodLabel = IndoDate.monthYear(state.selectedPeriod),
        total = report.total,
        previousLabel = report.previousLabel,
        previousTotal = previous,
        changePercent = if (previous == 0L) null else (report.total - previous) * 100.0 / previous,
        transactionCount = transactions.size,
        daysInPeriod = days,
        dailyAverage = if (days > 0) report.total / days else 0L,
        netSavings = buildNetSavings(state),
        hasPreviousCategoryData = hasPrev,
        mostSaved = mostIncreased,
        mostOverspent = mostDecreased,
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
        deltaFromPrevious = rest.mapNotNull { it.deltaFromPrevious }.takeIf { it.isNotEmpty() }?.sum(),
    )
