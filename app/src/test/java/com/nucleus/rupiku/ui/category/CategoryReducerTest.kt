package com.nucleus.rupiku.ui.category

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryReducerTest {
    private val nongkrong = Category.custom(1, "Nongkrong", Category.HIBURAN, TransactionType.EXPENSE)
    private val base = CategoryUiState(items = Category.orderable(listOf(nongkrong)), usage = mapOf("makanan" to 405_000L))

    @Test fun `moving a card reorders the grid`() {
        val s = base.reduce(CategoryEvent.Moved(from = 4, to = 0))
        assertEquals(Category.BELANJA, s.items.first())
    }

    @Test fun `locked categories cannot move`() {
        assertEquals(base, base.reduce(CategoryEvent.Moved(from = base.items.lastIndex, to = 0)))
        assertTrue(base.isLocked(Category.LAINNYA))
        assertFalse(base.isLocked(nongkrong))
    }

    @Test fun `reset restores default order and keeps custom categories`() {
        val s = base.reduce(CategoryEvent.Moved(4, 0)).reduce(CategoryEvent.Reset)
        assertEquals(Category.orderable(listOf(nongkrong)), s.items)
    }

    @Test fun `usage shows the amount spent this month`() {
        assertEquals(405_000L, base.amountOf(Category.MAKANAN))
        assertEquals(0L, base.amountOf(Category.AIR))
    }
}
