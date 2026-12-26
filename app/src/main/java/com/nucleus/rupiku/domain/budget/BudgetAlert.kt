package com.nucleus.rupiku.domain.budget

const val ALERT_NEAR = 80
const val ALERT_OVER = 100

/** 0 jika belum perlu peringatan (FR-032). Batasnya sama dengan status yang tampil di layar. */
fun budgetAlertLevel(used: Long, limit: Long): Int =
    when (BudgetCalculator.status(BudgetCalculator.usedPercent(used, limit))) {
        BudgetStatus.SAFE -> 0
        BudgetStatus.WARNING -> ALERT_NEAR
        BudgetStatus.OVER -> ALERT_OVER
    }
