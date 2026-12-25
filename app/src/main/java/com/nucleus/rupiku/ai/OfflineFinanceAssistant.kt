package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah

class OfflineFinanceAssistant : FinanceAssistant {
    override suspend fun advise(question: String, simulation: PurchaseSimulation): FinanceAdvice {
        val decision = simulation.ruleDecision()
        return FinanceAdvice(decision, reasons(simulation), alternatives(decision, simulation))
    }

    /** Pertanyaan bebas hanya bisa dijawab online. */
    override suspend fun answer(question: String, summary: FinanceSummary, history: List<ChatTurn>): String =
        "Tanya RupiKu butuh internet untuk menjawab."

    private fun reasons(simulation: PurchaseSimulation): List<String> = with(simulation) {
        listOfNotNull(
            if (balanceAfter < 0) {
                "Saldomu kurang ${(-balanceAfter).toRupiah()} buat harga ${price.toRupiah()}."
            } else {
                "Setelah beli, saldomu sisa ${balanceAfter.toRupiah()}."
            },
            when {
                unpaidBills <= 0 -> null
                balanceAfter < 0 -> "Masih ada tagihan ${unpaidBills.toRupiah()} yang belum dibayar."
                balanceAfterBills < 0 ->
                    "Buat tagihan ${unpaidBills.toRupiah()}, uangmu bakal kurang ${(-balanceAfterBills).toRupiah()}."
                else -> "Setelah bayar tagihan ${unpaidBills.toRupiah()}, sisanya ${balanceAfterBills.toRupiah()}."
            },
            budgetReason(budgets),
        )
    }

    private fun budgetReason(budgets: List<BudgetImpact>): String? {
        val lowest = budgets.minByOrNull { it.remainingAfter } ?: return null
        if (lowest.remainingAfter < 0) return "Bajetmu bakal terlewati ${(-lowest.remainingAfter).toRupiah()}."
        val fullest = budgets.maxBy { it.percentAfter }
        val daily = if (fullest.dailyAfter > 0) " (jatah ${fullest.dailyAfter.toRupiah()} per hari)" else ""
        return "Bajetmu jadi terpakai ${formatPercent(fullest.percentAfter)}, " +
            "sisa ${fullest.remainingAfter.toRupiah()}$daily."
    }

    private fun alternatives(decision: PurchaseDecision, simulation: PurchaseSimulation): List<String> {
        if (decision == PurchaseDecision.SAFE) return emptyList()
        if (decision == PurchaseDecision.CAUTION) {
            return listOf(
                "Cari yang lebih murah biar bajet nggak mepet.",
                "Rem dulu jajan sejenis sampai periode bajet selesai.",
            )
        }
        val maxPrice = (simulation.budgets.map { it.remainingBefore } +
            (simulation.balanceBefore - simulation.unpaidBills)).min()
        return listOfNotNull(
            if (maxPrice > 0) "Cari yang harganya maksimal ${maxPrice.toRupiah()}." else null,
            if (decision == PurchaseDecision.NOT_ENOUGH) {
                "Tabung dulu ${(-simulation.balanceAfter).toRupiah()} lagi."
            } else {
                "Tunda dulu sampai uang atau bajetmu cukup."
            },
        )
    }
}
