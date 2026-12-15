package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BudgetUi

data class BudgetUiState(
    val budgets: List<BudgetUi>,
    val finished: List<BudgetUi>,
    val assets: List<AssetUi>,
    val finishedOpen: Boolean = false,
) {
    val totalUsed: Long get() = budgets.sumOf { it.used }
    val totalLimit: Long get() = budgets.sumOf { it.limit }
    val totalRemaining: Long get() = totalLimit - totalUsed
    val usedPercent: Double get() = BudgetCalculator.usedPercent(totalUsed, totalLimit)
    val warningCount: Int get() = budgets.count { it.status != BudgetStatus.SAFE }
}

sealed interface BudgetEvent {
    data object AddClicked : BudgetEvent
    data class BudgetClicked(val id: Long) : BudgetEvent
    data object FinishedClicked : BudgetEvent
    data object FinishedClosed : BudgetEvent
}

fun BudgetUiState.reduce(event: BudgetEvent): BudgetUiState = when (event) {
    BudgetEvent.FinishedClicked -> copy(finishedOpen = true)
    BudgetEvent.FinishedClosed -> copy(finishedOpen = false)
    BudgetEvent.AddClicked, is BudgetEvent.BudgetClicked -> this
}
