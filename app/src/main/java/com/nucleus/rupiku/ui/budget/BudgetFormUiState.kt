package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.available
import java.math.BigDecimal
import java.time.LocalDate

enum class BudgetSheet { INPUT, SOURCE }

data class BudgetFormUiState(
    val today: LocalDate,
    val assets: List<AssetUi>,
    val editingId: Long? = null,
    val name: String = "",
    val category: Category? = null,
    val sheet: BudgetSheet? = null,
    val source: FundSource? = null,
    val limitType: LimitType = LimitType.RUPIAH,
    val rupiahInput: String = "",
    val valueInput: String = "",
    val period: BudgetPeriodType = BudgetPeriodType.MONTHLY,
    val repeat: Boolean = true,
    val dailyMode: Boolean = false,
    val categoryChoices: List<Category> = Category.forType(TransactionType.EXPENSE),
    /** Bajet yang sedang diubah, seperti tersimpan sebelum diubah. */
    val saved: BudgetEntity? = null,
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
    val saveStatus: SaveMorphStatus = SaveMorphStatus.IDLE,
    val message: String? = null,
) {
    val sourceBalance: Long? get() = source?.let { assets.available(it) }

    /** Batas dalam Rupiah; null jika isian belum valid (FR-013, FR-014). */
    val limitAmount: Long?
        get() = when (limitType) {
            LimitType.RUPIAH -> rupiahInput.filter(Char::isDigit).toLongOrNull()?.takeIf { it > 0 }
            LimitType.VALUE -> {
                val value = BudgetCalculator.parseValue(valueInput)
                val balance = sourceBalance
                keptLimit(value) ?: if (value == null || balance == null) null else BudgetCalculator.limitFromValue(value, balance).takeIf { it > 0 }
            }
        }

    /** Repository mempertahankan batas beku selama batas, sumber, dan periodenya tidak diubah. */
    private fun keptLimit(value: BigDecimal?): Long? = saved?.takeIf {
        !it.finished && it.limitType == LimitType.VALUE && value?.compareTo(it.limitValue) == 0 &&
            period == it.period && source?.assetId == it.sourceAssetId && source?.pocketId == it.sourcePocketId
    }?.limitAmount

    val remainingDays: Int get() = period.toPeriod().remainingDays(today)
    val dailyPreview: Long? get() = limitAmount?.let { BudgetCalculator.dailyAllowance(it, remainingDays) }
    val canSave: Boolean get() = name.isNotBlank() && category != null && limitAmount != null && (limitType == LimitType.RUPIAH || source != null)
}

sealed interface BudgetFormEvent {
    data object Back : BudgetFormEvent
    data class CategorySelected(val category: Category) : BudgetFormEvent
    data class NameChanged(val text: String) : BudgetFormEvent
    data object SourceFieldClicked : BudgetFormEvent
    data class SourceChosen(val source: FundSource?) : BudgetFormEvent
    data class LimitTypeSelected(val type: LimitType) : BudgetFormEvent
    data class RupiahChanged(val text: String) : BudgetFormEvent
    data class ValueChanged(val text: String) : BudgetFormEvent
    data class PeriodSelected(val period: BudgetPeriodType) : BudgetFormEvent
    data class RepeatToggled(val on: Boolean) : BudgetFormEvent
    data class DailyModeToggled(val on: Boolean) : BudgetFormEvent
    data object CloseSheet : BudgetFormEvent
    data object SaveClicked : BudgetFormEvent
    data object SaveSettled : BudgetFormEvent
    data object RetryClicked : BudgetFormEvent
    data object MessageShown : BudgetFormEvent
}

fun BudgetFormUiState.reduce(event: BudgetFormEvent): BudgetFormUiState = when (event) {
    // Satu kategori boleh memiliki beberapa bajet aktif; memilih kategori selalu membuka lembar input.
    is BudgetFormEvent.CategorySelected -> copy(category = event.category, sheet = BudgetSheet.INPUT)
    is BudgetFormEvent.NameChanged -> copy(name = event.text)
    BudgetFormEvent.SourceFieldClicked -> copy(sheet = BudgetSheet.SOURCE)
    is BudgetFormEvent.SourceChosen -> copy(
        source = event.source,
        limitType = if (event.source == null) LimitType.RUPIAH else limitType,
        sheet = BudgetSheet.INPUT,
    )
    is BudgetFormEvent.LimitTypeSelected -> if (event.type == LimitType.VALUE && source == null) this else copy(limitType = event.type)
    is BudgetFormEvent.RupiahChanged -> copy(rupiahInput = event.text.filter(Char::isDigit).take(KeypadExpression.MAX_DIGITS))
    is BudgetFormEvent.ValueChanged -> copy(valueInput = event.text.filter { it.isDigit() || it == ',' || it == '.' })
    is BudgetFormEvent.PeriodSelected -> copy(period = event.period)
    is BudgetFormEvent.RepeatToggled -> copy(repeat = event.on)
    is BudgetFormEvent.DailyModeToggled -> copy(dailyMode = event.on)
    BudgetFormEvent.CloseSheet -> copy(sheet = if (sheet == BudgetSheet.SOURCE) BudgetSheet.INPUT else null)
    BudgetFormEvent.SaveSettled -> copy(saveStatus = SaveMorphStatus.IDLE)
    BudgetFormEvent.MessageShown -> copy(message = null)
    BudgetFormEvent.Back, BudgetFormEvent.SaveClicked, BudgetFormEvent.RetryClicked -> this
}
