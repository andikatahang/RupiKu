package com.nucleus.rupiku.ai

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFinanceAssistantTest {
    private suspend fun advise(
        price: Long,
        balance: Long = 1_000_000,
        bills: Long = 0,
        vararg budgets: BudgetSnapshot,
    ) = OfflineFinanceAssistant().advise(
        "beli",
        PurchaseSimulator.simulate(price, PurchaseContext(balance, bills, budgets.toList())),
    )

    @Test
    fun `aman tanpa bajet dan tagihan tidak menyebut keduanya`() = runTest {
        val advice = advise(100_000)
        val reasons = advice.reasons.joinToString()

        assertEquals(PurchaseDecision.SAFE, advice.decision)
        assertTrue("Rp900.000" in reasons)
        assertFalse(reasons.contains("bajet", ignoreCase = true))
        assertFalse(reasons.contains("tagihan", ignoreCase = true))
        assertTrue(advice.alternatives.isEmpty())
    }

    @Test
    fun `saldo kurang menyebut kekurangannya`() = runTest {
        val advice = advise(1_500_000)

        assertEquals(PurchaseDecision.NOT_ENOUGH, advice.decision)
        assertTrue("Rp500.000" in advice.reasons.joinToString())
        assertTrue("Rp1.000.000" in advice.alternatives.joinToString())
    }

    @Test
    fun `tagihan yang tidak tertutup disebut dan harga maksimal disarankan`() = runTest {
        val advice = advise(950_000, bills = 100_000)

        assertEquals(PurchaseDecision.RISKY, advice.decision)
        assertTrue(advice.reasons.any { "Rp100.000" in it && "Rp50.000" in it })
        assertTrue("Rp900.000" in advice.alternatives.joinToString())
    }

    @Test
    fun `bajet terlewati menyebut kelebihannya`() = runTest {
        val advice = advise(150_000, budgets = arrayOf(BudgetSnapshot(100_000, 0, 10)))

        assertEquals(PurchaseDecision.RISKY, advice.decision)
        assertTrue(advice.reasons.any { "bajet" in it.lowercase() && "Rp50.000" in it })
        assertTrue("Rp100.000" in advice.alternatives.joinToString())
    }

    @Test
    fun `bajet hampir habis menyebut persen dan jatah harian`() = runTest {
        val advice = advise(90_000, budgets = arrayOf(BudgetSnapshot(100_000, 0, 10)))

        assertEquals(PurchaseDecision.CAUTION, advice.decision)
        assertTrue(advice.reasons.any { "90%" in it && "Rp10.000" in it && "Rp1.000" in it })
        assertTrue(advice.alternatives.isNotEmpty())
    }

    @Test
    fun `tanpa uang tersisa tidak menyarankan harga maksimal nol`() = runTest {
        val advice = advise(10_000, balance = 0)

        assertTrue(advice.alternatives.isNotEmpty())
        assertFalse(advice.alternatives.any { "maksimal" in it })
    }
}
