package com.nucleus.rupiku.ui.model

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.report.DateRange
import com.nucleus.rupiku.domain.report.ReportCalculator
import java.time.LocalDate
import java.time.YearMonth

enum class ReportRange(val label: String) { WEEKLY("Mingguan"), MONTHLY("Bulanan") }

data class IncomeItemUi(val assetId: Long, val assetName: String, val source: AssetSource, val amount: Long, val percent: Int)

data class IncomeReportUi(val total: Long, val previousLabel: String, val previousTotal: Long, val items: List<IncomeItemUi>)

fun reportDates(range: ReportRange, period: YearMonth, today: LocalDate): DateRange = when (range) {
    ReportRange.MONTHLY -> ReportCalculator.month(period)
    ReportRange.WEEKLY -> ReportCalculator.week(period, today)
}

fun previousDates(range: ReportRange, period: YearMonth, today: LocalDate): DateRange = when (range) {
    ReportRange.MONTHLY -> ReportCalculator.previousMonth(period)
    ReportRange.WEEKLY -> ReportCalculator.previousWeek(ReportCalculator.week(period, today))
}

fun expenseReport(
    transactions: List<TransactionUi>,
    range: ReportRange,
    period: YearMonth,
    today: LocalDate,
): ReportUi {
    val dates = reportDates(range, period, today)
    val previous = previousDates(range, period, today)
    val report = ReportCalculator.summarize(
        transactions.of(TransactionType.EXPENSE, dates).map { (it.category ?: Category.LAINNYA) to it.amount },
        transactions.of(TransactionType.EXPENSE, previous).sumOf { it.amount },
    )
    return ReportUi(
        periodLabel = periodLabel(range, dates),
        total = report.total,
        previousLabel = periodLabel(range, previous),
        previousTotal = report.previousTotal,
        items = report.slices.map { ReportItemUi(it.key, it.amount, it.percent) },
    )
}

fun incomeReport(
    transactions: List<TransactionUi>,
    assets: List<AssetUi>,
    range: ReportRange,
    period: YearMonth,
    today: LocalDate,
): IncomeReportUi {
    val previous = previousDates(range, period, today)
    val report = ReportCalculator.summarize(
        transactions.of(TransactionType.INCOME, reportDates(range, period, today)).map { it.source.assetId to it.amount },
        transactions.of(TransactionType.INCOME, previous).sumOf { it.amount },
    )
    return IncomeReportUi(
        total = report.total,
        previousLabel = periodLabel(range, previous),
        previousTotal = report.previousTotal,
        items = report.slices.map { slice ->
            val asset = assets.firstOrNull { it.id == slice.key }
            IncomeItemUi(slice.key, asset?.name ?: "Aset", asset?.source ?: AssetSource.BANK, slice.amount, slice.percent)
        },
    )
}

private fun List<TransactionUi>.of(type: TransactionType, dates: DateRange): List<TransactionUi> =
    filter { it.type == type && it.date in dates.start..dates.end }

/** "Desember", "14–20 Des", atau "30 Nov–6 Des". */
private fun periodLabel(range: ReportRange, dates: DateRange): String {
    if (range == ReportRange.MONTHLY) return IndoDate.monthName(dates.start)
    val start = if (dates.start.month == dates.end.month) "${dates.start.dayOfMonth}" else IndoDate.short(dates.start)
    return "$start–${IndoDate.short(dates.end)}"
}
