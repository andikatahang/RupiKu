package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test fun `rupiah limit computes daily preview from remaining period days`() {
        val s = belanja.reduce(BudgetFormEvent.RupiahChanged("180.000"))
        assertEquals(180_000L, s.limitAmount)
        assertTrue(s.canSave)
        assertEquals(10_000L, s.dailyPreview)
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
