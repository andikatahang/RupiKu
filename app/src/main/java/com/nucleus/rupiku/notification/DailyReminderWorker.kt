package com.nucleus.rupiku.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nucleus.rupiku.RupiKuApplication
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.domain.REMINDER_HOUR
import com.nucleus.rupiku.domain.StreakCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime

class DailyReminderCheck(
    private val recordedDates: Flow<List<LocalDate>>,
    private val prefs: UserPreferencesRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val notifier: Notifier,
) {
    suspend fun run() {
        val now = LocalDateTime.now(clock)
        // HP yang tidur bisa menunda worker sampai lewat tengah malam.
        if (now.hour < REMINDER_HOUR || !prefs.preferences.first().dailyReminder) return
        val streak = StreakCalculator.calculate(recordedDates.first(), now.toLocalDate())
        if (!streak.needsReminderToday) return
        notifier.send(
            NotificationTopic.REMINDER,
            key = "daily_reminder",
            title = "Belum ada catatan hari ini",
            text = "Catat satu transaksi agar streak ${streak.recoverableDays} harimu tidak padam.",
        )
    }
}

class DailyReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as RupiKuApplication).container
        val result = runCheck { container.dailyReminderCheck.run() }
        // Jadwal ulang menimpa backoff, sehingga percobaan ulang tertunda sampai besok.
        if (result != Result.retry()) container.scheduler.scheduleReminder()
        return result
    }
}
