package com.nucleus.rupiku.domain.budget

import java.math.BigDecimal
import java.math.RoundingMode

enum class BudgetStatus(val label: String) {
    SAFE("Aman"),
    WARNING("Hampir habis"),
    OVER("Melebihi batas"),
}

enum class LimitType { RUPIAH, VALUE }

object BudgetCalculator {
    const val WARNING_PERCENT = 80.0
    const val FULL_PERCENT = 100.0

    /** "0,10" → 0.10. Null jika bukan angka atau di luar 0 < value ≤ 1 (FR-014). */
    fun parseValue(text: String): BigDecimal? {
        val value = text.trim().replace(',', '.').toBigDecimalOrNull() ?: return null
        return value.takeIf { it > BigDecimal.ZERO && it <= BigDecimal.ONE }
    }

    fun limitFromValue(value: BigDecimal, balance: Long): Long =
        value.multiply(balance.toBigDecimal()).setScale(0, RoundingMode.FLOOR).toLong()

    /** FR-025: sisa bajet dibagi sisa hari termasuk hari ini, dibulatkan ke bawah. */
    fun dailyAllowance(remaining: Long, remainingDays: Int): Long =
        if (remaining <= 0 || remainingDays <= 0) 0 else remaining / remainingDays

    fun usedPercent(used: Long, limit: Long): Double = if (limit <= 0) 0.0 else used * 100.0 / limit

    /** FR-028: < 80% Aman, 80–100% Hampir habis, > 100% Melebihi batas. */
    fun status(percent: Double): BudgetStatus = when {
        percent > FULL_PERCENT -> BudgetStatus.OVER
        percent >= WARNING_PERCENT -> BudgetStatus.WARNING
        else -> BudgetStatus.SAFE
    }
}
