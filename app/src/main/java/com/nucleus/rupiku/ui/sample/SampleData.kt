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

/** Data contoh kaya untuk pengujian tampilan, daftar panjang, grafik, dan responsivitas Fase 1–3. */
object SampleData {
    val today: LocalDate = LocalDate.of(2026, 12, 14)
    val user = UserUi("Andika Pratama", "andika.pratama@gmail.com")

    val bcaUtama = FundSource(1, 11)
    val bcaTabungan = FundSource(1, 12)
    val gopayUtama = FundSource(2, 21)
    val dompetHarian = FundSource(3, 31)
    val dompetReceh = FundSource(3, 32)
    val mandiriGaji = FundSource(4, 41)
    val mandiriDarurat = FundSource(4, 42)
    val mandiriLiburan = FundSource(4, 43)
    val ovoJajan = FundSource(5, 51)
    val ovoTransport = FundSource(5, 52)

    val assets = listOf(
        AssetUi(
            id = 1,
            name = "BCA",
            source = AssetSource.BANK,
            balance = 2_975_000,
            pockets = listOf(
                PocketUi(11, "Utama", 1_975_000),
                PocketUi(12, "Tabungan", 500_000),
            ),
        ),
        AssetUi(
            id = 4,
            name = "Mandiri",
            source = AssetSource.BANK,
            balance = 1_850_000,
            pockets = listOf(
                PocketUi(41, "Gaji", 1_200_000),
                PocketUi(42, "Dana Darurat", 450_000),
                PocketUi(43, "Liburan Akhir Tahun", 200_000),
            ),
        ),
        AssetUi(
            id = 5,
            name = "OVO",
            source = AssetSource.EWALLET,
            balance = 420_000,
            pockets = listOf(
                PocketUi(51, "Jajan & Kopi", 270_000),
                PocketUi(52, "Transportasi", 150_000),
            ),
        ),
        AssetUi(
            id = 3,
            name = "Dompet",
            source = AssetSource.CASH,
            balance = 285_000,
            pockets = listOf(
                PocketUi(31, "Tunai Harian", 200_000),
                PocketUi(32, "Receh & Parkir", 85_000),
            ),
        ),
        AssetUi(
            id = 2,
            name = "GoPay",
            source = AssetSource.EWALLET,
            balance = 115_000,
            pockets = listOf(
                PocketUi(21, "Utama", 115_000),
            ),
        ),
    )

    val transactions = listOf(
        // --- 14 Des 2026 (Hari ini) ---
        TransactionUi(1, TransactionType.EXPENSE, 28_000, today, Category.MAKANAN, "Ayam geprek & es teh makan siang", bcaUtama),
        TransactionUi(2, TransactionType.EXPENSE, 20_000, today, Category.TRANSPORTASI, "Ojek online ke kampus", gopayUtama),
        TransactionUi(6, TransactionType.EXPENSE, 32_000, today, Category.MINUMAN, "Es kopi susu aren", ovoJajan),

        // --- 13 Des 2026 ---
        TransactionUi(7, TransactionType.INCOME, 120_000, today.minusDays(1), Category.PEMASUKAN_LAINNYA, "Uang saku tambahan", dompetHarian),
        TransactionUi(8, TransactionType.EXPENSE, 85_000, today.minusDays(1), Category.MAKANAN, "Makan malam bareng tim proyek", ovoJajan),
        TransactionUi(9, TransactionType.EXPENSE, 110_000, today.minusDays(1), Category.BELANJA, "Beli bahan masak & perlengkapan mandi bulanan", mandiriGaji),

        // --- 12 Des 2026 ---
        TransactionUi(3, TransactionType.EXPENSE, 150_000, today.minusDays(2), Category.TRANSPORTASI, "Servis rutin & ganti oli motor", bcaUtama),
        TransactionUi(4, TransactionType.TRANSFER, 100_000, today.minusDays(2), null, "Top up saldo transportasi", bcaUtama, gopayUtama),
        TransactionUi(10, TransactionType.EXPENSE, 35_000, today.minusDays(2), Category.MINUMAN, "Matcha latte sore", ovoJajan),

        // --- 11 Des 2026 ---
        TransactionUi(11, TransactionType.INCOME, 180_000, today.minusDays(3), Category.TRANSFER, "Refund patungan cetak modul", gopayUtama),
        TransactionUi(12, TransactionType.EXPENSE, 65_000, today.minusDays(3), Category.HIBURAN, "Tiket bioskop malam minggu", bcaUtama),
        TransactionUi(13, TransactionType.EXPENSE, 22_000, today.minusDays(3), Category.MAKANAN, "Bubur ayam & gorengan sarapan", dompetHarian),

        // --- 10 Des 2026 ---
        TransactionUi(14, TransactionType.EXPENSE, 185_000, LocalDate.of(2026, 12, 10), Category.BELANJA, "Kemeja kerja & kaos kaki", mandiriGaji),
        TransactionUi(15, TransactionType.EXPENSE, 45_000, LocalDate.of(2026, 12, 10), Category.TRANSPORTASI, "Isi bensin Pertamax full tank", dompetHarian),

        // --- 9 Des 2026 ---
        TransactionUi(16, TransactionType.INCOME, 450_000, LocalDate.of(2026, 12, 9), Category.GAJI, "Freelance desain antarmuka mobile", ovoJajan),
        TransactionUi(17, TransactionType.EXPENSE, 54_000, LocalDate.of(2026, 12, 9), Category.MAKANAN, "Nasi padang & lauk tambahan", bcaUtama),
        TransactionUi(18, TransactionType.EXPENSE, 28_000, LocalDate.of(2026, 12, 9), Category.MINUMAN, "Boba brown sugar", ovoJajan),

        // --- 8 Des 2026 ---
        TransactionUi(19, TransactionType.TRANSFER, 300_000, LocalDate.of(2026, 12, 8), null, "Sisihkan dana darurat bulanan", mandiriGaji, mandiriDarurat),
        TransactionUi(20, TransactionType.EXPENSE, 68_000, LocalDate.of(2026, 12, 8), Category.KESEHATAN, "Vitamin C & obat flu apotek", bcaUtama),
        TransactionUi(21, TransactionType.EXPENSE, 60_000, LocalDate.of(2026, 12, 8), Category.TRANSPORTASI, "Kartu commuter & parkir stasiun", ovoTransport),

        // --- 7 Des 2026 ---
        TransactionUi(22, TransactionType.EXPENSE, 135_000, LocalDate.of(2026, 12, 7), Category.BELANJA, "Lampu meja belajar & kabel USB-C", mandiriGaji),
        TransactionUi(23, TransactionType.EXPENSE, 60_000, LocalDate.of(2026, 12, 7), Category.HIBURAN, "Main bowling bareng teman kos", ovoJajan),

        // --- 5 Des 2026 ---
        TransactionUi(24, TransactionType.INCOME, 1_200_000, LocalDate.of(2026, 12, 5), Category.GAJI, "Honor asisten praktikum semester", mandiriGaji),
        TransactionUi(5, TransactionType.EXPENSE, 15_000, LocalDate.of(2026, 12, 5), Category.LANGGANAN, "iCloud+ 50GB", gopayUtama),
        TransactionUi(25, TransactionType.EXPENSE, 75_000, LocalDate.of(2026, 12, 5), Category.PULSA_INTERNET, "Perpanjangan paket data bulanan", gopayUtama),

        // --- 4 Des 2026 ---
        TransactionUi(26, TransactionType.TRANSFER, 250_000, LocalDate.of(2026, 12, 4), null, "Isi kantong jajan OVO", bcaUtama, ovoJajan),
        TransactionUi(27, TransactionType.EXPENSE, 125_000, LocalDate.of(2026, 12, 4), Category.MAKANAN, "Traktir makan siang kelompok", ovoJajan),
        TransactionUi(28, TransactionType.EXPENSE, 50_000, LocalDate.of(2026, 12, 4), Category.MINUMAN, "Stok kopi biji & susu UHT", bcaUtama),

        // --- 1 Des 2026 ---
        TransactionUi(29, TransactionType.INCOME, 2_500_000, LocalDate.of(2026, 12, 1), Category.TRANSFER, "Kiriman bulanan orang tua", bcaUtama),
        TransactionUi(30, TransactionType.EXPENSE, 91_000, LocalDate.of(2026, 12, 1), Category.MAKANAN, "Belanja lauk & beras awal bulan", bcaUtama),

        // --- November 2026 (untuk menguji dropdown filter bulan lalu & pembanding tren) ---
        TransactionUi(31, TransactionType.INCOME, 2_500_000, LocalDate.of(2026, 11, 2), Category.TRANSFER, "Kiriman bulanan November", bcaUtama),
        TransactionUi(32, TransactionType.INCOME, 1_350_000, LocalDate.of(2026, 11, 14), Category.GAJI, "Honor asisten & proyek web", mandiriGaji),
        TransactionUi(33, TransactionType.EXPENSE, 380_000, LocalDate.of(2026, 11, 20), Category.MAKANAN, "Makan bulanan & jajan", bcaUtama),
        TransactionUi(34, TransactionType.EXPENSE, 320_000, LocalDate.of(2026, 11, 18), Category.BELANJA, "Perlengkapan kuliah & buku", mandiriGaji),
        TransactionUi(35, TransactionType.EXPENSE, 240_000, LocalDate.of(2026, 11, 12), Category.TRANSPORTASI, "Bensin & ojek online", ovoTransport),
        TransactionUi(36, TransactionType.EXPENSE, 150_000, LocalDate.of(2026, 11, 8), Category.LISTRIK, "Token listrik kos November", mandiriGaji),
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
        budget(1, "Makan harian", Category.MAKANAN, 195_000, 600_000, BudgetPeriodType.MONTHLY, true, dec1, dec31, bcaUtama, dailyMode = true),
        budget(2, "Makan enak & nongkrong", Category.MAKANAN, 210_000, 250_000, BudgetPeriodType.MONTHLY, true, dec1, dec31, ovoJajan, dailyMode = false),
        budget(3, "Kopi & minuman", Category.MINUMAN, 145_000, 180_000, BudgetPeriodType.MONTHLY, true, dec1, dec31, ovoJajan, dailyMode = true),
        budget(4, "Transportasi harian", Category.TRANSPORTASI, 275_000, 300_000, BudgetPeriodType.MONTHLY, true, dec1, dec31, null, dailyMode = false),
        budget(5, "Belanja kebutuhan kos", Category.BELANJA, 430_000, 350_000, BudgetPeriodType.MONTHLY, true, dec1, dec31, mandiriGaji, dailyMode = false),
        budget(6, "Hiburan & nonton", Category.HIBURAN, 125_000, 250_000, BudgetPeriodType.MONTHLY, true, dec1, dec31, bcaUtama, dailyMode = false),
        budget(7, "Pulsa & internet", Category.PULSA_INTERNET, 75_000, 150_000, BudgetPeriodType.MONTHLY, true, dec1, dec31, gopayUtama, dailyMode = false),
    )

    val finishedBudgets = listOf(
        budget(
            8, "Belanja akhir bulan", Category.BELANJA, 92_000, 100_000, BudgetPeriodType.WEEKLY, false,
            LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 6), null, dailyMode = false, finished = true,
        ),
        budget(
            9, "Makan minggu pertama", Category.MAKANAN, 148_000, 150_000, BudgetPeriodType.WEEKLY, false,
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7), bcaUtama, dailyMode = false, finished = true,
        ),
        budget(
            10, "Kado ulang tahun teman", Category.HADIAH, 220_000, 200_000, BudgetPeriodType.WEEKLY, false,
            LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 30), ovoJajan, dailyMode = false, finished = true,
        ),
    )

    val bills = listOf(
        BillUi(1, "Wi-Fi Kos Bulanan", Category.PULSA_INTERNET, 125_000, BillingPeriod.MONTHLY, 12, LocalDate.of(2026, 12, 12), mandiriGaji),
        BillUi(4, "Paket data Telkomsel", Category.PULSA_INTERNET, 75_000, BillingPeriod.MONTHLY, 15, LocalDate.of(2026, 12, 15), gopayUtama),
        BillUi(2, "Spotify", Category.HIBURAN, 35_000, BillingPeriod.MONTHLY, 16, LocalDate.of(2026, 12, 16), bcaUtama),
        BillUi(5, "YouTube Premium", Category.HIBURAN, 69_000, BillingPeriod.MONTHLY, 22, LocalDate.of(2026, 12, 22), ovoJajan),
        BillUi(6, "Listrik Token Kos", Category.LISTRIK, 150_000, BillingPeriod.MONTHLY, 25, LocalDate.of(2026, 12, 25), mandiriGaji),
        BillUi(3, "Google One", Category.LANGGANAN, 269_000, BillingPeriod.YEARLY, 30, LocalDate.of(2026, 12, 30), bcaTabungan),
        BillUi(7, "iCloud+", Category.LANGGANAN, 15_000, BillingPeriod.MONTHLY, 5, LocalDate.of(2027, 1, 5), gopayUtama),
        BillUi(8, "Gym Kampus", Category.KESEHATAN, 180_000, BillingPeriod.MONTHLY, 3, LocalDate.of(2027, 1, 3), bcaUtama),
    )

    val monthlyIncomeTotal: Long = 4_450_000L

    // Total pengeluaran Desember = Rp1.538.000 (8 kategori untuk menguji donut penuh warna cerah)
    val reportMonthly = ReportUi(
        periodLabel = "Desember",
        total = 1_538_000,
        previousLabel = "November",
        previousTotal = 1_380_000,
        items = listOf(
            ReportItemUi(Category.BELANJA, 430_000, 28),
            ReportItemUi(Category.MAKANAN, 405_000, 26),
            ReportItemUi(Category.TRANSPORTASI, 275_000, 18),
            ReportItemUi(Category.MINUMAN, 145_000, 9),
            ReportItemUi(Category.HIBURAN, 125_000, 8),
            ReportItemUi(Category.PULSA_INTERNET, 75_000, 5),
            ReportItemUi(Category.KESEHATAN, 68_000, 5),
            ReportItemUi(Category.LANGGANAN, 15_000, 1),
        ),
    )

    // Total pengeluaran minggu ini (8–14 Des) = Rp987.000 vs minggu lalu Rp1.120.000 (-11,9% turun)
    val reportWeekly = ReportUi(
        periodLabel = "8–14 Des",
        total = 987_000,
        previousLabel = "1–7 Des",
        previousTotal = 1_120_000,
        items = listOf(
            ReportItemUi(Category.BELANJA, 295_000, 30),
            ReportItemUi(Category.TRANSPORTASI, 275_000, 28),
            ReportItemUi(Category.MAKANAN, 189_000, 19),
            ReportItemUi(Category.MINUMAN, 95_000, 10),
            ReportItemUi(Category.KESEHATAN, 68_000, 7),
            ReportItemUi(Category.HIBURAN, 65_000, 6),
        ),
    )

    val streak = StreakUi(days = 7, earned = setOf(3, 7), bestDays = 14)

    val chat = listOf(
        ChatMessageUi(
            0, ChatRole.ASSISTANT,
            "Halo Andika! Mau konsultasi rencana pembelian hari ini? Tulis barang dan perkiraan harganya ya.",
            timeLabel = "09:30",
        ),
        ChatMessageUi(1, ChatRole.USER, "Aku pengen beli sepatu lari 800rb, oke ga?", timeLabel = "09:32"),
        ChatMessageUi(
            2, ChatRole.ASSISTANT, "",
            simulation = listOf(
                SimulationLine("BCA · Utama", "Rp1.975.000 → Rp1.175.000"),
                SimulationLine("Tagihan dari BCA Utama", "Rp35.000"),
                SimulationLine("Bajet Belanja", "sudah 123% (melebihi)"),
            ),
            decision = "Bisa, tapi berisiko",
            reasons = "Bajet Belanja bulan ini sudah terpakai Rp430.000 dari Rp350.000. Jika beli dari BCA Utama, sisa saldo Rp1.140.000 setelah Spotify atau sekitar Rp63.333 per hari.",
            alternatives = "Tunggu promo akhir bulan atau sisihkan Rp250.000/bulan dari Mandiri · Gaji selama 3 bulan.",
            timeLabel = "09:32",
        ),
        ChatMessageUi(3, ChatRole.USER, "Kalau upgrade keyboard mekanikal 450rb pakai Mandiri Gaji?", timeLabel = "09:35"),
        ChatMessageUi(
            4, ChatRole.ASSISTANT, "",
            simulation = listOf(
                SimulationLine("Mandiri · Gaji", "Rp1.200.000 → Rp750.000"),
                SimulationLine("Tagihan Mandiri Gaji", "Rp275.000 (Wi-Fi + Listrik)"),
                SimulationLine("Sisa aman Mandiri Gaji", "Rp475.000"),
            ),
            decision = "Aman dengan catatan",
            reasons = "Setelah dikurangi tagihan Wi-Fi Rp125.000 dan Listrik Rp150.000, Mandiri · Gaji masih menyisakan Rp475.000 tanpa menyentuh Dana Darurat Rp450.000.",
            alternatives = "Pastikan tidak ada pengeluaran belanja tambahan minggu ini karena bajet Belanja sudah melewati batas.",
            timeLabel = "09:35",
        ),
    )

    val categoryUsage = listOf(
        CategoryUsageUi(Category.BELANJA, 3, 430_000),
        CategoryUsageUi(Category.MAKANAN, 6, 405_000),
        CategoryUsageUi(Category.TRANSPORTASI, 4, 275_000),
        CategoryUsageUi(Category.MINUMAN, 4, 145_000),
        CategoryUsageUi(Category.HIBURAN, 2, 125_000),
        CategoryUsageUi(Category.PULSA_INTERNET, 1, 75_000),
        CategoryUsageUi(Category.KESEHATAN, 1, 68_000),
        CategoryUsageUi(Category.LANGGANAN, 1, 15_000),
    )
}
