package com.nucleus.rupiku.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.nucleus.rupiku.ui.common.logFailure

class WorkScheduler(private val context: Context) {
    fun checkBudget(category: String) = quietly {
        WorkManager.getInstance(context).enqueueUniqueWork(
            "budget_alert_$category",
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            OneTimeWorkRequestBuilder<BudgetAlertWorker>()
                .setInputData(workDataOf(BudgetAlertWorker.CATEGORY to category))
                .addTag(TAG)
                .build(),
        )
    }

    /** Gagal memasang pekerjaan tidak boleh membatalkan transaksi yang sedang disimpan. */
    private fun quietly(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            logFailure(e)
        }
    }

    private companion object {
        const val TAG = "rupiku"
    }
}
