package com.nucleus.rupiku.ui.budget

import androidx.lifecycle.ViewModel
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.BudgetRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.model.toUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import java.time.LocalDate

class BudgetViewModel(
    private val budgets: BudgetRepository,
    private val assets: AssetRepository,
    private val categories: CategoryRepository,
    private val today: StateFlow<LocalDate>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(BudgetUiState.LOADING)
    val uiState: StateFlow<BudgetUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun onEvent(event: BudgetEvent) {
        when (event) {
            BudgetEvent.RetryClicked -> load()
            else -> _uiState.update { it.reduce(event) }
        }
    }

    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(loadStatus = DataLoadStatus.LOADING) }
        val data = combine(
            budgets.observeBudgets(),
            assets.observeAssets(),
            categories.custom,
            categories.order,
            today,
        ) { budgetList, assetList, custom, order, day ->
            val (finished, active) = budgetList.map { it.toUi(custom, day) }.partition { it.finished }
            val apply: (BudgetUiState) -> BudgetUiState = { state ->
                state.copy(
                    budgets = active,
                    finished = finished,
                    assets = assetList.map { it.toUi() },
                    categoryChoices = Category.forType(TransactionType.EXPENSE, custom, order),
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
}
