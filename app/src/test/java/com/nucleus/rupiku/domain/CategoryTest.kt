package com.nucleus.rupiku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
