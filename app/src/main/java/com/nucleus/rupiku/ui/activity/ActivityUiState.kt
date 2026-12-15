package com.nucleus.rupiku.ui.activity

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.FundSource
import com.nucleus.rupiku.ui.model.ReportUi
import com.nucleus.rupiku.ui.model.StreakUi
import com.nucleus.rupiku.ui.model.available
import com.nucleus.rupiku.ui.model.TransactionUi
import java.time.LocalDate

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

data class DayGroup(val date: LocalDate, val items: List<TransactionUi>) {
    val expenseTotal: Long get() = items.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
}

data class ActivityUiState(
    val tab: ActivityTab,
    val today: LocalDate,
    val assets: List<AssetUi>,
    val transactions: List<TransactionUi>,
    val bills: List<BillUi>,
    val monthlyReport: ReportUi,
    val weeklyReport: ReportUi,
    val streak: StreakUi,
    val filter: HistoryFilter = HistoryFilter(),
    val filterDraft: HistoryFilter? = null,
    val billsExpanded: Boolean = true,
    val reportRange: ReportRange = ReportRange.MONTHLY,
    val paying: BillUi? = null,
    val payingSource: FundSource? = null,
    val payingSourcePickerOpen: Boolean = false,
) {
    val history: List<DayGroup>
        get() = transactions.filter(filter::matches)
            .groupBy { it.date }
            .toSortedMap(compareByDescending { it })
            .map { (date, items) -> DayGroup(date, items) }

    val unpaidBills: List<BillUi> get() = bills.filter { it.isUnpaid(today) }.sortedBy { it.nextDueDate }
    val unpaidTotal: Long get() = unpaidBills.sumOf { it.amount }
    /** Saldo kantong tidak boleh minus: bayar hanya jika sumber dana cukup. */
    val canPay: Boolean get() = paying != null && payingSource?.let { assets.available(it) >= paying.amount } == true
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
    data object BillsToggled : ActivityEvent
    data class PayBillClicked(val billId: Long) : ActivityEvent
    data object PaySourceClicked : ActivityEvent
    data class PaySourceSelected(val source: FundSource) : ActivityEvent
    data object PayConfirmed : ActivityEvent
    data object PayClosed : ActivityEvent
    data object PayTransferFirstClicked : ActivityEvent
    data object ManageSubscriptionsClicked : ActivityEvent
    data class TransactionClicked(val id: Long) : ActivityEvent
    data class ReportRangeSelected(val range: ReportRange) : ActivityEvent
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

fun ActivityUiState.reduce(event: ActivityEvent): ActivityUiState = when (event) {
    is ActivityEvent.TabSelected -> copy(tab = event.tab, billsExpanded = event.tab == ActivityTab.HISTORY)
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
    ActivityEvent.BillsToggled -> copy(billsExpanded = !billsExpanded)
    is ActivityEvent.PayBillClicked -> bills.firstOrNull { it.id == event.billId }
        ?.let { copy(paying = it, payingSource = it.source) } ?: this
    ActivityEvent.PaySourceClicked -> copy(payingSourcePickerOpen = true)
    is ActivityEvent.PaySourceSelected -> copy(payingSource = event.source, payingSourcePickerOpen = false)
    ActivityEvent.PayClosed -> if (payingSourcePickerOpen) copy(payingSourcePickerOpen = false) else copy(paying = null, payingSource = null)
    // Fase 1: bayar hanya menutup lembar; pencatatan pengeluaran di Fase 4.
    ActivityEvent.PayConfirmed -> if (!canPay) this else copy(paying = null, payingSource = null)
    ActivityEvent.PayTransferFirstClicked -> copy(paying = null, payingSource = null, payingSourcePickerOpen = false)
    is ActivityEvent.ReportRangeSelected -> copy(reportRange = event.range)
    ActivityEvent.ManageSubscriptionsClicked, is ActivityEvent.TransactionClicked -> this
}
