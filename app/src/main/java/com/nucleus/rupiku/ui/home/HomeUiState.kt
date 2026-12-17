package com.nucleus.rupiku.ui.home

import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.model.FundSource
import com.nucleus.rupiku.ui.model.ReportUi
import com.nucleus.rupiku.ui.model.UserUi
import com.nucleus.rupiku.ui.model.available
import com.nucleus.rupiku.ui.sample.SampleData
import java.time.LocalDate

enum class HomeTab(val label: String) { ASSETS("Aset"), BILLS("Tagihan") }

data class HomeUiState(
    val user: UserUi,
    val today: LocalDate,
    val assets: List<AssetUi>,
    val budgets: List<BudgetUi>,
    val bills: List<BillUi>,
    val tab: HomeTab = HomeTab.ASSETS,
    val paying: BillUi? = null,
    val payingSource: FundSource? = null,
    val payingSourcePickerOpen: Boolean = false,
    val monthlyReport: ReportUi = SampleData.reportMonthly,
    val monthlyIncomeTotal: Long = 3_250_000L,
) {
    val isEmpty: Boolean get() = assets.isEmpty()
    val totalAssets: Long get() = assets.sumOf { it.balance }
    val pocketCount: Int get() = assets.sumOf { it.pockets.size }
    val allowances: List<BudgetUi> get() = budgets.filter { it.dailyMode && !it.finished }
    val alerts: List<BudgetUi> get() = budgets.filter { it.status != BudgetStatus.SAFE && !it.finished }
    val unpaidBills: List<BillUi> get() = bills.filter { it.isUnpaid(today) }.sortedBy { it.nextDueDate }
    val unpaidTotal: Long get() = unpaidBills.sumOf { it.amount }
    /** Saldo kantong tidak boleh minus: bayar hanya jika sumber dana cukup. */
    val canPay: Boolean get() = paying != null && payingSource?.let { assets.available(it) >= paying.amount } == true
}

sealed interface HomeEvent {
    data class TabSelected(val tab: HomeTab) : HomeEvent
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
}

fun HomeUiState.reduce(event: HomeEvent): HomeUiState = when (event) {
    is HomeEvent.TabSelected -> copy(tab = event.tab)
    is HomeEvent.PayBillClicked -> bills.firstOrNull { it.id == event.billId }
        ?.let { copy(paying = it, payingSource = it.source) } ?: this
    HomeEvent.PaySourceClicked -> copy(payingSourcePickerOpen = true)
    is HomeEvent.PaySourceSelected -> copy(payingSource = event.source, payingSourcePickerOpen = false)
    HomeEvent.PayClosed -> if (payingSourcePickerOpen) copy(payingSourcePickerOpen = false) else copy(paying = null, payingSource = null)
    // Fase 1: bayar hanya menutup lembar; pencatatan pengeluaran di Fase 4.
    HomeEvent.PayConfirmed -> if (!canPay) this else copy(paying = null, payingSource = null)
    HomeEvent.PayTransferFirstClicked -> copy(paying = null, payingSource = null, payingSourcePickerOpen = false)
    HomeEvent.AssistantClicked, HomeEvent.BudgetClicked, HomeEvent.AddAssetClicked,
    is HomeEvent.AssetClicked, HomeEvent.ManageSubscriptionsClicked, HomeEvent.ReportClicked -> this
}
