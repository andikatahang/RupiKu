package com.nucleus.rupiku.ui.model

import com.nucleus.rupiku.domain.FundSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FundSourcesTest {
    private val bca = AssetUi(1, "BCA", AssetSource.BANK, 2_975_000, listOf(PocketUi(11, "Utama", 1_975_000), PocketUi(12, "Tabungan", 500_000)))
    private val gopay = AssetUi(2, "GoPay", AssetSource.EWALLET, 115_000, listOf(PocketUi(21, "Utama", 115_000)))
    private val cash = AssetUi(3, "Dompet", AssetSource.CASH, 50_000, emptyList())
    private val assets = listOf(bca, gopay, cash)

    @Test fun `unallocated is balance minus pockets`() {
        assertEquals(500_000L, bca.unallocated)
        assertEquals(0L, gopay.unallocated)
    }

    @Test fun `options list pockets then unallocated only when it has money or there are no pockets`() {
        assertEquals(listOf("Utama", "Tabungan", UNALLOCATED), bca.fundSourceOptions().map { it.name })
        assertEquals(listOf("Utama"), gopay.fundSourceOptions().map { it.name })
        assertEquals(listOf(UNALLOCATED), cash.fundSourceOptions().map { it.name })
    }

    @Test fun `available and label resolve a fund source`() {
        assertEquals(500_000L, assets.available(FundSource(1, null)))
        assertEquals(1_975_000L, assets.available(FundSource(1, 11)))
        assertEquals("BCA · Utama", assets.labelOf(FundSource(1, 11)))
        assertEquals("BCA · Tak dialokasikan", assets.labelOf(FundSource(1, null)))
    }

    @Test fun `unknown source has no balance and empty label`() {
        assertEquals(0L, assets.available(FundSource(9, null)))
        assertEquals("", assets.labelOf(FundSource(9, null)))
        assertNull(assets.optionOf(FundSource(1, 99)))
    }

    @Test fun `allocation remainder can go negative`() {
        assertEquals(-100_000L, allocationRemainder(2_975_000, listOf(PocketDraft(name = "Utama", amount = 1_975_000), PocketDraft(name = "Tabungan", amount = 1_100_000))))
    }
}
