package com.nucleus.rupiku.ui.activity

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.FundSource
import com.nucleus.rupiku.ui.model.ReportUi
import com.nucleus.rupiku.ui.model.StreakUi
import com.nucleus.rupiku.ui.model.TransactionUi
import java.time.LocalDate
import java.time.YearMonth

/** Set kosong berarti "semua". */
data class HistoryFilter(
    val types: Set<TransactionType> = emptySet(),
    val categories: Set<Category> = emptySet(),
    val sources: Set<FundSource> = emptySet(),
) {
    fun matches(tx: TransactionUi): Boolean {
        val typeOk = types.isEmpty() || tx.type in types
        val categoryOk = categories.isEmpty() || tx.category?.let { it in categories } == true
        val sourceOk = sources.isEmpty() || tx.source in sources || tx.target?.let { it in sources } == true
        return typeOk && categoryOk && sourceOk
    }
}

enum class ReportRange(val label: String) { WEEKLY("Mingguan"), MONTHLY("Bulanan") }

enum class ReportChartKind(val label: String) { EXPENSE("Pengeluaran"), INCOME("Pemasukan") }

data class DayGroup(val date: LocalDate, val items: List<TransactionUi>) {
    val expenseTotal: Long get() = items.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
}

data class ActivityUiState(
    val tab: ActivityTab,
    val today: LocalDate,
    val assets: List<AssetUi>,
    val transactions: List<TransactionUi>,
    val monthlyReport: ReportUi,
    val weeklyReport: ReportUi,
    val streak: StreakUi,
    val filter: HistoryFilter = HistoryFilter(),
    val filterDraft: HistoryFilter? = null,
    val reportRange: ReportRange = ReportRange.MONTHLY,
    val reportChartKind: ReportChartKind = ReportChartKind.EXPENSE,
    val selectedReportSliceKey: String? = null,
    val selectedPeriod: YearMonth = YearMonth.from(today),
) {
    val availableYears: List<Int>
        get() = ((today.year - 3)..today.year).toList()
            .plus(transactions.map { it.date.year })
            .distinct()
            .sortedDescending()

    val history: List<DayGroup>
        get() = transactions
            .filter { YearMonth.from(it.date) == selectedPeriod && filter.matches(it) }
            .groupBy { it.date }
            .toSortedMap(compareByDescending { it })
            .map { (date, items) -> DayGroup(date, items) }

    val report: ReportUi get() = if (reportRange == ReportRange.MONTHLY) monthlyReport else weeklyReport

    /** Segmen cepat di atas riwayat: null = Semua. */
    val quickType: TransactionType? get() = filter.types.singleOrNull()
}

sealed interface ActivityEvent {
    data class TabSelected(val tab: ActivityTab) : ActivityEvent
    data class QuickTypeSelected(val type: TransactionType?) : ActivityEvent
    data object FilterClicked : ActivityEvent
    data class FilterTypeToggled(val type: TransactionType?) : ActivityEvent
    data class FilterCategoryToggled(val category: Category) : ActivityEvent
    data class FilterSourceToggled(val source: FundSource) : ActivityEvent
    data object FilterReset : ActivityEvent
    data object FilterApplied : ActivityEvent
    data object FilterClosed : ActivityEvent
    data class TransactionClicked(val id: Long) : ActivityEvent
    data class ReportRangeSelected(val range: ReportRange) : ActivityEvent
    data class ReportChartKindSelected(val kind: ReportChartKind) : ActivityEvent
    data class ReportSliceSelected(val sliceKey: String?) : ActivityEvent
    data class PeriodSelected(val period: YearMonth) : ActivityEvent
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

fun ActivityUiState.reduce(event: ActivityEvent): ActivityUiState = when (event) {
    is ActivityEvent.TabSelected -> copy(tab = event.tab)
    is ActivityEvent.QuickTypeSelected -> copy(filter = filter.copy(types = setOfNotNull(event.type)))
    ActivityEvent.FilterClicked -> copy(filterDraft = filter)
    is ActivityEvent.FilterTypeToggled -> copy(
        filterDraft = filterDraft?.let { d -> d.copy(types = event.type?.let { d.types.toggle(it) } ?: emptySet()) },
    )
    is ActivityEvent.FilterCategoryToggled -> copy(filterDraft = filterDraft?.let { it.copy(categories = it.categories.toggle(event.category)) })
    is ActivityEvent.FilterSourceToggled -> copy(filterDraft = filterDraft?.let { it.copy(sources = it.sources.toggle(event.source)) })
    ActivityEvent.FilterReset -> copy(filterDraft = HistoryFilter())
    ActivityEvent.FilterApplied -> copy(filter = filterDraft ?: filter, filterDraft = null)
    ActivityEvent.FilterClosed -> copy(filterDraft = null)
    is ActivityEvent.ReportRangeSelected -> copy(reportRange = event.range, selectedReportSliceKey = null)
    is ActivityEvent.ReportChartKindSelected -> copy(reportChartKind = event.kind, selectedReportSliceKey = null)
    is ActivityEvent.ReportSliceSelected -> copy(
        selectedReportSliceKey = if (event.sliceKey == null || selectedReportSliceKey == event.sliceKey) null else event.sliceKey,
    )
    is ActivityEvent.PeriodSelected -> copy(selectedPeriod = event.period, selectedReportSliceKey = null)
    is ActivityEvent.TransactionClicked -> this
}
