package com.nucleus.rupiku.testdata

import androidx.room.withTransaction
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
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

private const val HISTORY_MONTHS = 1L
private const val STREAK_DAYS = 7L

/** Data contoh bulan ini dan bulan lalu lewat repository asli, jadi saldo dan pemakaian bajetnya konsisten. Hasilnya sama untuk tanggal yang sama. */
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

    // Tanpa onExpenseSaved: transaksi contoh tidak boleh memicu notifikasi bajet.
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

        val mandiri = assets.addAsset(MANDIRI, MANDIRI, AssetEntity.SOURCE_BANK, 6_000_000)
        assets.savePockets(
            mandiri,
            listOf(
                PocketInput(null, "Utama", 2_000_000),
                PocketInput(null, "Kos", 1_500_000),
                PocketInput(null, "Tabungan", 2_000_000),
            ),
        )
        val pockets = db.pocketDao().getByAsset(mandiri).associate { it.name to FundSource(mandiri, it.id) }
        val main = pockets.getValue("Utama")
        val gopay = FundSource(assets.addAsset("GoPay", "GoPay", AssetEntity.SOURCE_EWALLET, 400_000), null)
        val cash = FundSource(assets.addAsset("Dompet", "", AssetEntity.SOURCE_CASH, 300_000), null)

        // Dua bajet di satu kategori dibuat lebih dulu supaya pengeluarannya bisa langsung memilih.
        val rides = listOf("Gojek" to 400_000L, "Gocar" to 300_000L).associate { (name, limit) ->
            name to addBudget(name, Category.TRANSPORTASI.key, limit, today, source = gopay)
        }

        var day = today.minusMonths(HISTORY_MONTHS).withDayOfMonth(1)
        while (day <= today) {
            recordedOn = day
            monthly(day, pockets, gopay, cash)
            // Seminggu terakhir selalu terisi supaya streak berjalan.
            val count = if (day >= today.minusDays(STREAK_DAYS)) 1 else random.nextInt(2)
            // Hari ini memuat semua contoh supaya setiap bajet terpakai, juga di awal bulan.
            val picks = if (day == today) samples else List(count) { samples.random(random) }
            picks.forEach { sample ->
                val amount = random.nextInt(sample.prices.first / 500, sample.prices.last / 500 + 1) * 500L
                val source = listOf(gopay, cash).shuffled(random).firstOrNull { assets.balanceOf(it) >= amount } ?: main
                val ride = rides[sample.note.substringBefore(' ')].takeIf { day.year == today.year && day.month == today.month }
                val input = if (random.nextInt(8) == 0) InputSource.VOICE else InputSource.MANUAL
                expense(sample.category, amount, day, source, sample.note, ride, input)
            }
            if (day.dayOfWeek.value == 6 || day == today) groceries(day, main, random)
            day = day.plusDays(1)
        }
        recordedOn = today
        expense(Category.HADIAH.key, 125_000, today, main, "Patungan kado ulang tahun Rani bareng teman satu kelas, sisanya dibayar minggu depan setelah kiriman masuk")
        budgets(today, main)
        bills.add("Spotify", 54_990, BillingPeriod.MONTHLY, today.plusDays(2), Category.LANGGANAN.key, main)
        added
    }

    private suspend fun monthly(day: LocalDate, pockets: Map<String, FundSource>, gopay: FundSource, cash: FundSource) {
        val main = pockets.getValue("Utama")
        when (day.dayOfMonth) {
            1 -> {
                add(TransactionType.INCOME, 2_500_000, day, main, "Kiriman orang tua", Category.TRANSFER.key)
                transfer(1_100_000, day, main, pockets.getValue("Kos"), "Jatah kos")
                transfer(300_000, day, main, pockets.getValue("Tabungan"), "Nabung bulanan")
                transfer(300_000, day, main, gopay, "Isi saldo")
                transfer(200_000, day, main, cash, "Tarik tunai")
            }
            3 -> expense(Category.SEWA.key, 1_100_000, day, pockets.getValue("Kos"), "Kos bulanan")
            5 -> expense(Category.LISTRIK.key, 100_000, day, main, "Token listrik")
            25 -> add(TransactionType.INCOME, 1_000_000, day, main, "Gaji asisten lab", Category.GAJI.key)
            28 -> add(TransactionType.INCOME, 12_000, day, pockets.getValue("Tabungan"), "Bunga tabungan", Category.BUNGA.key)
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

    /** Batas dihitung dari pemakaian sebenarnya supaya setiap status bajet pasti ada. */
    private suspend fun budgets(today: LocalDate, main: FundSource) {
        budgetAt(45, "Makan harian", Category.MAKANAN.key, today, main, BudgetPeriodType.WEEKLY, daily = true)
        budgetAt(88, "Jajan minuman", Category.MINUMAN.key, today)
        budgetAt(130, "Belanja bulanan", Category.BELANJA.key, today, main)
        addBudget("Perlengkapan bulan lalu", Category.KEBUTUHAN_PRIBADI.key, 200_000, today.withDayOfMonth(1).minusMonths(1))
        // Bajet tanpa pengulangan dari bulan lalu berpindah ke "Bajet selesai".
        budgets.refreshPeriods(today)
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

    private val samples = listOf(
        Sample(Category.MAKANAN.key, "Nasi padang", 15_000..30_000),
        Sample(Category.MAKANAN.key, "Warteg", 10_000..20_000),
        Sample(Category.MINUMAN.key, "Kopi susu", 18_000..32_000),
        Sample(Category.TRANSPORTASI.key, "Gojek ke kampus", 9_000..20_000),
        Sample(Category.TRANSPORTASI.key, "Gocar pulang malam", 22_000..45_000),
        Sample(Category.PULSA_INTERNET.key, "Paket data", 25_000..75_000),
        Sample(Category.KEBUTUHAN_PRIBADI.key, "Sabun dan sampo", 15_000..60_000),
        Sample(Category.HIBURAN.key, "Nonton bioskop", 35_000..60_000),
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
