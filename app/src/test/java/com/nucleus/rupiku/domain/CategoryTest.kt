package com.nucleus.rupiku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryTest {
    @Test fun `has seventeen expense categories ordered by frequency with Lainnya last`() {
        assertEquals(17, Category.expenseEntries.size)
        assertEquals(Category.MAKANAN, Category.expenseEntries.first())
        assertEquals(Category.TRANSFER, Category.expenseEntries[3])
        assertEquals(Category.LAINNYA, Category.expenseEntries.last())
    }

    @Test fun `has six income categories in expected order`() {
        assertEquals(
            listOf(
                Category.GAJI,
                Category.TRANSFER,
                Category.INVESTASI,
                Category.BUNGA,
                Category.CASHBACK,
                Category.PEMASUKAN_LAINNYA,
            ),
            Category.incomeEntries,
        )
        assertEquals(Category.expenseEntries, Category.forType(TransactionType.EXPENSE))
        assertEquals(Category.incomeEntries, Category.forType(TransactionType.INCOME))
        assertEquals(emptyList<Category>(), Category.forType(TransactionType.TRANSFER))
    }

    @Test fun `fromKey finds category by key and returns null for unknown`() {
        assertEquals(Category.PULSA_INTERNET, Category.fromKey("pulsa_internet"))
        assertEquals(Category.TRANSFER, Category.fromKey("transfer"))
        assertEquals(Category.GAJI, Category.fromKey("gaji"))
        assertEquals(Category.PEMASUKAN_LAINNYA, Category.fromKey("pemasukan_lainnya"))
        assertNull(Category.fromKey("laundry"))
    }

    @Test fun `keys are unique`() {
        assertEquals(Category.entries.size, Category.entries.map { it.key }.toSet().size)
        assertEquals(22, Category.entries.size)
    }

    private val nongkrong = Category.custom(id = 1, label = "Nongkrong", icon = Category.HIBURAN, type = TransactionType.EXPENSE)

    @Test fun `custom category borrows a built-in icon and is expense only`() {
        assertEquals("custom_1", nongkrong.key)
        assertEquals(Category.HIBURAN.iconRes, nongkrong.iconRes)
        assertTrue(nongkrong.isCustom)
        assertTrue(nongkrong.forExpense)
        assertFalse(nongkrong.forIncome)
        assertFalse(Category.MAKANAN.isCustom)
    }

    @Test fun `forType puts custom categories of that type before the last built-in`() {
        val gajian = Category.custom(2, "Freelance", Category.GAJI, TransactionType.INCOME)
        val expense = Category.forType(TransactionType.EXPENSE, listOf(nongkrong, gajian))
        assertEquals(18, expense.size)
        assertEquals(nongkrong, expense[16])
        assertEquals(Category.LAINNYA, expense.last())
        val income = Category.forType(TransactionType.INCOME, listOf(nongkrong, gajian))
        assertEquals(gajian, income[5])
        assertEquals(Category.PEMASUKAN_LAINNYA, income.last())
        assertEquals(emptyList<Category>(), Category.forType(TransactionType.TRANSFER, listOf(nongkrong)))
    }

    @Test fun `icon choices are the 22 built-in icons`() {
        assertEquals(22, Category.iconChoices.map { it.iconRes }.toSet().size)
    }

    @Test fun `custom name must be filled, at most 20 chars and not taken`() {
        val existing = Category.forType(TransactionType.EXPENSE, listOf(nongkrong))
        assertEquals(CustomCategoryNameError.EMPTY, Category.validateCustomName("   ", existing))
        assertEquals(CustomCategoryNameError.TOO_LONG, Category.validateCustomName("a".repeat(21), existing))
        assertEquals(CustomCategoryNameError.TAKEN, Category.validateCustomName(" makanan ", existing))
        assertEquals(CustomCategoryNameError.TAKEN, Category.validateCustomName("NONGKRONG", existing))
        assertNull(Category.validateCustomName("Kos", existing))
    }

    @Test fun `fromKey also finds custom categories`() {
        assertEquals(nongkrong, Category.fromKey("custom_1", listOf(nongkrong)))
    }
}
