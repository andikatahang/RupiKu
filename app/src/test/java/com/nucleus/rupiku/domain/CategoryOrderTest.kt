package com.nucleus.rupiku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class CategoryOrderTest {
    private val nongkrong = Category.custom(1, "Nongkrong", Category.HIBURAN, TransactionType.EXPENSE)
    private val freelance = Category.custom(2, "Freelance", Category.GAJI, TransactionType.INCOME)

    @Test fun `orderable lists expense, income-only and custom once with both Lainnya last`() {
        val all = Category.orderable(listOf(nongkrong, freelance))
        assertEquals(24, all.size)
        assertEquals(all.size, all.map { it.key }.toSet().size)
        assertEquals(Category.MAKANAN, all.first())
        assertEquals(listOf(Category.LAINNYA, Category.PEMASUKAN_LAINNYA), all.takeLast(2))
        assertEquals(listOf(nongkrong, freelance), all.subList(20, 22))
    }

    @Test fun `empty order keeps the list untouched`() {
        val list = Category.forType(TransactionType.EXPENSE)
        assertSame(list, list.sortedByOrder(emptyList()))
    }

    @Test fun `saved order sorts categories and keeps locked ones last`() {
        val order = listOf("lainnya", "belanja", "gaji", "makanan")
        val expense = Category.forType(TransactionType.EXPENSE).sortedByOrder(order)
        assertEquals(listOf(Category.BELANJA, Category.MAKANAN), expense.take(2))
        assertEquals(Category.LAINNYA, expense.last())
        val income = Category.forType(TransactionType.INCOME).sortedByOrder(order)
        assertEquals(Category.GAJI, income.first())
        assertEquals(Category.PEMASUKAN_LAINNYA, income.last())
    }

    @Test fun `categories missing from the saved order go after ordered ones but before locked`() {
        val list = Category.forType(TransactionType.EXPENSE, listOf(nongkrong)).sortedByOrder(listOf("air"))
        assertEquals(Category.AIR, list.first())
        assertEquals(nongkrong, list[list.size - 2])
    }

    @Test fun `forType applies the order`() {
        assertEquals(Category.SEWA, Category.forType(TransactionType.EXPENSE, order = listOf("sewa")).first())
    }

    @Test fun `moved shifts an item and refuses locked positions`() {
        val all = Category.orderable(emptyList())
        val moved = all.moved(from = 4, to = 0)
        assertEquals(Category.BELANJA, moved.first())
        assertEquals(Category.MAKANAN, moved[1])
        assertSame(all, all.moved(from = 0, to = all.lastIndex))
        assertSame(all, all.moved(from = all.lastIndex, to = 0))
        assertSame(all, all.moved(from = 3, to = 3))
        assertSame(all, all.moved(from = -1, to = 2))
    }
}
