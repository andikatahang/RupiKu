package com.nucleus.rupiku.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class PurchaseSimulatorTest {
    private fun simulate(
        price: Long,
        balance: Long = 1_000_000,
        bills: Long = 0,
        vararg budgets: BudgetSnapshot,
    ) = PurchaseSimulator.simulate(price, PurchaseContext(balance, bills, budgets.toList()))

    private fun budget(limit: Long, used: Long = 0, days: Int = 10) = BudgetSnapshot(limit, used, days)

    @Test
    fun `contoh sepatu dihitung dan dinilai berisiko`() {
        val result = simulate(800_000, 1_975_000, 35_000, budget(430_000, 350_000, 8))

        assertEquals(1_975_000L, result.balanceBefore)
        assertEquals(1_175_000L, result.balanceAfter)
        assertEquals(35_000L, result.unpaidBills)
        assertEquals(1_140_000L, result.balanceAfterBills)
        val impact = result.budgets.single()
        assertEquals(80_000L, impact.remainingBefore)
        assertEquals(-720_000L, impact.remainingAfter)
        assertEquals(10_000L, impact.dailyBefore)
        assertEquals(0L, impact.dailyAfter)
        assertEquals(267.4, impact.percentAfter, 0.1)
        assertEquals(PurchaseDecision.RISKY, result.ruleDecision())
    }

    @Test
    fun `harga melebihi saldo berarti saldo belum cukup`() {
        assertEquals(PurchaseDecision.NOT_ENOUGH, simulate(1_000_001).ruleDecision())
    }

    @Test
    fun `saldo habis tepat tanpa tagihan masih aman`() {
        assertEquals(PurchaseDecision.SAFE, simulate(1_000_000).ruleDecision())
    }

    @Test
    fun `cukup tetapi minus setelah tagihan berarti berisiko`() {
        assertEquals(PurchaseDecision.RISKY, simulate(1_000_000, bills = 1).ruleDecision())
    }

    @Test
    fun `sisa setelah tagihan tepat nol masih aman`() {
        assertEquals(PurchaseDecision.SAFE, simulate(900_000, bills = 100_000).ruleDecision())
    }

    @Test
    fun `batas persen bajet`() {
        fun decide(price: Long) = simulate(price, budgets = arrayOf(budget(100_000))).ruleDecision()

        assertEquals(PurchaseDecision.SAFE, decide(79_999))
        assertEquals(PurchaseDecision.CAUTION, decide(80_000))
        assertEquals(PurchaseDecision.CAUTION, decide(100_000))
        assertEquals(PurchaseDecision.RISKY, decide(100_001))
    }

    @Test
    fun `bajet terburuk yang menentukan`() {
        val result = simulate(50_000, budgets = arrayOf(budget(1_000_000), budget(60_000)))

        assertEquals(PurchaseDecision.CAUTION, result.ruleDecision())
    }

    @Test
    fun `bajet tanpa batas dianggap terlewati`() {
        assertEquals(PurchaseDecision.RISKY, simulate(1, budgets = arrayOf(budget(0))).ruleDecision())
    }
}
