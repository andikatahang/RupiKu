package com.nucleus.rupiku.domain.budget

import com.nucleus.rupiku.domain.Category
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BudgetMatcherTest {
    private val day = LocalDate.of(2026, 12, 22)

    private fun budget(id: Long, name: String, category: Category = Category.TRANSPORTASI) =
        BudgetChoice(id, name, category, null, day, day, 0)

    private val gocar = budget(1, "Gocar")
    private val gojek = budget(2, "Gojek")

    private fun find(text: String, vararg budgets: BudgetChoice, detected: Category? = Category.TRANSPORTASI) =
        BudgetMatcher.find(text, detected, budgets.toList())?.id

    @Test fun `finds the named budget as a whole word`() {
        assertEquals(2L, find("naik Gojek 20 ribu", gocar, gojek))
        assertEquals(1L, find("naik go car 20 ribu", gocar, gojek))
        assertEquals(null, find("gojekan terus", gocar, gojek))
        assertEquals(null, find("ongkos ke kampus", gocar, gojek))
    }

    @Test fun `name wins over the detected category`() {
        assertEquals(2L, find("beli kopi pakai jatah gojek", gocar, gojek, detected = Category.MINUMAN))
    }

    @Test fun `longest name wins and a tie is left to the user`() {
        assertEquals(3L, find("gojek kantor 15 ribu", gojek, budget(3, "Gojek kantor")))
        assertEquals(null, find("gojek lalu gocar", gocar, gojek))
    }

    @Test fun `same name in two categories follows the detected category`() {
        assertEquals(2L, find("harian", budget(1, "Harian", Category.MAKANAN), budget(2, "Harian")))
    }

    @Test fun `a distinctive word is enough inside the detected category`() {
        val daily = budget(3, "Gojek harian")
        val other = budget(4, "Gocar harian")
        assertEquals(3L, find("naik gojek", daily, other))
        assertEquals(null, find("jatah harian", daily, other))
        assertEquals(null, find("naik gojek", daily, other, detected = Category.HIBURAN))
    }
}
