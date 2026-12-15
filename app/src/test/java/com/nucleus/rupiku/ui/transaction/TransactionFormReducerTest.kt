package com.nucleus.rupiku.ui.transaction

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.model.FundSource
import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionFormReducerTest {
    private val base = TransactionFormUiState(
        date = SampleData.today, assets = SampleData.assets,
        budgetSources = mapOf(Category.MAKANAN to SampleData.bcaUtama),
    )

    private fun TransactionFormUiState.type(vararg digits: Int) =
        digits.fold(this) { s, d -> s.reduce(TransactionFormEvent.KeypadPressed(KeypadKey.Digit(d))) }

    @Test fun `category opens amount sheet and preselects budget source`() {
        val s = base.reduce(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        assertEquals(TxSheet.AMOUNT, s.sheet)
        assertEquals(SampleData.bcaUtama, s.source)
    }

    @Test fun `category without budget source leaves source empty`() {
        assertNull(base.reduce(TransactionFormEvent.CategorySelected(Category.BELANJA)).source)
    }

    @Test fun `amount done needs a positive amount`() {
        val s = base.reduce(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        assertEquals(TxSheet.AMOUNT, s.reduce(TransactionFormEvent.AmountDone).sheet)
        assertEquals(TxSheet.SOURCE, s.type(5).reduce(TransactionFormEvent.AmountDone).sheet)
    }

    @Test fun `insufficient source cannot be saved`() {
        val s = base.reduce(TransactionFormEvent.CategorySelected(Category.BELANJA))
            .type(1, 5, 0, 0, 0, 0).reduce(TransactionFormEvent.SourceSelected(FundSource(2, 21)))
        assertFalse(s.isSourceSufficient)
        assertFalse(s.canSave)
    }

    @Test fun `income starts on amount and closing source returns to amount`() {
        val s = base.reduce(TransactionFormEvent.TypeSelected(TransactionType.INCOME))
        assertNull(s.sheet)
        val src = s.type(1).reduce(TransactionFormEvent.AmountDone)
        assertEquals(TxSheet.SOURCE, src.sheet)
        assertNull(src.reduce(TransactionFormEvent.CloseSheet).sheet)
    }

    @Test fun `transfer first switches to transfer keeping amount and target`() {
        val s = base.reduce(TransactionFormEvent.CategorySelected(Category.BELANJA)).type(9)
            .reduce(TransactionFormEvent.SourceSelected(FundSource(2, 21)))
            .reduce(TransactionFormEvent.TransferFirstClicked)
        assertEquals(TransactionType.TRANSFER, s.type)
        assertEquals(FundSource(2, 21), s.target)
        assertEquals(9L, s.amountValue)
        assertNull(s.sheet)
    }

    @Test fun `transfer needs different source and target`() {
        val s = base.reduce(TransactionFormEvent.TypeSelected(TransactionType.TRANSFER)).type(5)
            .reduce(TransactionFormEvent.SourceSelected(SampleData.bcaUtama))
            .reduce(TransactionFormEvent.TargetSelected(SampleData.bcaUtama))
        assertFalse(s.canSave)
        assertTrue(s.reduce(TransactionFormEvent.TargetSelected(SampleData.gopayUtama)).canSave)
    }

    @Test fun `editing keeps selected source when changing category and closes sheet`() {
        val editing = base.copy(
            editingId = 3L,
            category = Category.TRANSPORTASI,
            amount = KeypadExpression.of(150_000),
            source = SampleData.bcaUtama,
            sheet = TxSheet.CATEGORY,
        )
        val updated = editing.reduce(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        assertEquals(Category.MAKANAN, updated.category)
        assertEquals(SampleData.bcaUtama, updated.source)
        assertNull(updated.sheet)
    }

    @Test fun `date picker open pick and dismiss`() {
        val opened = base.reduce(TransactionFormEvent.DateClicked)
        assertTrue(opened.datePickerOpen)
        val newDate = SampleData.today.minusDays(3)
        val picked = opened.reduce(TransactionFormEvent.DatePicked(newDate))
        assertFalse(picked.datePickerOpen)
        assertEquals(newDate, picked.date)
        assertFalse(opened.reduce(TransactionFormEvent.DateDismissed).datePickerOpen)
    }
}
