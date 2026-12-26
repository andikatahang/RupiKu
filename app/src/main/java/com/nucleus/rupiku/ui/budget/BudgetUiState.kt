package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BudgetUi

data class BudgetUiState(
    val budgets: List<BudgetUi>,
    val finished: List<BudgetUi>,
    val assets: List<AssetUi>,
    val finishedOpen: Boolean = false,
    val categoryPickerOpen: Boolean = false,
    val categoryChoices: List<Category> = Category.forType(TransactionType.EXPENSE),
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
    /** Semua kategori kustom, untuk menolak nama yang sudah dipakai. */
    val customCategories: List<Category> = emptyList(),
    val newCategoryOpen: Boolean = false,
    val newCategoryName: String = "",
    val newCategoryIcon: Category? = null,
    /** Kategori yang baru dibuat; route membuka form bajetnya lalu mengirim CreatedCategoryOpened. */
    val createdCategory: Category? = null,
    val message: String? = null,
) {
    val totalUsed: Long get() = budgets.sumOf { it.used }
    val totalLimit: Long get() = budgets.sumOf { it.limit }
    val totalRemaining: Long get() = totalLimit - totalUsed
    val usedPercent: Double get() = BudgetCalculator.usedPercent(totalUsed, totalLimit)
    val warningCount: Int get() = budgets.count { it.status != BudgetStatus.SAFE }

    companion object {
        val LOADING = BudgetUiState(emptyList(), emptyList(), emptyList(), loadStatus = DataLoadStatus.LOADING)
    }
}

sealed interface BudgetEvent {
    data object AddClicked : BudgetEvent
    data class CategoryPicked(val category: Category) : BudgetEvent
    data object CategoryPickerClosed : BudgetEvent
    data class BudgetClicked(val id: Long) : BudgetEvent
    data object FinishedClicked : BudgetEvent
    data object FinishedClosed : BudgetEvent
    data object RetryClicked : BudgetEvent
    data object NewCategoryClicked : BudgetEvent
    data class NewCategoryNameChanged(val name: String) : BudgetEvent
    data class NewCategoryIconPicked(val icon: Category) : BudgetEvent
    data object NewCategoryConfirmed : BudgetEvent
    data object NewCategoryClosed : BudgetEvent
    data object CreatedCategoryOpened : BudgetEvent
    data object MessageShown : BudgetEvent
}

fun BudgetUiState.reduce(event: BudgetEvent): BudgetUiState = when (event) {
    BudgetEvent.AddClicked -> copy(categoryPickerOpen = true)
    BudgetEvent.CategoryPickerClosed, is BudgetEvent.CategoryPicked -> copy(categoryPickerOpen = false)
    BudgetEvent.FinishedClicked -> copy(finishedOpen = true)
    BudgetEvent.FinishedClosed -> copy(finishedOpen = false)
    BudgetEvent.NewCategoryClicked ->
        copy(categoryPickerOpen = false, newCategoryOpen = true, newCategoryName = "", newCategoryIcon = null)
    is BudgetEvent.NewCategoryNameChanged -> copy(newCategoryName = event.name.take(Category.MAX_CUSTOM_NAME))
    is BudgetEvent.NewCategoryIconPicked -> copy(newCategoryIcon = event.icon)
    BudgetEvent.NewCategoryClosed -> copy(newCategoryOpen = false)
    BudgetEvent.CreatedCategoryOpened -> copy(createdCategory = null)
    BudgetEvent.MessageShown -> copy(message = null)
    is BudgetEvent.BudgetClicked, BudgetEvent.RetryClicked, BudgetEvent.NewCategoryConfirmed -> this
}
