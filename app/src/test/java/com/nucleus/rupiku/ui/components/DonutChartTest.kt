package com.nucleus.rupiku.ui.components

import androidx.compose.ui.graphics.Color
import com.nucleus.rupiku.domain.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DonutChartTest {
    private data class Slice(override val key: String, override val amount: Long, override val percent: Int = amount.toInt()) : DonutSlice {
        override val label = key
        override val color = Color.Red
        override val icon = DonutIcon.OfCategory(Category.LAINNYA)
    }

    private fun slices(vararg percents: Int) = percents.mapIndexed { i, p -> Slice("$i", p.toLong()) }

    private fun List<Slice>.grouped() = groupSmallSlices { rest, amount, percent -> Slice("lain-${rest.size}", amount, percent) }

    @Test fun `few or large slices are not grouped`() {
        listOf(slices(98, 1, 1), slices(40, 30, 20, 10), slices(30, 25, 20, 15, 10)).forEach { assertEquals(it, it.grouped()) }
    }

    @Test fun `small slices merge into one that completes the total`() {
        val grouped = slices(40, 30, 14, 6, 5, 5).grouped()
        assertEquals(listOf("0", "1", "2", "lain-3"), grouped.map { it.key })
        assertEquals(16L, grouped.last().amount)
        assertEquals(100, grouped.sumOf { it.percent })
        assertEquals(5, slices(20, 20, 20, 20, 10, 10).grouped().size)
    }

    @Test fun `arcs start at the top and taps find their slice`() {
        val geometry = DonutGeometry(slices(50, 25, 25))
        assertEquals(listOf(0f, 135f, 225f), geometry.arcs.map { it.middle })
        // Kanan, bawah-kiri, lalu kiri-atas yang dilaporkan atan2 sebagai sudut negatif.
        assertEquals(listOf("0", "1", "2"), listOf(0f, 135f, -135f).map { geometry.sliceAt(it)?.key })
    }

    @Test fun `empty total has no arcs and a single slice fills the ring`() {
        assertTrue(DonutGeometry(slices(0, 0)).arcs.isEmpty())
        assertNull(DonutGeometry(emptyList<Slice>()).sliceAt(0f))
        assertEquals(360f, DonutGeometry(slices(100)).arcs.single().sweep)
    }
}
