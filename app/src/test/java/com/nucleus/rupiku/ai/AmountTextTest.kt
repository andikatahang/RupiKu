package com.nucleus.rupiku.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountTextTest {
    private fun check(expected: Long?, vararg texts: String) =
        texts.forEach { assertEquals(it, expected, AmountText.parse(it)) }

    @Test
    fun `reads thousand units`() = check(800_000, "sepatu 800rb", "800 ribu", "800k")

    @Test
    fun `reads million units with decimals`() = check(1_200_000, "1,2jt", "1.2 juta")

    @Test
    fun `reads rupiah prefix with group separators`() =
        check(800_000, "Rp800.000", "Rp 800.000.", "Rp800.000,00")

    @Test
    fun `adds million and thousand parts`() = check(1_500_000, "1 juta 500 ribu", "1jt 500rb")

    @Test
    fun `prefers the number with a unit over a quantity`() = check(28_000, "beli 2 kopi 28 ribu")

    @Test
    fun `reads a bare large number`() = check(800_000, "sepatu 800000")

    @Test
    fun `returns null without a plausible amount`() =
        check(null, "beli 2 kopi", "", "Rp99999999999999999999", "0 rb")
}
