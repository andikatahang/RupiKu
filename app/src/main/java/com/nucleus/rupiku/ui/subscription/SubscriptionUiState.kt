package com.nucleus.rupiku.ui.subscription

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import java.time.LocalDate

enum class SubSheet { DETAILS, SOURCE }

data class SubscriptionForm(
    val dueDate: LocalDate,
    val category: Category? = null,
    val sheet: SubSheet? = null,
    val name: String = "",
    val amount: KeypadExpression = KeypadExpression(),
    val period: BillingPeriod = BillingPeriod.MONTHLY,
    val source: FundSource? = null,
    val datePickerOpen: Boolean = false,
) {
    val amountValue: Long get() = amount.value ?: 0L
    val canContinue: Boolean get() = category != null && name.isNotBlank() && amountValue > 0
    val canSave: Boolean get() = canContinue && source != null
}

data class SubscriptionUiState(
    val today: LocalDate,
    val bills: List<BillUi>,
    val assets: List<AssetUi>,
    /** Alur tambah langganan; null berarti layar daftar. */
    val form: SubscriptionForm? = null,
    val categoryChoices: List<Category> = Category.forType(TransactionType.EXPENSE),
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
    val saveStatus: SaveMorphStatus = SaveMorphStatus.IDLE,
    val message: String? = null,
) {
    private val endOfMonth: LocalDate get() = today.withDayOfMonth(today.lengthOfMonth())

    /** Tagihan bulan ini: yang belum dibayar ditambah langganan bulanan yang sudah lunas. */
    val monthTotal: Long get() = bills.filter { it.isUnpaid(today) || it.period == BillingPeriod.MONTHLY }.sumOf { it.amount }
    val unpaidTotal: Long get() = bills.filter { it.isUnpaid(today) }.sumOf { it.amount }
    val sortedBills: List<BillUi> get() = bills.sortedWith(compareBy({ it.nextDueDate.isAfter(endOfMonth) }, { it.nextDueDate }))
}

sealed interface SubscriptionEvent {
    data object Back : SubscriptionEvent
    data object AddClicked : SubscriptionEvent
    data class CategorySelected(val category: Category) : SubscriptionEvent
    data class NameChanged(val name: String) : SubscriptionEvent
    data class KeypadPressed(val key: KeypadKey) : SubscriptionEvent
    data class PeriodSelected(val period: BillingPeriod) : SubscriptionEvent
    data object DueDateClicked : SubscriptionEvent
    data class DueDatePicked(val date: LocalDate) : SubscriptionEvent
    data object DueDateDismissed : SubscriptionEvent
    data object DetailsDone : SubscriptionEvent
    data class SourceSelected(val source: FundSource) : SubscriptionEvent
    data object CloseSheet : SubscriptionEvent
    data object SaveClicked : SubscriptionEvent
    data object SaveSettled : SubscriptionEvent
    data object RetryClicked : SubscriptionEvent
}

fun SubscriptionUiState.reduce(event: SubscriptionEvent): SubscriptionUiState {
    val current = form
    return when (event) {
        SubscriptionEvent.AddClicked -> copy(form = SubscriptionForm(dueDate = today))
        // Selama menyimpan alur tidak bisa ditinggalkan.
        SubscriptionEvent.Back -> if (current != null && saveStatus == SaveMorphStatus.IDLE) copy(form = null, message = null) else this
        // Sukses: lembar sudah turun, jadi alurnya ditutup. Gagal: lembar tetap terbuka.
        SubscriptionEvent.SaveSettled -> copy(
            form = if (saveStatus == SaveMorphStatus.SUCCESS) null else current,
            saveStatus = SaveMorphStatus.IDLE,
        )
        SubscriptionEvent.CloseSheet -> copy(form = current?.reduce(event), saveStatus = SaveMorphStatus.IDLE, message = null)
        else -> if (current == null) this else copy(form = current.reduce(event))
    }
}

private fun SubscriptionForm.reduce(event: SubscriptionEvent): SubscriptionForm = when (event) {
    is SubscriptionEvent.CategorySelected -> copy(category = event.category, sheet = SubSheet.DETAILS)
    is SubscriptionEvent.NameChanged -> copy(name = event.name)
    is SubscriptionEvent.KeypadPressed -> copy(amount = amount.press(event.key))
    is SubscriptionEvent.PeriodSelected -> copy(period = event.period)
    SubscriptionEvent.DueDateClicked -> copy(datePickerOpen = true)
    is SubscriptionEvent.DueDatePicked -> copy(dueDate = event.date, datePickerOpen = false)
    SubscriptionEvent.DueDateDismissed -> copy(datePickerOpen = false)
    SubscriptionEvent.DetailsDone -> if (canContinue) copy(sheet = SubSheet.SOURCE) else this
    is SubscriptionEvent.SourceSelected -> copy(source = event.source)
    SubscriptionEvent.CloseSheet -> copy(sheet = if (sheet == SubSheet.SOURCE) SubSheet.DETAILS else null)
    SubscriptionEvent.Back, SubscriptionEvent.AddClicked, SubscriptionEvent.SaveClicked,
    SubscriptionEvent.SaveSettled, SubscriptionEvent.RetryClicked,
    -> this
}
