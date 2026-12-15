package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetFormReducerTest {
    private val base = BudgetFormUiState(
        today = SampleData.today,
        assets = SampleData.assets,
    )
    private val belanja = base
        .reduce(BudgetFormEvent.CategorySelected(Category.BELANJA))
        .reduce(BudgetFormEvent.NameChanged("Belanja bulanan"))

    @Test fun `picking any category opens the input sheet even if category already has budgets`() {
        val makanan = base.reduce(BudgetFormEvent.CategorySelected(Category.MAKANAN))
        assertEquals(Category.MAKANAN, makanan.category)
        assertEquals(BudgetSheet.INPUT, makanan.sheet)
    }

    @Test fun `saving requires a non-blank budget name`() {
        val unnamed = base
            .reduce(BudgetFormEvent.CategorySelected(Category.MAKANAN))
            .reduce(BudgetFormEvent.RupiahChanged("250.000"))
        assertFalse(unnamed.canSave)
        assertTrue(unnamed.reduce(BudgetFormEvent.NameChanged("Makan enak")).canSave)
    }

    @Test fun `value limit is unavailable without a source`() {
        assertEquals(LimitType.RUPIAH, belanja.reduce(BudgetFormEvent.LimitTypeSelected(LimitType.VALUE)).limitType)
    }

    @Test fun `value limit is computed from source balance`() {
        val s = belanja.reduce(BudgetFormEvent.SourceChosen(SampleData.bcaUtama))
            .reduce(BudgetFormEvent.LimitTypeSelected(LimitType.VALUE))
            .reduce(BudgetFormEvent.ValueChanged("0,10"))
        assertEquals(197_500L, s.limitAmount)
        assertTrue(s.canSave)
        assertEquals(10_972L, s.dailyPreview)
    }

    @Test fun `removing the source switches back to rupiah`() {
        val s = belanja.reduce(BudgetFormEvent.SourceChosen(SampleData.bcaUtama))
            .reduce(BudgetFormEvent.LimitTypeSelected(LimitType.VALUE))
            .reduce(BudgetFormEvent.SourceChosen(null))
        assertNull(s.source)
        assertEquals(LimitType.RUPIAH, s.limitType)
    }

    @Test fun `rupiah limit must be above zero`() {
        assertFalse(belanja.reduce(BudgetFormEvent.RupiahChanged("0")).canSave)
        assertTrue(belanja.reduce(BudgetFormEvent.RupiahChanged("200.000")).canSave)
    }

    @Test fun `rupiah input is capped to KeypadExpression MAX_DIGITS`() {
        val s = belanja.reduce(BudgetFormEvent.RupiahChanged("12345678901234567890"))
        assertEquals(KeypadExpression.MAX_DIGITS, s.rupiahInput.length)
        assertEquals("123456789012", s.rupiahInput)
        assertEquals(123_456_789_012L, s.limitAmount)
    }
}
