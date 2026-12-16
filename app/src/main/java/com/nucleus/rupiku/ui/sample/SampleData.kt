package com.nucleus.rupiku.ui.sample

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.model.CategoryUsageUi
import com.nucleus.rupiku.ui.model.ChatMessageUi
import com.nucleus.rupiku.ui.model.ChatRole
import com.nucleus.rupiku.ui.model.FundSource
import com.nucleus.rupiku.ui.model.PocketUi
import com.nucleus.rupiku.ui.model.ReportItemUi
import com.nucleus.rupiku.ui.model.ReportUi
import com.nucleus.rupiku.ui.model.SimulationLine
import com.nucleus.rupiku.ui.model.StreakUi
import com.nucleus.rupiku.ui.model.TransactionUi
import com.nucleus.rupiku.ui.model.UserUi
import java.time.LocalDate

/** Data contoh yang sama dengan angka di papan desain. Dipakai Fase 1–3 dan @Preview; bukan data pengguna. */
object SampleData {
    val today: LocalDate = LocalDate.of(2026, 12, 14)
    val user = UserUi("Nama Pengguna", "nama@gmail.com")

    val bcaUtama = FundSource(1, 11)
    val bcaTabungan = FundSource(1, 12)
    val gopayUtama = FundSource(2, 21)

    val assets = listOf(
        AssetUi(1, "BCA", AssetSource.BANK, 2_975_000, listOf(PocketUi(11, "Utama", 1_975_000), PocketUi(12, "Tabungan", 500_000))),
        AssetUi(2, "GoPay", AssetSource.EWALLET, 115_000, listOf(PocketUi(21, "Utama", 115_000))),
        AssetUi(3, "Dompet", AssetSource.CASH, 0, listOf(PocketUi(31, "Tunai", 0))),
    )

    val transactions = listOf(
        TransactionUi(1, TransactionType.EXPENSE, 25_000, today, Category.MAKANAN, "Makan siang", bcaUtama),
        TransactionUi(2, TransactionType.EXPENSE, 20_000, today, Category.TRANSPORTASI, "", gopayUtama),
        TransactionUi(3, TransactionType.EXPENSE, 150_000, today.minusDays(2), Category.TRANSPORTASI, "Servis motor", bcaUtama),
        TransactionUi(4, TransactionType.TRANSFER, 100_000, today.minusDays(2), null, "", bcaUtama, gopayUtama),
        TransactionUi(5, TransactionType.EXPENSE, 15_000, LocalDate.of(2026, 12, 5), Category.LANGGANAN, "iCloud", gopayUtama),
    )

    private val dec1 = LocalDate.of(2026, 12, 1)
    private val dec31 = LocalDate.of(2026, 12, 31)

    private fun budget(
        id: Long, name: String, category: Category, used: Long, limit: Long, period: BudgetPeriodType, repeat: Boolean,
        start: LocalDate, end: LocalDate, source: FundSource?, dailyMode: Boolean, finished: Boolean = false,
    ): BudgetUi {
        val days = period.toPeriod().remainingDays(today, end)
        val percent = BudgetCalculator.usedPercent(used, limit)
        return BudgetUi(
            id, name, category, used, limit, period, repeat, start, end, source, dailyMode,
            dailyAllowance = BudgetCalculator.dailyAllowance(limit - used, days),
            daysLeft = days, percent = percent, status = BudgetCalculator.status(percent), finished = finished,
        )
    }

    val budgets = listOf(
        budget(1, "Makan harian", Category.MAKANAN, 25_000, 500_000, BudgetPeriodType.MONTHLY, true, dec1, dec31, bcaUtama, dailyMode = true),
        budget(2, "Transportasi", Category.TRANSPORTASI, 170_000, 200_000, BudgetPeriodType.MONTHLY, true, dec1, dec31, null, dailyMode = false),
    )

    val finishedBudgets = listOf(
        budget(
            3, "Belanja", Category.BELANJA, 92_000, 100_000, BudgetPeriodType.WEEKLY, false,
            LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 6), null, dailyMode = false, finished = true,
        ),
    )

    val bills = listOf(
        BillUi(1, "Paket data", Category.PULSA_INTERNET, 75_000, BillingPeriod.MONTHLY, 15, LocalDate.of(2026, 12, 15), gopayUtama),
        BillUi(2, "Spotify", Category.HIBURAN, 35_000, BillingPeriod.MONTHLY, 16, LocalDate.of(2026, 12, 16), bcaUtama),
        BillUi(3, "Google One", Category.LANGGANAN, 269_000, BillingPeriod.YEARLY, 30, LocalDate.of(2026, 12, 30), bcaTabungan),
        BillUi(4, "iCloud", Category.LANGGANAN, 15_000, BillingPeriod.MONTHLY, 5, LocalDate.of(2027, 1, 5), gopayUtama),
    )

    val reportMonthly = ReportUi(
        periodLabel = "Desember", total = 210_000, previousLabel = "November", previousTotal = 240_000,
        items = listOf(
            ReportItemUi(Category.TRANSPORTASI, 170_000, 81),
            ReportItemUi(Category.MAKANAN, 25_000, 12),
            ReportItemUi(Category.LANGGANAN, 15_000, 7),
        ),
    )

    val reportWeekly = ReportUi(
        periodLabel = "14–20 Des", total = 45_000, previousLabel = "7–13 Des", previousTotal = 150_000,
        items = listOf(
            ReportItemUi(Category.MAKANAN, 25_000, 56),
            ReportItemUi(Category.TRANSPORTASI, 20_000, 44),
        ),
    )

    val streak = StreakUi(days = 5, earned = setOf(3))

    val chat = listOf(
        ChatMessageUi(
            0, ChatRole.ASSISTANT,
            "Halo! Mau konsultasi rencana pembelian hari ini? Kirim harga, foto barang, atau pakai suara juga bisa.",
            timeLabel = "09:32",
        ),
        ChatMessageUi(1, ChatRole.USER, "Aku pengen beli sepatu 800rb, oke ga?", timeLabel = "09:34"),
        ChatMessageUi(
            2, ChatRole.ASSISTANT, "",
            simulation = listOf(
                SimulationLine("BCA · Utama", "Rp1.975.000 → Rp1.175.000"),
                SimulationLine("Tagihan dari BCA Utama", "Rp35.000"),
                SimulationLine("Bajet Belanja", "belum ada"),
            ),
            decision = "Bisa, tapi berisiko",
            reasons = "Setelah beli, BCA Utama tinggal Rp1.175.000. Dikurangi Spotify Rp35.000, sisa Rp1.140.000 untuk 18 hari, sekitar Rp63.333 per hari.",
            alternatives = "Tunggu sepatu diskon, atau pakai Tabungan Rp500.000 ditambah Rp300.000 dari Utama.",
            timeLabel = "09:34",
        ),
    )

    val categoryUsage = listOf(
        CategoryUsageUi(Category.TRANSPORTASI, 2, 170_000),
        CategoryUsageUi(Category.MAKANAN, 1, 25_000),
        CategoryUsageUi(Category.LANGGANAN, 1, 15_000),
    )
}
