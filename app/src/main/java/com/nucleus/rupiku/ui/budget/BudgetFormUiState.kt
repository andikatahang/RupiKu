package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetUi
import java.time.LocalDate

enum class BudgetSheet { INPUT }

data class BudgetFormUiState(
    val today: LocalDate,
    val assets: List<AssetUi> = emptyList(),
    val editingId: Long? = null,
    val name: String = "",
    val category: Category? = null,
    val sheet: BudgetSheet? = null,
    val rupiahInput: String = "",
    val period: BudgetPeriodType = BudgetPeriodType.MONTHLY,
    val dailyMode: Boolean = false,
    val categoryChoices: List<Category> = Category.forType(TransactionType.EXPENSE),
    /** Bajet yang sedang diubah, seperti tersimpan sebelum diubah. */
    val saved: BudgetEntity? = null,
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
    val saveStatus: SaveMorphStatus = SaveMorphStatus.IDLE,
    val message: String? = null,
) {
    /** Batas dalam Rupiah; null jika isian belum valid. */
    val limitAmount: Long?
        get() = rupiahInput.filter(Char::isDigit).toLongOrNull()?.takeIf { it > 0 }

    val remainingDays: Int get() = period.toPeriod().remainingDays(today)
    val dailyPreview: Long? get() = limitAmount?.let { BudgetCalculator.dailyAllowance(it, remainingDays) }
    val canSave: Boolean get() = name.isNotBlank() && category != null && limitAmount != null
}

sealed interface BudgetFormEvent {
    data object Back : BudgetFormEvent
    data class CategorySelected(val category: Category) : BudgetFormEvent
    data class NameChanged(val text: String) : BudgetFormEvent
    data class RupiahChanged(val text: String) : BudgetFormEvent
    data class PeriodSelected(val period: BudgetPeriodType) : BudgetFormEvent
    data class DailyModeToggled(val on: Boolean) : BudgetFormEvent
    data object CloseSheet : BudgetFormEvent
    data object SaveClicked : BudgetFormEvent
    data object SaveSettled : BudgetFormEvent
    data object RetryClicked : BudgetFormEvent
    data object MessageShown : BudgetFormEvent
}

fun BudgetFormUiState.reduce(event: BudgetFormEvent): BudgetFormUiState = when (event) {
    is BudgetFormEvent.CategorySelected -> copy(category = event.category, sheet = BudgetSheet.INPUT)
    is BudgetFormEvent.NameChanged -> copy(name = event.text)
    is BudgetFormEvent.RupiahChanged -> copy(rupiahInput = event.text.filter(Char::isDigit).take(KeypadExpression.MAX_DIGITS))
    is BudgetFormEvent.PeriodSelected -> copy(period = event.period)
    is BudgetFormEvent.DailyModeToggled -> copy(dailyMode = event.on)
    BudgetFormEvent.CloseSheet -> copy(sheet = null)
    BudgetFormEvent.SaveSettled -> copy(saveStatus = SaveMorphStatus.IDLE)
    BudgetFormEvent.MessageShown -> copy(message = null)
    BudgetFormEvent.Back, BudgetFormEvent.SaveClicked, BudgetFormEvent.RetryClicked -> this
}
