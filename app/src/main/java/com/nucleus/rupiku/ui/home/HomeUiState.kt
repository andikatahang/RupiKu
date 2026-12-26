package com.nucleus.rupiku.ui.home

import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.model.IncomeReportUi
import com.nucleus.rupiku.ui.model.ReportUi
import com.nucleus.rupiku.ui.model.UserUi
import com.nucleus.rupiku.ui.model.available
import java.time.LocalDate

data class HomeUiState(
    val user: UserUi,
    val today: LocalDate,
    val assets: List<AssetUi>,
    val budgets: List<BudgetUi>,
    val bills: List<BillUi>,
    val paying: BillUi? = null,
    val payingSource: FundSource? = null,
    val payingSourcePickerOpen: Boolean = false,
    val monthlyReport: ReportUi = ReportUi("", 0, "", 0, emptyList()),
    val monthlyIncome: IncomeReportUi = IncomeReportUi(0, "", 0, emptyList()),
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
    val saveStatus: SaveMorphStatus = SaveMorphStatus.IDLE,
    val message: String? = null,
) {
    val isEmpty: Boolean get() = assets.isEmpty()
    val totalAssets: Long get() = assets.sumOf { it.balance }
    val pocketCount: Int get() = assets.sumOf { it.pockets.size }
    val allowances: List<BudgetUi> get() = budgets.filter { it.dailyMode && !it.finished }
    val alerts: List<BudgetUi> get() = budgets.filter { it.status != BudgetStatus.SAFE && !it.finished }
    val unpaidBills: List<BillUi> get() = bills.filter { it.isUnpaid(today) }.sortedBy { it.nextDueDate }
    val unpaidTotal: Long get() = unpaidBills.sumOf { it.amount }
    /** Saldo kantong tidak boleh minus: bayar hanya jika sumber dana cukup. Selama animasi simpan saldo sudah terpotong, jadi tidak diperiksa lagi. */
    val canPay: Boolean get() = paying != null && payingSource != null &&
        (saveStatus != SaveMorphStatus.IDLE || assets.available(payingSource) >= paying.amount)
}

sealed interface HomeEvent {
    data object AssistantClicked : HomeEvent
    data object BudgetClicked : HomeEvent
    data object AddAssetClicked : HomeEvent
    data class AssetClicked(val assetId: Long) : HomeEvent
    data class PayBillClicked(val billId: Long) : HomeEvent
    data object PaySourceClicked : HomeEvent
    data class PaySourceSelected(val source: FundSource) : HomeEvent
    data object PayConfirmed : HomeEvent
    data object PayClosed : HomeEvent
    data object PayTransferFirstClicked : HomeEvent
    data object ManageSubscriptionsClicked : HomeEvent
    data object ReportClicked : HomeEvent
    data object SaveSettled : HomeEvent
    data object RetryClicked : HomeEvent
}

fun HomeUiState.reduce(event: HomeEvent): HomeUiState {
    if (event == HomeEvent.SaveSettled) {
        // Sukses: lembar sudah turun. Gagal: lembar tetap terbuka.
        return if (saveStatus == SaveMorphStatus.SUCCESS) closePay() else copy(saveStatus = SaveMorphStatus.IDLE)
    }
    // Selama menyimpan lembar bayar tidak bisa diubah. Saat gagal lembarnya bisa diturunkan, jadi harus ikut dibuang.
    val closingFailed = event == HomeEvent.PayClosed && saveStatus == SaveMorphStatus.ERROR
    if (saveStatus != SaveMorphStatus.IDLE && !closingFailed) return this
    return when (event) {
        is HomeEvent.PayBillClicked -> bills.firstOrNull { it.id == event.billId }
            ?.let { copy(paying = it, payingSource = it.source, message = null) } ?: this
        HomeEvent.PaySourceClicked -> copy(payingSourcePickerOpen = true)
        is HomeEvent.PaySourceSelected -> copy(payingSource = event.source, payingSourcePickerOpen = false, message = null)
        HomeEvent.PayClosed -> if (payingSourcePickerOpen) copy(payingSourcePickerOpen = false) else closePay()
        HomeEvent.PayTransferFirstClicked -> closePay()
        HomeEvent.PayConfirmed, HomeEvent.SaveSettled, HomeEvent.RetryClicked,
        HomeEvent.AssistantClicked, HomeEvent.BudgetClicked, HomeEvent.AddAssetClicked,
        is HomeEvent.AssetClicked, HomeEvent.ManageSubscriptionsClicked, HomeEvent.ReportClicked,
        -> this
    }
}

private fun HomeUiState.closePay(): HomeUiState = copy(
    paying = null,
    payingSource = null,
    payingSourcePickerOpen = false,
    saveStatus = SaveMorphStatus.IDLE,
    message = null,
)
