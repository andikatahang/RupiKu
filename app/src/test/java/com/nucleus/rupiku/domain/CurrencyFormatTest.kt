package com.nucleus.rupiku.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatTest {
    @Test fun `formats rupiah with dot grouping`() {
        assertEquals("Rp0", 0L.toRupiah())
        assertEquals("Rp999", 999L.toRupiah())
        assertEquals("Rp1.000", 1_000L.toRupiah())
        assertEquals("Rp5.000.000", 5_000_000L.toRupiah())
    }

    @Test fun `negative rupiah uses unicode minus before Rp`() {
        assertEquals("${MINUS}Rp25.000", (-25_000L).toRupiah())
    }

    @Test fun `grouped number without prefix`() {
        assertEquals("20.000", 20_000L.toGrouped())
        assertEquals("${MINUS}1.500", (-1_500L).toGrouped())
    }

    @Test fun `percent uses comma decimals`() {
        assertEquals("27,9%", formatPercent(27.857, decimals = 1))
        assertEquals("5%", formatPercent(5.0))
        assertEquals("12,5%", formatPercent(12.5, decimals = 1))
    }
}
