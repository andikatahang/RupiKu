package com.nucleus.rupiku.ui.home

import androidx.lifecycle.ViewModel
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.AuthRepository
import com.nucleus.rupiku.data.repository.BudgetRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.SubscriptionRepository
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.common.launchSave
import com.nucleus.rupiku.ui.common.saveErrorMessage
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.ReportRange
import com.nucleus.rupiku.ui.model.expenseReport
import com.nucleus.rupiku.ui.model.incomeReport
import com.nucleus.rupiku.ui.model.toUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    auth: AuthRepository,
    private val assets: AssetRepository,
    private val budgets: BudgetRepository,
    private val subscriptions: SubscriptionRepository,
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val today: StateFlow<LocalDate>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        HomeUiState(
            user = auth.currentUser.toUi(),
            today = today.value,
            assets = emptyList(),
            budgets = emptyList(),
            bills = emptyList(),
            loadStatus = DataLoadStatus.LOADING,
        ),
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.PayConfirmed -> pay()
            HomeEvent.RetryClicked -> load()
            else -> _uiState.update { it.reduce(event) }
        }
    }

    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(loadStatus = DataLoadStatus.LOADING) }
        // Tagihan dan transaksi (bulan ini + pembanding) diamati ulang saat bulan berganti.
        val monthly = today.map { YearMonth.from(it) }.distinctUntilChanged().flatMapLatest { month ->
            combine(
                subscriptions.observeUnpaid(month.atEndOfMonth()),
                transactions.observeRange(month.minusMonths(1).atDay(1), month.atEndOfMonth()),
            ) { bills, history -> bills to history }
        }
        val stored = combine(assets.observeAssets(), budgets.observeBudgets(), categories.custom) { assetList, budgetList, custom ->
            Triple(assetList, budgetList, custom)
        }
        val data = combine(stored, monthly, today) { (assetList, budgetList, custom), (bills, history), day ->
            val assetUi = assetList.map { it.toUi() }
            val transactionUi = history.map { it.toUi(custom) }
            val month = YearMonth.from(day)
            // Hanya field data yang diganti; lembar bayar yang terbuka tetap.
            val apply: (HomeUiState) -> HomeUiState = { state ->
                state.copy(
                    today = day,
                    assets = assetUi,
                    budgets = budgetList.filterNot { it.budget.finished }.map { it.toUi(custom, day) },
                    bills = bills.map { it.toUi(custom) },
                    monthlyReport = expenseReport(transactionUi, ReportRange.MONTHLY, month, day),
                    monthlyIncome = incomeReport(transactionUi, assetUi, ReportRange.MONTHLY, month, day),
                    loadStatus = DataLoadStatus.CONTENT,
                )
            }
            apply
        }
        loadJob = collectInto(
            data,
            onError = { _uiState.update { it.copy(loadStatus = DataLoadStatus.ERROR) } },
        ) { apply -> _uiState.update(apply) }
    }

    private fun pay() {
        val state = _uiState.value
        if (state.saveStatus != SaveMorphStatus.IDLE || !state.canPay) return
        val bill = state.paying ?: return
        val source = state.payingSource ?: return
        launchSave(
            errorMessage = { saveErrorMessage(it, _uiState.value.assets, "Tagihan belum terbayar. Coba lagi.") },
            onStatus = { status, message -> _uiState.update { it.copy(saveStatus = status, message = message) } },
        ) {
            subscriptions.pay(bill.id, source, today.value)
        }
    }
}
