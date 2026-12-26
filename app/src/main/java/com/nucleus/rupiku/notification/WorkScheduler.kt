package com.nucleus.rupiku.notification

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.nucleus.rupiku.domain.nextReminderAt
import com.nucleus.rupiku.ui.common.logFailure
import java.time.Duration
import java.time.ZonedDateTime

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

    /** Dipanggil setiap aplikasi dibuka dan setiap worker selesai, agar jamnya tidak bergeser dari 19.00. */
    // shortcut: membuka aplikasi lewat 19.00 memindahkan pengingat yang tertunda ke besok.
    fun scheduleReminder() = quietly {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "daily_reminder",
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<DailyReminderWorker>(Duration.ofDays(1))
                .setNextScheduleTimeOverride(nextReminderAt(ZonedDateTime.now()).toInstant().toEpochMilli())
                .addTag(TAG)
                .build(),
        )
    }

    fun cancelAll() {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG)
        NotificationManagerCompat.from(context).cancelAll()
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
