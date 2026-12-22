package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.model.TransactionUi
import java.time.LocalDate

data class BudgetDetailUiState(
    val budget: BudgetUi,
    val assets: List<AssetUi>,
    val transactions: List<TransactionUi>,
    val confirmDelete: Boolean = false,
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
    val saveStatus: SaveMorphStatus = SaveMorphStatus.IDLE,
    val message: String? = null,
    /** Bajet tidak ada atau baru dihapus; route menutup layar. */
    val isMissing: Boolean = false,
) {
    companion object {
        val LOADING = BudgetDetailUiState(
            budget = BudgetUi(
                id = 0, name = "", category = Category.LAINNYA, used = 0, limit = 0,
                period = BudgetPeriodType.MONTHLY, repeat = false, start = LocalDate.ofEpochDay(0), end = LocalDate.ofEpochDay(0),
                source = null, dailyMode = false, dailyAllowance = 0, daysLeft = 0, percent = 0.0,
                status = BudgetStatus.SAFE,
            ),
            assets = emptyList(),
            transactions = emptyList(),
            loadStatus = DataLoadStatus.LOADING,
        )
    }
}

sealed interface BudgetDetailEvent {
    data object Back : BudgetDetailEvent
    data object EditClicked : BudgetDetailEvent
    data object DeleteClicked : BudgetDetailEvent
    data object DeleteConfirmed : BudgetDetailEvent
    data object DeleteDismissed : BudgetDetailEvent
    data class TransactionClicked(val id: Long) : BudgetDetailEvent
    data object RetryClicked : BudgetDetailEvent
    data object MessageShown : BudgetDetailEvent
}

fun BudgetDetailUiState.reduce(event: BudgetDetailEvent): BudgetDetailUiState = when (event) {
    BudgetDetailEvent.DeleteClicked -> copy(confirmDelete = true)
    BudgetDetailEvent.DeleteDismissed -> copy(confirmDelete = false)
    BudgetDetailEvent.MessageShown -> copy(message = null)
    BudgetDetailEvent.Back, BudgetDetailEvent.EditClicked, BudgetDetailEvent.DeleteConfirmed, BudgetDetailEvent.RetryClicked,
    is BudgetDetailEvent.TransactionClicked -> this
}
