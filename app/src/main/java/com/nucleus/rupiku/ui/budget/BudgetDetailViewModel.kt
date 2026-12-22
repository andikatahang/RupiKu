package com.nucleus.rupiku.ui.budget

import androidx.lifecycle.ViewModel
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.BudgetRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.common.launchSave
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.toUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import java.time.LocalDate

class BudgetDetailViewModel(
    private val budgetId: Long,
    private val budgets: BudgetRepository,
    private val transactions: TransactionRepository,
    private val assets: AssetRepository,
    private val categories: CategoryRepository,
    private val today: StateFlow<LocalDate>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(BudgetDetailUiState.LOADING)
    val uiState: StateFlow<BudgetDetailUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun onEvent(event: BudgetDetailEvent) {
        when (event) {
            BudgetDetailEvent.DeleteConfirmed -> delete()
            BudgetDetailEvent.RetryClicked -> load()
            else -> _uiState.update { it.reduce(event) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(loadStatus = DataLoadStatus.LOADING) }
        val data = combine(budgets.observeBudgets(), categories.custom, today) { list, custom, day ->
            Triple(list.firstOrNull { it.budget.id == budgetId }, custom, day)
        }.flatMapLatest { (row, custom, day) ->
            if (row == null) {
                val missing: (BudgetDetailUiState) -> BudgetDetailUiState = { it.copy(isMissing = true) }
                return@flatMapLatest flowOf(missing)
            }
            combine(
                transactions.observeRange(row.budget.startDate, row.budget.endDate),
                assets.observeAssets(),
            ) { history, assetList ->
                val apply: (BudgetDetailUiState) -> BudgetDetailUiState = { state ->
                    state.copy(
                        budget = row.toUi(custom, day),
                        assets = assetList.map { it.toUi() },
                        transactions = history
                            .filter { it.type == TransactionType.EXPENSE && it.category == row.budget.category }
                            .map { it.toUi(custom) },
                        loadStatus = DataLoadStatus.CONTENT,
                        isMissing = false,
                    )
                }
                apply
            }
        }
        loadJob = collectInto(
            data,
            onError = { _uiState.update { it.copy(loadStatus = DataLoadStatus.ERROR) } },
        ) { apply -> _uiState.update(apply) }
    }

    private fun delete() {
        _uiState.update { it.copy(confirmDelete = false) }
        if (_uiState.value.saveStatus != SaveMorphStatus.IDLE) return
        launchSave(
            errorMessage = { "Bajet belum terhapus. Coba lagi." },
            onStatus = { status, message ->
                // Tidak ada tombol morph yang perlu diselesaikan, jadi gagal langsung boleh dicoba lagi.
                val next = if (status == SaveMorphStatus.ERROR) SaveMorphStatus.IDLE else status
                _uiState.update { it.copy(saveStatus = next, message = message) }
            },
        ) { budgets.delete(budgetId) }
    }
}
