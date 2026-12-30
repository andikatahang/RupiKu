package com.nucleus.rupiku.ui.activity

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.report.DateRange
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.IncomeReportUi
import com.nucleus.rupiku.ui.model.ReportRange
import com.nucleus.rupiku.ui.model.ReportUi
import com.nucleus.rupiku.ui.model.TransactionUi
import com.nucleus.rupiku.ui.model.expenseReport
import com.nucleus.rupiku.ui.model.incomeReport
import com.nucleus.rupiku.ui.model.reportDates
import java.time.LocalDate
import java.time.YearMonth

/** Set kosong berarti "semua". */
data class HistoryFilter(
    val types: Set<TransactionType> = emptySet(),
    val categories: Set<Category> = emptySet(),
    val sources: Set<FundSource> = emptySet(),
    val assetSources: Set<AssetSource> = emptySet(),
) {
    fun matches(tx: TransactionUi, assetSourceById: Map<Long, AssetSource> = emptyMap()): Boolean {
        val typeOk = types.isEmpty() || tx.type in types
        val categoryOk = categories.isEmpty() || tx.category?.let { it in categories } == true
        val sourceOk = sources.isEmpty() || tx.source in sources || tx.target?.let { it in sources } == true
        val assetSourceOk = assetSources.isEmpty() ||
            assetSourceById[tx.source.assetId]?.let { it in assetSources } == true ||
            tx.target?.assetId?.let { assetSourceById[it] in assetSources } == true
        return typeOk && categoryOk && sourceOk && assetSourceOk
    }
}

enum class ReportChartKind(val label: String) { EXPENSE("Pengeluaran"), INCOME("Pemasukan") }

data class DayGroup(val date: LocalDate, val items: List<TransactionUi>) {
    val expenseTotal: Long get() = items.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
}

data class ActivityUiState(
    val tab: ActivityTab,
    val today: LocalDate,
    val assets: List<AssetUi> = emptyList(),
    /** Seluruh rentang yang diamati: lebih lebar dari bulan terpilih. */
    val transactions: List<TransactionUi> = emptyList(),
    val filter: HistoryFilter = HistoryFilter(),
    val filterDraft: HistoryFilter? = null,
    val reportRange: ReportRange = ReportRange.MONTHLY,
    val reportChartKind: ReportChartKind = ReportChartKind.EXPENSE,
    val selectedReportSliceKey: String? = null,
    val selectedPeriod: YearMonth = YearMonth.from(today),
    val report: ReportUi = expenseReport(transactions, reportRange, selectedPeriod, today),
    val incomeReport: IncomeReportUi = incomeReport(transactions, assets, reportRange, selectedPeriod, today),
    val reportDates: DateRange = reportDates(reportRange, selectedPeriod, today),
    val years: List<Int> = listOf(today.year),
    val categoryChoices: List<Category> = Category.orderable(emptyList()),
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
) {
    /** Menghitung ulang laporan setelah data, periode, atau rentangnya berganti. */
    fun withReports(): ActivityUiState = copy(
        report = expenseReport(transactions, reportRange, selectedPeriod, today),
        incomeReport = incomeReport(transactions, assets, reportRange, selectedPeriod, today),
        reportDates = reportDates(reportRange, selectedPeriod, today),
    )

    /** Transaksi penyusun laporan, pada tanggal yang sama dengan totalnya. */
    fun reportTransactions(type: TransactionType): List<TransactionUi> =
        transactions.filter { it.type == type && it.date in reportDates.start..reportDates.end }

    val history: List<DayGroup>
        get() {
            val sourceById = assets.associate { it.id to it.source }
            return transactions
                .filter { YearMonth.from(it.date) == selectedPeriod && filter.matches(it, sourceById) }
                .groupBy { it.date }
                .toSortedMap(compareByDescending { it })
                .map { (date, items) -> DayGroup(date, items) }
        }

    /** Segmen cepat di atas riwayat: null = Semua. */
    val quickType: TransactionType? get() = filter.types.singleOrNull()

    /** Jumlah filter aktif di luar tab jenis (kategori & jenis aset). */
    val detailFilterCount: Int get() = filter.categories.size + filter.assetSources.size + filter.sources.size

    /** Ringkasan singkat filter aktif untuk strip di atas daftar riwayat. */
    val detailFilterSummary: String
        get() = buildList {
            filter.categories.forEach { add(it.label) }
            filter.assetSources.forEach { add(if (it == AssetSource.EWALLET) "E-Wallet" else it.label) }
        }.joinToString(", ")
}

sealed interface ActivityEvent {
    data class TabSelected(val tab: ActivityTab) : ActivityEvent
    data class QuickTypeSelected(val type: TransactionType?) : ActivityEvent
    data object FilterClicked : ActivityEvent
    data class FilterTypeToggled(val type: TransactionType?) : ActivityEvent
    data class FilterCategoryToggled(val category: Category) : ActivityEvent
    data class FilterSourceToggled(val source: FundSource) : ActivityEvent
    data class FilterAssetSourceToggled(val source: AssetSource) : ActivityEvent
    data object ClearDetailFilters : ActivityEvent
    data object FilterReset : ActivityEvent
    data object FilterApplied : ActivityEvent
    data object FilterClosed : ActivityEvent
    data class TransactionClicked(val id: Long) : ActivityEvent
    data class ReportRangeSelected(val range: ReportRange) : ActivityEvent
    data class ReportChartKindSelected(val kind: ReportChartKind) : ActivityEvent
    data class ReportSliceSelected(val sliceKey: String?) : ActivityEvent
    data class PeriodSelected(val period: YearMonth) : ActivityEvent
    data object RetryClicked : ActivityEvent
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

fun ActivityUiState.reduce(event: ActivityEvent): ActivityUiState = when (event) {
    is ActivityEvent.TabSelected -> copy(tab = event.tab)
    is ActivityEvent.QuickTypeSelected -> copy(filter = filter.copy(types = setOfNotNull(event.type)))
    ActivityEvent.FilterClicked -> copy(filterDraft = filter)
    is ActivityEvent.FilterTypeToggled -> copy(
        filterDraft = filterDraft?.let { d ->
            val nextTypes = event.type?.let { setOf(it) } ?: emptySet()
            val allowedCategories = when (nextTypes.singleOrNull()) {
                TransactionType.EXPENSE -> d.categories.filter { it.forExpense }.toSet()
                TransactionType.INCOME -> d.categories.filter { it.forIncome }.toSet()
                TransactionType.TRANSFER -> emptySet()
                null -> d.categories
            }
            d.copy(types = nextTypes, categories = allowedCategories)
        },
    )
    is ActivityEvent.FilterCategoryToggled -> copy(filterDraft = filterDraft?.let { it.copy(categories = it.categories.toggle(event.category)) })
    is ActivityEvent.FilterSourceToggled -> copy(filterDraft = filterDraft?.let { it.copy(sources = it.sources.toggle(event.source)) })
    is ActivityEvent.FilterAssetSourceToggled -> copy(
        filterDraft = filterDraft?.let { it.copy(assetSources = it.assetSources.toggle(event.source)) },
    )
    ActivityEvent.ClearDetailFilters -> copy(
        filter = filter.copy(categories = emptySet(), assetSources = emptySet(), sources = emptySet()),
    )
    ActivityEvent.FilterReset -> copy(filterDraft = HistoryFilter())
    ActivityEvent.FilterApplied -> copy(filter = filterDraft ?: filter, filterDraft = null)
    ActivityEvent.FilterClosed -> copy(filterDraft = null)
    is ActivityEvent.ReportRangeSelected -> copy(reportRange = event.range, selectedReportSliceKey = null)
    is ActivityEvent.ReportChartKindSelected -> copy(reportChartKind = event.kind, selectedReportSliceKey = null)
    is ActivityEvent.ReportSliceSelected -> copy(
        selectedReportSliceKey = if (event.sliceKey == null || selectedReportSliceKey == event.sliceKey) null else event.sliceKey,
    )
    is ActivityEvent.PeriodSelected -> copy(selectedPeriod = event.period, selectedReportSliceKey = null)
    is ActivityEvent.TransactionClicked, ActivityEvent.RetryClicked -> this
}
