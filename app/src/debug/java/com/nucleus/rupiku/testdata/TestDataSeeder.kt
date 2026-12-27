package com.nucleus.rupiku.testdata

import androidx.room.withTransaction
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.CustomCategoryEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.db.entity.TransactionItemEntity
import com.nucleus.rupiku.data.repository.BudgetInput
import com.nucleus.rupiku.data.repository.PocketInput
import com.nucleus.rupiku.data.repository.RoomAssetRepository
import com.nucleus.rupiku.data.repository.RoomBudgetRepository
import com.nucleus.rupiku.data.repository.RoomSubscriptionRepository
import com.nucleus.rupiku.data.repository.RoomTransactionRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

private const val HISTORY_MONTHS = 12L
private const val STREAK_DAYS = 35L

/** Data contoh setahun lewat repository asli, jadi saldo dan pemakaian bajetnya konsisten. Hasilnya sama untuk tanggal yang sama. */
class TestDataSeeder(private val db: RupiKuDatabase) {
    private val zone = ZoneId.systemDefault()
    private var recordedOn: LocalDate = LocalDate.now()

    /** Jam mengikuti tanggal transaksi supaya streak ikut terisi. */
    private val clock = object : Clock() {
        override fun getZone() = this@TestDataSeeder.zone
        override fun withZone(zone: ZoneId) = this
        override fun instant(): Instant = recordedOn.atTime(8, 0).atZone(this@TestDataSeeder.zone).toInstant()
    }
    private val ledger = BalanceLedger(db)
    private val assets = RoomAssetRepository(db, ledger)

    // Tanpa onExpenseSaved: ratusan transaksi contoh tidak boleh memicu notifikasi bajet.
    private val transactions = RoomTransactionRepository(db, ledger, clock)
    private val budgets = RoomBudgetRepository(db, assets)
    private val bills = RoomSubscriptionRepository(db, transactions)
    private var added = 0

    private class Sample(val category: String, val note: String, val prices: IntRange)

    /** Mengembalikan jumlah transaksi. Gagal di tengah membatalkan semuanya. */
    suspend fun seed(today: LocalDate): Int = db.withTransaction {
        check(db.assetDao().getAll().none { it.name == MANDIRI }) { "Aset $MANDIRI sudah ada, jadi data uji sudah pernah diisi." }
        added = 0
        val random = Random(2026)

        val mandiri = assets.addAsset(MANDIRI, MANDIRI, AssetEntity.SOURCE_BANK, 12_000_000)
        assets.savePockets(
            mandiri,
            listOf(
                PocketInput(null, "Utama", 4_000_000),
                PocketInput(null, "Kos", 2_000_000),
                PocketInput(null, "Tabungan", 3_000_000),
                PocketInput(null, "Dana darurat", 0),
            ),
        )
        val pockets = db.pocketDao().getByAsset(mandiri).associate { it.name to FundSource(mandiri, it.id) }
        val main = pockets.getValue("Utama")
        val gopay = FundSource(assets.addAsset("GoPay", "GoPay", AssetEntity.SOURCE_EWALLET, 400_000), null)
        val dana = FundSource(assets.addAsset("DANA", "DANA", AssetEntity.SOURCE_EWALLET, 250_000), null)
        val cash = FundSource(assets.addAsset("Dompet", "", AssetEntity.SOURCE_CASH, 300_000), null)
        assets.addAsset("OVO", "OVO", AssetEntity.SOURCE_EWALLET, 0)

        val coffee = customCategory("Ngopi", Category.MINUMAN, TransactionType.EXPENSE, today)
        val freelance = customCategory("Freelance", Category.GAJI, TransactionType.INCOME, today)

        // Dua bajet di satu kategori dibuat lebih dulu supaya pengeluarannya bisa langsung memilih.
        val rides = listOf("Gojek" to 400_000L, "Gocar" to 300_000L).associate { (name, limit) ->
            name to addBudget(name, Category.TRANSPORTASI.key, limit, today, source = gopay)
        }

        val samples = samples(coffee)
        var day = today.minusMonths(HISTORY_MONTHS).withDayOfMonth(1)
        while (day <= today) {
            recordedOn = day
            monthly(day, pockets, listOf(gopay, dana, cash), freelance, random)
            val quiet = day < today.minusDays(STREAK_DAYS) && random.nextInt(10) < 2
            // Hari ini memuat semua contoh supaya setiap bajet terpakai, juga di awal bulan.
            val picks = if (day == today) samples else List(if (quiet) 0 else random.nextInt(1, 5)) { samples.random(random) }
            picks.forEach { sample ->
                val amount = random.nextInt(sample.prices.first / 500, sample.prices.last / 500 + 1) * 500L
                val source = listOf(gopay, dana, cash).shuffled(random).firstOrNull { assets.balanceOf(it) >= amount } ?: main
                val ride = rides[sample.note.substringBefore(' ')].takeIf { day.year == today.year && day.month == today.month }
                val input = if (random.nextInt(8) == 0) InputSource.VOICE else InputSource.MANUAL
                expense(sample.category, amount, day, source, sample.note, ride, input)
            }
            if (day.dayOfWeek.value == 6) groceries(day, main, random)
            day = day.plusDays(1)
        }
        recordedOn = today
        edgeCases(today, main, cash)
        budgets(today, main, coffee)
        bills(today, main, gopay)
        added
    }

    private suspend fun monthly(
        day: LocalDate,
        pockets: Map<String, FundSource>,
        wallets: List<FundSource>,
        freelance: String,
        random: Random,
    ) {
        val main = pockets.getValue("Utama")
        when (day.dayOfMonth) {
            1 -> {
                add(TransactionType.INCOME, 5_000_000, day, main, "Kiriman orang tua", Category.TRANSFER.key)
                transfer(1_200_000, day, main, pockets.getValue("Kos"), "Jatah kos")
                transfer(300_000, day, main, pockets.getValue("Tabungan"), "Nabung bulanan")
                transfer(100_000, day, main, pockets.getValue("Dana darurat"), "")
                wallets.zip(listOf(900_000L, 500_000L, 600_000L)).forEach { (wallet, amount) ->
                    transfer(amount, day, main, wallet, if (wallet == wallets.last()) "Tarik tunai" else "Isi saldo")
                }
            }
            3 -> expense(Category.SEWA.key, 1_100_000, day, pockets.getValue("Kos"), "Kos bulanan")
            5 -> expense(Category.LISTRIK.key, random.nextInt(8, 16) * 10_000L, day, main, "Token listrik")
            7 -> expense(Category.AIR.key, random.nextInt(4, 8) * 10_000L, day, main, "Air dan iuran kos")
            10 -> expense(Category.LANGGANAN.key, 54_990, day, main, "Spotify")
            12 -> expense(Category.KELUARGA.key, 150_000, day, main, "Kirim ke adik")
            15 -> add(TransactionType.INCOME, random.nextInt(6, 16) * 100_000L, day, main, "Desain poster acara kampus", freelance)
            20 -> if (day.monthValue % 6 == 2) expense(Category.PENDIDIKAN.key, 1_500_000, day, main, "UKT cicilan")
            25 -> add(TransactionType.INCOME, 1_750_000, day, main, "Gaji asisten lab", Category.GAJI.key)
            28 -> {
                add(TransactionType.INCOME, random.nextInt(8, 20) * 1_000L, day, pockets.getValue("Tabungan"), "Bunga tabungan", Category.BUNGA.key)
                add(TransactionType.INCOME, random.nextInt(2, 12) * 2_500L, day, wallets.first(), "Cashback promo", Category.CASHBACK.key)
                if (day.monthValue % 3 == 0) {
                    add(TransactionType.INCOME, 325_000, day, main, "Reksa dana", Category.INVESTASI.key)
                }
            }
        }
    }

    private suspend fun groceries(day: LocalDate, source: FundSource, random: Random) {
        val items = GROCERIES.shuffled(random).take(random.nextInt(3, 8)).map { (name, price) ->
            TransactionItemEntity(transactionId = 0, name = name, quantity = random.nextInt(1, 4), unitPrice = price)
        }
        expense(
            Category.BELANJA.key, items.sumOf { it.quantity * it.unitPrice }, day, source, "Belanja Indomaret",
            input = InputSource.RECEIPT, items = items,
        )
    }

    private suspend fun edgeCases(today: LocalDate, main: FundSource, cash: FundSource) {
        add(TransactionType.INCOME, 9_500_000, today, main, "Hadiah lomba", Category.PEMASUKAN_LAINNYA.key)
        expense(Category.BELANJA.key, 8_999_000, today, main, "Laptop bekas untuk skripsi")
        expense(Category.LAINNYA.key, 1, today, cash, "Nominal terkecil")
        expense(Category.HADIAH.key, 125_000, today, main, "Patungan kado ulang tahun Rani bareng teman satu kelas, sisanya dibayar minggu depan setelah kiriman masuk")
        expense(Category.KESEHATAN.key, 85_000, today, main, "")
    }

    /** Batas dihitung dari pemakaian sebenarnya supaya setiap status bajet pasti ada. */
    private suspend fun budgets(today: LocalDate, main: FundSource, coffee: String) {
        budgetAt(45, "Makan harian", Category.MAKANAN.key, today, main, BudgetPeriodType.WEEKLY, daily = true)
        budgetAt(88, "Jajan minuman", Category.MINUMAN.key, today)
        budgetAt(130, "Belanja bulanan", Category.BELANJA.key, today, main)
        budgetAt(100, "Ngopi", coffee, today)
        budgetAt(60, "Buku dan kursus", Category.PENDIDIKAN.key, today, period = BudgetPeriodType.YEARLY)
        budgets.add(
            BudgetInput("Hiburan", Category.HIBURAN.key, main, LimitType.VALUE, BigDecimal("0.10"), BudgetPeriodType.MONTHLY, repeat = true, dailyMode = false),
            today,
        )
        addBudget("Perlengkapan bulan lalu", Category.KEBUTUHAN_PRIBADI.key, 500_000, today.withDayOfMonth(1).minusMonths(1))
        addBudget("Obat bulan lalu", Category.KESEHATAN.key, 200_000, today.withDayOfMonth(1).minusDays(1))
        // Bajet tanpa pengulangan dari bulan lalu berpindah ke "Bajet selesai".
        budgets.refreshPeriods(today)
        addBudget("Darurat", Category.LAINNYA.key, 500_000, today)
    }

    private suspend fun budgetAt(
        percent: Int,
        name: String,
        category: String,
        today: LocalDate,
        source: FundSource? = null,
        period: BudgetPeriodType = BudgetPeriodType.MONTHLY,
        daily: Boolean = false,
    ) {
        val range = period.toPeriod().run { start(today)..end(today) }
        val used = db.transactionDao().getAll()
            .filter { it.type == TransactionType.EXPENSE && it.category == category && it.date in range }
            .sumOf { it.amount }
        budgets.add(
            BudgetInput(name, category, source, LimitType.RUPIAH, BigDecimal(used * 100 / percent), period, repeat = true, dailyMode = daily),
            today,
        )
    }

    private suspend fun addBudget(name: String, category: String, limit: Long, today: LocalDate, source: FundSource? = null) =
        budgets.add(
            BudgetInput(name, category, source, LimitType.RUPIAH, BigDecimal(limit), BudgetPeriodType.MONTHLY, repeat = false, dailyMode = false),
            today,
        )

    private suspend fun bills(today: LocalDate, main: FundSource, gopay: FundSource) {
        val subscription = Category.LANGGANAN.key
        bills.add("Netflix", 65_000, BillingPeriod.MONTHLY, today.minusDays(3), subscription, gopay)
        bills.add("Spotify", 54_990, BillingPeriod.MONTHLY, today, subscription, main)
        bills.add("WiFi kos", 150_000, BillingPeriod.MONTHLY, today.plusDays(2), Category.PULSA_INTERNET.key, main)
        bills.add("Google One", 26_900, BillingPeriod.MONTHLY, today.plusDays(12), subscription, gopay)
        bills.add("Domain portofolio", 210_000, BillingPeriod.YEARLY, today.plusMonths(4), subscription, main)
        // Lebih besar dari saldo mana pun: untuk mencoba saldo tidak cukup.
        bills.add("Sewa ruko setahun", 250_000_000, BillingPeriod.YEARLY, today.plusDays(1), Category.SEWA.key, main)
    }

    private suspend fun customCategory(name: String, icon: Category, type: TransactionType, today: LocalDate): String {
        val existing = db.customCategoryDao().getAll().firstOrNull { it.name.equals(name, ignoreCase = true) && it.type == type }
        val id = existing?.id ?: db.customCategoryDao().insert(
            CustomCategoryEntity(name = name, iconKey = icon.key, type = type, createdAt = today.atStartOfDay(zone).toInstant().toEpochMilli()),
        )
        return Category.custom(id, name, icon, type).key
    }

    private suspend fun expense(
        category: String,
        amount: Long,
        day: LocalDate,
        source: FundSource,
        note: String,
        budgetId: Long? = null,
        input: InputSource = InputSource.MANUAL,
        items: List<TransactionItemEntity> = emptyList(),
    ) = add(TransactionType.EXPENSE, amount, day, source, note, category, budgetId = budgetId, input = input, items = items)

    private suspend fun transfer(amount: Long, day: LocalDate, from: FundSource, to: FundSource, note: String) =
        add(TransactionType.TRANSFER, amount, day, from, note, category = null, to = to)

    private suspend fun add(
        type: TransactionType,
        amount: Long,
        day: LocalDate,
        source: FundSource,
        note: String,
        category: String?,
        to: FundSource? = null,
        budgetId: Long? = null,
        input: InputSource = InputSource.MANUAL,
        items: List<TransactionItemEntity> = emptyList(),
    ) {
        transactions.add(
            TransactionEntity(
                type = type, amount = amount, date = day, recordedAt = 0, note = note, category = category,
                assetId = source.assetId, pocketId = source.pocketId, toAssetId = to?.assetId, toPocketId = to?.pocketId,
                inputSource = input, budgetId = budgetId,
            ),
            items,
        )
        added++
    }

    private fun samples(coffee: String) = listOf(
        Sample(Category.MAKANAN.key, "Nasi padang", 15_000..30_000),
        Sample(Category.MAKANAN.key, "Ayam geprek", 12_000..22_000),
        Sample(Category.MAKANAN.key, "Warteg", 10_000..20_000),
        Sample(Category.MAKANAN.key, "Bakso", 13_000..25_000),
        Sample(Category.MINUMAN.key, "Es teh", 3_000..8_000),
        Sample(Category.MINUMAN.key, "Boba", 15_000..28_000),
        Sample(Category.TRANSPORTASI.key, "Gojek ke kampus", 9_000..20_000),
        Sample(Category.TRANSPORTASI.key, "Gocar pulang malam", 22_000..45_000),
        Sample(Category.TRANSPORTASI.key, "Bensin", 20_000..35_000),
        Sample(Category.PULSA_INTERNET.key, "Paket data", 25_000..75_000),
        Sample(Category.KEBUTUHAN_PRIBADI.key, "Sabun dan sampo", 15_000..60_000),
        Sample(Category.HIBURAN.key, "Nonton bioskop", 35_000..60_000),
        Sample(Category.PENDIDIKAN.key, "Fotokopi dan print", 5_000..40_000),
        Sample(coffee, "Kopi susu", 18_000..32_000),
    )

    private companion object {
        const val MANDIRI = "Mandiri"
        val GROCERIES = listOf(
            "Beras 1 kg" to 16_500L, "Telur 1/2 kg" to 15_000L, "Mi instan" to 3_500L, "Minyak goreng" to 19_900L,
            "Susu UHT" to 7_200L, "Roti tawar" to 17_500L, "Sabun cuci" to 12_300L, "Tisu" to 9_800L,
            "Air galon" to 21_000L, "Biskuit" to 8_900L,
        )
    }
}
