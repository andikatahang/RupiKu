package com.nucleus.rupiku.notification

import android.content.Context
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.nucleus.rupiku.RupiKuApplication
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.BudgetRepository
import com.nucleus.rupiku.domain.budget.ALERT_OVER
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.budgetAlertLevel
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.common.logFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate

private const val MAX_RETRIES = 3

class BudgetAlertCheck(
    private val db: RupiKuDatabase,
    private val budgets: BudgetRepository,
    private val prefs: UserPreferencesRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val notifier: Notifier,
) {
    suspend fun run(category: String) {
        // Aplikasi bisa terbuka melewati pergantian bulan tanpa memperbarui periode.
        budgets.refreshPeriods(LocalDate.now(clock))
        val saved = prefs.preferences.first()
        // withTransaction: menunggu pembayaran tagihan yang memicu pemeriksaan ini selesai tersimpan.
        db.withTransaction { db.budgetDao().getActiveUsage(category) }.forEach { row ->
            val budget = row.budget
            val level = budgetAlertLevel(row.used, budget.limitAmount)
            if (level <= prefs.getBudgetAlertLevel(budget.id, budget.startDate)) return@forEach
            val isEnabled = if (level == ALERT_OVER) saved.budgetOverAlert else saved.budgetNearAlert
            if (isEnabled && send(row, isOver = level == ALERT_OVER)) {
                prefs.setBudgetAlertLevel(budget.id, budget.startDate, level)
            }
        }
    }

    private fun send(row: BudgetWithUsage, isOver: Boolean): Boolean {
        val limit = row.budget.limitAmount
        val percent = formatPercent(BudgetCalculator.usedPercent(row.used, limit))
        return notifier.send(
            NotificationTopic.BUDGET,
            key = "budget_${row.budget.id}",
            title = "Bajet ${row.budget.name} ${if (isOver) "terlampaui" else "hampir habis"}",
            text = if (isOver) {
                "Terpakai $percent, lebih ${(row.used - limit).toRupiah()}."
            } else {
                "Terpakai $percent, sisa ${(limit - row.used).toRupiah()}."
            },
        )
    }
}

class BudgetAlertWorker @JvmOverloads constructor(
    context: Context,
    params: WorkerParameters,
    private val check: BudgetAlertCheck =
        (context.applicationContext as RupiKuApplication).container.budgetAlertCheck,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = runCheck {
        inputData.getString(CATEGORY)?.let { check.run(it) }
    }

    companion object {
        const val CATEGORY = "category"
    }
}

internal suspend fun CoroutineWorker.runCheck(block: suspend () -> Unit): ListenableWorker.Result = try {
    block()
    ListenableWorker.Result.success()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    logFailure(e)
    if (runAttemptCount < MAX_RETRIES) ListenableWorker.Result.retry() else ListenableWorker.Result.failure()
}
