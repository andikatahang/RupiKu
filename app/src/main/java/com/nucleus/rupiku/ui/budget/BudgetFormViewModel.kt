package com.nucleus.rupiku.ui.budget

import androidx.lifecycle.ViewModel
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.BudgetInput
import com.nucleus.rupiku.data.repository.BudgetRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.common.launchSave
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.toUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import java.math.BigDecimal
import java.time.LocalDate

class BudgetFormViewModel(
    private val budgetId: Long?,
    private val initialCategory: String?,
    private val budgets: BudgetRepository,
    private val assets: AssetRepository,
    private val categories: CategoryRepository,
    private val today: StateFlow<LocalDate>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        BudgetFormUiState(today.value, emptyList(), editingId = budgetId, loadStatus = DataLoadStatus.LOADING),
    )
    val uiState: StateFlow<BudgetFormUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    /** Isian hanya diisi sekali; data berikutnya tidak boleh menimpa ketikan pengguna. */
    private var filled = false

    init {
        load()
    }

    fun onEvent(event: BudgetFormEvent) {
        when (event) {
            BudgetFormEvent.SaveClicked -> save()
            BudgetFormEvent.RetryClicked -> load()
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
            val choices = Category.forType(TransactionType.EXPENSE, custom, order)
            val old = budgetList.firstOrNull { it.budget.id == budgetId }?.budget
            val apply: (BudgetFormUiState) -> BudgetFormUiState = { state ->
                val fresh = state.copy(today = day, assets = assetList.map { it.toUi() }, categoryChoices = choices)
                when {
                    filled -> fresh.copy(loadStatus = DataLoadStatus.CONTENT)
                    budgetId == null -> {
                        val initial = choices.firstOrNull { it.key == initialCategory }
                        fresh.copy(
                            category = initial,
                            sheet = initial?.let { BudgetSheet.INPUT },
                            loadStatus = DataLoadStatus.CONTENT,
                        )
                    }
                    old == null -> fresh.copy(loadStatus = DataLoadStatus.ERROR)
                    else -> fresh.filledWith(old, Category.fromKey(old.category, custom) ?: Category.LAINNYA)
                }
            }
            apply
        }
        loadJob = collectInto(
            data,
            onError = { _uiState.update { it.copy(loadStatus = DataLoadStatus.ERROR) } },
        ) { apply ->
            _uiState.update(apply)
            if (_uiState.value.loadStatus == DataLoadStatus.CONTENT) filled = true
        }
    }

    private fun BudgetFormUiState.filledWith(old: BudgetEntity, category: Category) = copy(
        saved = old,
        name = old.name,
        category = category,
        sheet = BudgetSheet.INPUT,
        source = old.sourceAssetId?.let { FundSource(it, old.sourcePocketId) },
        limitType = old.limitType,
        rupiahInput = if (old.limitType == LimitType.RUPIAH) old.limitValue.toLong().toString() else "",
        valueInput = if (old.limitType == LimitType.VALUE) old.limitValue.toPlainString().replace('.', ',') else "",
        period = old.period,
        repeat = old.repeat,
        dailyMode = old.dailyMode,
        loadStatus = DataLoadStatus.CONTENT,
    )

    private fun save() {
        val state = _uiState.value
        val category = state.category ?: return
        if (state.saveStatus != SaveMorphStatus.IDLE || !state.canSave) return
        launchSave(
            errorMessage = { "Bajet belum tersimpan. Coba lagi." },
            onStatus = { status, message -> _uiState.update { it.copy(saveStatus = status, message = message) } },
        ) {
            val input = BudgetInput(
                name = state.name.trim(),
                category = category.key,
                source = state.source,
                limitType = state.limitType,
                limitValue = when (state.limitType) {
                    LimitType.RUPIAH -> BigDecimal(state.rupiahInput)
                    LimitType.VALUE -> checkNotNull(BudgetCalculator.parseValue(state.valueInput))
                },
                period = state.period,
                repeat = state.repeat,
                dailyMode = state.dailyMode,
            )
            if (budgetId == null) budgets.add(input, today.value) else budgets.update(budgetId, input, today.value)
        }
    }
}
