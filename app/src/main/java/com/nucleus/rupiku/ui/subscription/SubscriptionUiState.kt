package com.nucleus.rupiku.ui.subscription

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.FundSource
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
}

fun SubscriptionUiState.reduce(event: SubscriptionEvent): SubscriptionUiState {
    val current = form
    return when (event) {
        SubscriptionEvent.AddClicked -> copy(form = SubscriptionForm(dueDate = today))
        SubscriptionEvent.Back -> if (current != null) copy(form = null) else this
        // Fase 1: simpan menutup alur; penyimpanan di Fase 4.
        SubscriptionEvent.SaveClicked -> if (current?.canSave == true) copy(form = null) else this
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
    SubscriptionEvent.Back, SubscriptionEvent.AddClicked, SubscriptionEvent.SaveClicked -> this
}
