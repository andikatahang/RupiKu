package com.nucleus.rupiku.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Status streak mencatat berdasarkan tanggal pencatatan sebenarnya (`recorded_at`),
 * bukan tanggal kejadian transaksi (`date`).
 */
data class StreakStatus(
    /** Angka streak yang menyala di UI (0 = belum menyala / padam; mulai dari 1 pada hari ke-2 berturut-turut). */
    val activeDays: Int,
    /** True jika user sedang berada di hari toleransi 1 hari dan mencatat hari ini akan melanjutkan streak. */
    val inGraceDay: Boolean,
    /** Angka streak terakhir yang masih bisa dilanjutkan jika mencatat di hari toleransi. */
    val recoverableDays: Int,
    /** True jika notifikasi pengingat pukul 19.00 perlu dikirim agar streak tidak padam saat pergantian hari. */
    val needsReminderToday: Boolean,
    /** Streak terpanjang dari seluruh tanggal, termasuk yang sudah putus. */
    val bestDays: Int,
) {
    val isLit: Boolean get() = activeDays >= 1
}

/**
 * Menghitung streak konsistensi mencatat transaksi dari tanggal lokal `recorded_at`:
 * - Hari ke-1 mencatat: belum menyala (`activeDays = 0`).
 * - Hari ke-2 berturut-turut (mis. tgl 15 & 16): mulai menyala dengan angka **1** (`activeDays = 1`).
 * - Setiap hari berturut-turut berikutnya menambah `+1`.
 * - Toleransi 1 hari: jika terlewat tepat 1 hari penuh (`gap == 2`), mencatat di hari berikutnya otomatis
 *   melanjutkan streak (tidak reset ke 0). Terlewat ≥ 2 hari penuh (`gap >= 3`) mereset streak ke awal.
 */
object StreakCalculator {
    /** Panjang streak yang memberi badge (FR-037). */
    val MILESTONES = listOf(3, 7, 30)

    fun calculate(recordedDates: Collection<LocalDate>, today: LocalDate): StreakStatus {
        val uniqueDates = recordedDates
            .filter { !it.isAfter(today) }
            .distinct()
            .sorted()

        if (uniqueDates.isEmpty()) {
            return StreakStatus(activeDays = 0, inGraceDay = false, recoverableDays = 0, needsReminderToday = false, bestDays = 0)
        }

        var lit = false
        var streak = 0
        var best = 0
        var prevDate = uniqueDates.first()

        for (i in 1 until uniqueDates.size) {
            val current = uniqueDates[i]
            val gap = ChronoUnit.DAYS.between(prevDate, current)
            when {
                gap == 1L -> {
                    if (!lit) {
                        lit = true
                        streak = 1
                    } else {
                        streak += 1
                    }
                }
                gap == 2L -> {
                    // Toleransi 1 hari hanya berlaku jika streak sudah menyala sebelumnya.
                    if (lit) {
                        streak += 1
                    } else {
                        lit = false
                        streak = 0
                    }
                }
                else -> {
                    // Terlewat 2 hari penuh atau lebih: mulai ulang dari hari ke-1.
                    lit = false
                    streak = 0
                }
            }
            best = maxOf(best, streak)
            prevDate = current
        }

        val gapToToday = ChronoUnit.DAYS.between(prevDate, today)
        return when {
            gapToToday == 0L -> StreakStatus(
                activeDays = if (lit) streak else 0,
                inGraceDay = false,
                recoverableDays = if (lit) streak else 0,
                needsReminderToday = false,
                bestDays = best,
            )
            gapToToday == 1L -> StreakStatus(
                activeDays = if (lit) streak else 0,
                inGraceDay = false,
                recoverableDays = if (lit) streak else 0,
                needsReminderToday = lit,
                bestDays = best,
            )
            gapToToday == 2L && lit -> StreakStatus(
                activeDays = 0,
                inGraceDay = true,
                recoverableDays = streak,
                needsReminderToday = true,
                bestDays = best,
            )
            else -> StreakStatus(
                activeDays = 0,
                inGraceDay = false,
                recoverableDays = 0,
                needsReminderToday = false,
                bestDays = best,
            )
        }
    }
}
