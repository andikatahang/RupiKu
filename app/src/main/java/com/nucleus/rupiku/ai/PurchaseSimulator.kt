package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.budget.BudgetCalculator

data class BudgetSnapshot(val limit: Long, val used: Long, val remainingDays: Int)

data class PurchaseContext(val balance: Long, val unpaidBills: Long, val budgets: List<BudgetSnapshot>)

data class BudgetImpact(
    val remainingBefore: Long,
    val remainingAfter: Long,
    val dailyBefore: Long,
    val dailyAfter: Long,
    val percentAfter: Double,
)

data class PurchaseSimulation(
    val price: Long,
    val balanceBefore: Long,
    val balanceAfter: Long,
    val unpaidBills: Long,
    val balanceAfterBills: Long,
    val budgets: List<BudgetImpact>,
)

object PurchaseSimulator {
    fun simulate(price: Long, context: PurchaseContext): PurchaseSimulation {
        val balanceAfter = context.balance - price
        return PurchaseSimulation(
            price = price,
            balanceBefore = context.balance,
            balanceAfter = balanceAfter,
            unpaidBills = context.unpaidBills,
            balanceAfterBills = balanceAfter - context.unpaidBills,
            budgets = context.budgets.map { impact(price, it) },
        )
    }

    private fun impact(price: Long, budget: BudgetSnapshot): BudgetImpact {
        val before = budget.limit - budget.used
        val after = before - price
        return BudgetImpact(
            remainingBefore = before,
            remainingAfter = after,
            dailyBefore = BudgetCalculator.dailyAllowance(before, budget.remainingDays),
            dailyAfter = BudgetCalculator.dailyAllowance(after, budget.remainingDays),
            percentAfter = BudgetCalculator.usedPercent(budget.used + price, budget.limit),
        )
    }
}

fun PurchaseSimulation.ruleDecision(): PurchaseDecision {
    val percent = budgets.maxOfOrNull { it.percentAfter } ?: 0.0
    return when {
        balanceAfter < 0 -> PurchaseDecision.NOT_ENOUGH
        // Sisa minus = lebih dari 100%, dan juga menangkap batas Rp0 yang persennya 0.
        balanceAfterBills < 0 || budgets.any { it.remainingAfter < 0 } -> PurchaseDecision.RISKY
        percent >= BudgetCalculator.WARNING_PERCENT -> PurchaseDecision.CAUTION
        else -> PurchaseDecision.SAFE
    }
}
