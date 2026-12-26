package com.nucleus.rupiku.data.prefs

import com.nucleus.rupiku.domain.StreakCalculator
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate

/** Menyimpan badge setiap kali catatan berubah, sebelum transaksinya sempat dihapus (FR-037). */
suspend fun saveStreakBadges(recordedDates: Flow<List<LocalDate>>, prefs: UserPreferencesRepository, clock: Clock) {
    recordedDates.collect { dates ->
        val best = StreakCalculator.calculate(dates, LocalDate.now(clock)).bestDays
        StreakCalculator.MILESTONES.filter { it <= best }.forEach { prefs.addEarnedBadge(it) }
    }
}
