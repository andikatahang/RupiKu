package com.nucleus.rupiku.ui.home

import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.model.UserUi
import java.time.LocalDate

data class HomeUiState(
    val user: UserUi,
    val today: LocalDate,
    val assets: List<AssetUi>,
    val budgets: List<BudgetUi>,
    val bills: List<BillUi>,
) {
    val isEmpty: Boolean get() = assets.isEmpty()
    val totalAssets: Long get() = assets.sumOf { it.balance }
    val pocketCount: Int get() = assets.sumOf { it.pockets.size }
    val allowances: List<BudgetUi> get() = budgets.filter { it.dailyMode && !it.finished }
    val alerts: List<BudgetUi> get() = budgets.filter { it.status != BudgetStatus.SAFE && !it.finished }
    val dueBills: List<BillUi> get() = bills.filter { it.isDueSoon(today) }.sortedBy { it.nextDueDate }
}

/** Beranda tidak punya state UI lokal, jadi tidak ada reducer. */
sealed interface HomeEvent {
    data object AssistantClicked : HomeEvent
    data object BudgetClicked : HomeEvent
    data object AddAssetClicked : HomeEvent
    data class AssetClicked(val assetId: Long) : HomeEvent
    data object BillsClicked : HomeEvent
}
