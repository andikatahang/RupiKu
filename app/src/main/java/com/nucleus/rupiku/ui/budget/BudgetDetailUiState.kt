package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.model.TransactionUi

data class BudgetDetailUiState(
    val budget: BudgetUi,
    val assets: List<AssetUi>,
    val transactions: List<TransactionUi>,
    val confirmDelete: Boolean = false,
)

sealed interface BudgetDetailEvent {
    data object Back : BudgetDetailEvent
    data object EditClicked : BudgetDetailEvent
    data object DeleteClicked : BudgetDetailEvent
    data object DeleteConfirmed : BudgetDetailEvent
    data object DeleteDismissed : BudgetDetailEvent
    data class TransactionClicked(val id: Long) : BudgetDetailEvent
}

fun BudgetDetailUiState.reduce(event: BudgetDetailEvent): BudgetDetailUiState = when (event) {
    BudgetDetailEvent.DeleteClicked -> copy(confirmDelete = true)
    BudgetDetailEvent.DeleteDismissed -> copy(confirmDelete = false)
    BudgetDetailEvent.Back, BudgetDetailEvent.EditClicked, BudgetDetailEvent.DeleteConfirmed,
    is BudgetDetailEvent.TransactionClicked -> this
}
