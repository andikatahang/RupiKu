package com.nucleus.rupiku.ui.subscription

import androidx.lifecycle.ViewModel
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.SubscriptionRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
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
import java.time.LocalDate

class SubscriptionViewModel(
    private val subscriptions: SubscriptionRepository,
    private val assets: AssetRepository,
    private val categories: CategoryRepository,
    private val today: StateFlow<LocalDate>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SubscriptionUiState(today.value, bills = emptyList(), assets = emptyList(), loadStatus = DataLoadStatus.LOADING),
    )
    val uiState: StateFlow<SubscriptionUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun onEvent(event: SubscriptionEvent) {
        when (event) {
            SubscriptionEvent.SaveClicked -> save()
            SubscriptionEvent.RetryClicked -> load()
            else -> _uiState.update { it.reduce(event) }
        }
    }

    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(loadStatus = DataLoadStatus.LOADING) }
        val data = combine(
            subscriptions.observeAll(),
            assets.observeAssets(),
            categories.custom,
            categories.order,
            today,
        ) { bills, assetList, custom, order, day ->
            // Hanya field data yang diganti; isian form tetap.
            val apply: (SubscriptionUiState) -> SubscriptionUiState = { state ->
                state.copy(
                    today = day,
                    bills = bills.map { it.toUi(custom) },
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

    private fun save() {
        val state = _uiState.value
        if (state.saveStatus != SaveMorphStatus.IDLE) return
        val form = state.form?.takeIf { it.canSave } ?: return
        val category = form.category ?: return
        val source = form.source ?: return
        launchSave(
            errorMessage = { "Langganan belum tersimpan. Coba lagi." },
            onStatus = { status, message -> _uiState.update { it.copy(saveStatus = status, message = message) } },
        ) {
            subscriptions.add(form.name, form.amountValue, form.period, form.dueDate, category.key, source)
        }
    }
}
