# Fase 3 (Logika, Repository, Firebase & AI) RupiKu — Implementation Plan

> **For agentic workers:** Kerjakan per task secara berurutan setelah pemilik proyek menyetujui rencana ini (superpowers:executing-plans atau superpowers:subagent-driven-development). Langkah memakai checkbox (`- [x]`) untuk pelacakan.

**Goal:** Semua aturan bisnis RupiKu berjalan dan teruji di luar UI: saldo tidak pernah minus, bajet dan tagihan berganti periode dengan benar, laporan terhitung, chatbot dan input pintar punya jalur Gemini sekaligus jalur offline, dan login Google siap dipakai ViewModel di Fase 4.

**Architecture:** `domain/` dan `ai/` berisi logika murni yang diuji dengan JUnit. `data/repository/` membungkus DAO; setiap perubahan saldo melewati `BalanceLedger` di dalam satu transaksi Room. Gemini dan Firebase Auth berada di belakang interface, sehingga semua task selain 11 dan 12 tidak membutuhkan Firebase.

**Tech Stack:** Room 2.8.5, DataStore 1.3.0, Coroutines, Firebase BoM 34.19.0 (`firebase-auth`, `firebase-ai`, `firebase-appcheck-debug`), Credential Manager 1.3.0, googleid 1.1.1, `org.json` (bawaan Android; artefak JVM hanya untuk unit test).

**Spec:** [2026-12-15-rupiku-android-design.md](../specs/2026-12-15-rupiku-android-design.md) §4.2, §4.3, §5, §7, §10–12 dan [DECISIONS.md](../../DECISIONS.md) §2–6, §8, §9.

## Global Constraints

- Urutan acuan: `DECISIONS.md` > PRD > lembar kerja > spec. Nama class lembar kerja dipakai persis.
- Uang `Long` Rupiah. Saldo kantong dan Tak dialokasikan tidak boleh minus. Pindah dana bukan pengeluaran atau pemasukan.
- Paket `domain/`, `data/`, dan `ai/` tidak boleh meng-import `ui/`.
- Ke Gemini tidak dikirim nama aset, nama kantong, nama bajet, catatan, email, atau label kategori kustom (FR-034). Input pintar hanya mengirim transkrip atau gambar struk yang sedang dipindai.
- Kuota: chat 20/hari, input pintar 30/hari.
- `CancellationException` selalu dilempar ulang, tidak boleh dianggap "Gemini gagal".
- `google-services.json` tidak di-commit. Tidak ada kunci di kode.
- Logika domain ditulis dengan TDD. Cakupan 80% untuk `domain`, `ai` (selain Gemini), dan `data`.
- Commit `<type>: <deskripsi>`, tanpa `Co-Authored-By` atau atribusi AI.
- **Di luar cakupan:** ViewModel dan perubahan perilaku layar, kamera/mikrofon/izin, file struk, ekspor dan hapus semua data (Fase 4); worker, notifikasi, badge (Fase 5).

## Keputusan rencana ini (mohon dicek)

1. **Kategori pemasukan disimpan** (`transactions.category` = kunci kategori). `null` hanya untuk pindah dana. Spec §4.1 masih menyebut `null` untuk pemasukan dan dibetulkan di Task 1.
2. **`FundSource` pindah** dari `ui/model` ke `domain`, karena ledger dan repository memakainya.
3. **Tidak ada** hapus/ubah aset serta ubah/hapus langganan, karena belum ada alurnya di UI. Tombol "Ubah aset" di Detail aset sudah tampil, tetapi belum melakukan apa pun.
4. **Bajet value yang diedit** menghitung ulang batas hanya jika jenis batas, nilai, sumber dana, atau periodenya berubah. Mengganti nama tidak mengubah batas yang sudah dibekukan.
5. **Jawaban chatbot disimpan sebagai JSON** di kolom `chat_messages.text`, supaya simulasi, alasan, dan alternatif tampil lagi tanpa kolom baru.
6. **Sesi login dibaca dari `FirebaseAuth.currentUser` saja.** Firebase sudah menyimpannya di HP; salinan di DataStore (DECISIONS §6) bisa tidak sinkron.
7. **Jawaban offline juga mengurangi kuota** (spec §7.3 langkah 6). Pertanyaan balik soal harga tidak.
8. **Model Gemini `gemini-3.8-flash`**, versi Flash stabil terbaru di dokumentasi Firebase per 22 Desember 2026.
9. **Firebase BoM 34.19.0, bukan 35.3.0.** `firebase-auth` 25 di BoM 35 dibuat dengan metadata Kotlin 2.4 dan tidak bisa dibaca Kotlin 2.2.10 milik proyek.
10. **Aset dan kantong dibaca dengan satu query `@Transaction` + `@Relation`**, supaya saldo dan kantong tidak pernah tampil tidak sinkron. `AssetWithPockets` dan `BudgetWithUsage` ada di `data/db/entity`.
11. **Mengedit bajet yang sudah selesai mengaktifkannya lagi** di periode yang memuat hari ini, sama seperti perilaku form di Fase 1. Batas hasil hitungan saat menambah atau mengubah harus lebih dari 0; hanya pergantian periode yang boleh menghasilkan Rp0.

## File Structure

```
app/src/main/java/com/nucleus/rupiku/
├── domain/FundSource.kt                        dipindah dari ui/model
├── domain/subscription/DueDate.kt
├── domain/report/ReportCalculator.kt
├── data/balance/BalanceLedger.kt               + BalanceDelta
├── data/balance/InsufficientBalanceException.kt
├── data/repository/<Nama>Repository.kt         interface: Asset, Transaction, Budget, Subscription, Chat, Auth
├── data/repository/Room<Nama>Repository.kt     Asset, Transaction, Budget, Subscription, Chat
├── data/repository/CategoryRepository.kt       class (kategori kustom + urutan)
├── data/repository/FirebaseAuthRepository.kt
├── ai/AmountText.kt, CategoryKeywords.kt, SourceMatcher.kt
├── ai/PurchaseParser.kt, PurchaseSimulator.kt
├── ai/FinanceAssistant.kt, OfflineFinanceAssistant.kt, GeminiFinanceAssistant.kt
├── ai/TransactionDraftParser.kt, OfflineTransactionParser.kt, GeminiTransactionParser.kt, SmartTransactionParser.kt
└── AppContainer.kt
app/src/debug/…/AppCheck.kt, app/src/release/…/AppCheck.kt
app/src/test/…          domain, ai
app/src/androidTest/…   data/balance, data/repository
```

Perintah test yang dipakai berulang:

```bash
./gradlew testDebugUnitTest --tests '<kelas>'
```
```bash
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<kelas>
```

---

### Task 1: Fondasi domain

**Files:** Create `domain/FundSource.kt`, `domain/subscription/DueDate.kt`, `test/domain/subscription/DueDateTest.kt`. Modify `ui/model/UiModels.kt`, semua file yang meng-import `ui.model.FundSource`, `data/db/entity/TransactionEntity.kt` (komentar), spec §4.1 dan §5.

**Interfaces — Produces:**
- `data class FundSource(val assetId: Long, val pocketId: Long?)` di `com.nucleus.rupiku.domain`
- `DueDate.advance(date: LocalDate, period: BillingPeriod, dueDay: Int): LocalDate`

- [x] **Step 1: Test gagal**

```kotlin
class DueDateTest {
    @Test fun day31ReturnsAfterFebruary() {
        val feb = DueDate.advance(LocalDate.of(2027, 1, 31), BillingPeriod.MONTHLY, 31)
        assertEquals(LocalDate.of(2027, 2, 28), feb)
        assertEquals(LocalDate.of(2027, 3, 31), DueDate.advance(feb, BillingPeriod.MONTHLY, 31))
    }
    @Test fun leapDayYearly() {
        val next = DueDate.advance(LocalDate.of(2028, 2, 29), BillingPeriod.YEARLY, 29)
        assertEquals(LocalDate.of(2029, 2, 28), next)
    }
    @Test fun monthlyCrossesYear() =
        assertEquals(LocalDate.of(2027, 1, 10), DueDate.advance(LocalDate.of(2026, 12, 10), BillingPeriod.MONTHLY, 10))
}
```

- [x] **Step 2: Implementasi**, lalu `BillUi.followingDueDate()` cukup memanggil `DueDate.advance(nextDueDate, period, dueDay)`.

```kotlin
object DueDate {
    /** Maju satu periode; tanggal 29–31 memakai hari terakhir pada bulan pendek (DECISIONS §5). */
    fun advance(date: LocalDate, period: BillingPeriod, dueDay: Int): LocalDate {
        val next = if (period == BillingPeriod.MONTHLY) date.plusMonths(1) else date.plusYears(1)
        return next.withDayOfMonth(minOf(dueDay, next.lengthOfMonth()))
    }
}
```

- [x] **Step 3: Pindahkan `FundSource`** beserta KDoc-nya, ubah semua import. File di paket `ui.model` yang memakainya tanpa import perlu ditambah import.
- [x] **Step 4: Betulkan dokumen:** spec §4.1 (kategori pemasukan), spec §5 StreakCalculator (memakai `recorded_at`, angka 1 di hari ke-2, toleransi 1 hari), dan komentar `category` di `TransactionEntity`.
- [x] **Step 5:** Semua unit test PASS. Commit `refactor: pindahkan FundSource ke domain dan tambah DueDate`.

### Task 2: BalanceLedger

**Files:** Create `data/balance/BalanceLedger.kt`, `data/balance/InsufficientBalanceException.kt`, `androidTest/data/balance/BalanceLedgerTest.kt`.

**Interfaces — Produces:**
- `data class BalanceDelta(val source: FundSource, val amount: Long)`
- `fun TransactionEntity.balanceDeltas(): List<BalanceDelta>` dan `fun List<BalanceDelta>.undo(): List<BalanceDelta>`
- `class BalanceLedger(db: RupiKuDatabase) { suspend fun applyDeltas(deltas: List<BalanceDelta>); suspend fun requireValid(assetId: Long) }`
- `class InsufficientBalanceException(val source: FundSource, val shortfall: Long) : Exception()`

- [x] **Step 1: Test gagal** (Room in-memory; BCA 5.000.000 dengan kantong Utama 500.000, GoPay 300.000 tanpa kantong)

| Kasus | Harapan |
| --- | --- |
| Pengeluaran 200.000 dari Utama | BCA 4.800.000, Utama 300.000 |
| Pengeluaran 600.000 dari Utama | `InsufficientBalanceException(BCA/Utama, 100.000)`; semua saldo tetap |
| Pengeluaran 4.500.001 dari Tak dialokasikan BCA | exception dengan `pocketId = null`, kekurangan 1 |
| Pindah 100.000 Utama → Tak dialokasikan BCA | BCA tetap, Utama 400.000 |
| Pindah 400.000 GoPay → BCA | exception; BCA **tidak** bertambah (rollback) |
| `undo()` lalu efek baru dalam satu panggilan | hanya hasil akhir yang diperiksa |

- [x] **Step 2: Implementasi**

```kotlin
data class BalanceDelta(val source: FundSource, val amount: Long)

fun TransactionEntity.balanceDeltas(): List<BalanceDelta> {
    val from = FundSource(assetId, pocketId)
    return when (type) {
        TransactionType.EXPENSE -> listOf(BalanceDelta(from, -amount))
        TransactionType.INCOME -> listOf(BalanceDelta(from, amount))
        TransactionType.TRANSFER -> listOf(
            BalanceDelta(from, -amount),
            BalanceDelta(FundSource(requireNotNull(toAssetId), toPocketId), amount),
        )
    }
}

fun List<BalanceDelta>.undo(): List<BalanceDelta> = map { it.copy(amount = -it.amount) }

/** Satu-satunya jalan mengubah saldo karena transaksi (spec §4.3). */
class BalanceLedger(private val db: RupiKuDatabase) {
    suspend fun applyDeltas(deltas: List<BalanceDelta>) = db.withTransaction {
        deltas.groupBy { it.source.assetId }.forEach { (assetId, changes) ->
            val asset = checkNotNull(db.assetDao().getById(assetId)) { "Aset $assetId tidak ada" }
            db.assetDao().updateBalance(assetId, asset.balance + changes.sumOf { it.amount })
            changes.filter { it.source.pocketId != null }.groupBy { it.source.pocketId!! }.forEach { (pocketId, list) ->
                val pocket = checkNotNull(db.pocketDao().getById(pocketId)) { "Kantong $pocketId tidak ada" }
                check(pocket.assetId == assetId) { "Kantong $pocketId bukan milik aset $assetId" }
                db.pocketDao().updateBalance(pocketId, pocket.balance + list.sumOf { it.amount })
            }
            requireValid(assetId)
        }
    }

    /** Melempar exception (dan membatalkan transaksi Room) jika kantong atau Tak dialokasikan minus. */
    suspend fun requireValid(assetId: Long) {
        val pockets = db.pocketDao().getByAsset(assetId)
        pockets.firstOrNull { it.balance < 0 }?.let {
            throw InsufficientBalanceException(FundSource(assetId, it.id), -it.balance)
        }
        val unallocated = checkNotNull(db.assetDao().getById(assetId)).balance - pockets.sumOf { it.balance }
        if (unallocated < 0) throw InsufficientBalanceException(FundSource(assetId, null), -unallocated)
    }
}
```

- [x] **Step 3:** Test PASS. Commit `feat: tambah BalanceLedger dengan rollback saldo minus`.

### Task 3: TransactionRepository

**Files:** Create `TransactionRepository.kt`, `RoomTransactionRepository.kt`, `androidTest/…/RoomTransactionRepositoryTest.kt`. Modify `TransactionDao.kt`.

**Interfaces — Produces:**

```kotlin
interface TransactionRepository {
    fun observeRange(start: LocalDate, end: LocalDate): Flow<List<TransactionEntity>>
    fun observeByAsset(assetId: Long): Flow<List<TransactionEntity>>
    fun observeAvailableYears(): Flow<List<Int>>
    /** Tanggal lokal `recorded_at` untuk StreakCalculator. */
    fun observeRecordedDates(): Flow<List<LocalDate>>
    suspend fun getById(id: Long): TransactionEntity?
    suspend fun add(transaction: TransactionEntity): Long
    suspend fun update(transaction: TransactionEntity)
    suspend fun delete(id: Long)
}
class RoomTransactionRepository(db: RupiKuDatabase, ledger: BalanceLedger, clock: Clock = Clock.systemDefaultZone())
```

- [x] **Step 1: DAO baru:** `observeRecordedAt(): Flow<List<Long>>` (`SELECT recorded_at FROM transactions`) dan `observeByAsset(assetId)` (`WHERE asset_id = :assetId OR to_asset_id = :assetId ORDER BY date DESC, id DESC`). `observeByMonth` sudah menerima rentang bebas dan dipakai untuk `observeRange`.
- [x] **Step 2: Test gagal:** tambah mengubah saldo dan mengisi `recorded_at` dari `clock`; ubah nominal 200.000 → 50.000 mengembalikan 150.000; ubah kantong memindahkan efeknya; ubah **tidak** mengganti `recorded_at` dan `input_source`; hapus pemasukan yang uangnya sudah dipakai ditolak dan barisnya tetap ada; hapus pindah dana membalik kedua sisi; nominal 0, kategori kosong pada pengeluaran/pemasukan, dan pindah dana ke sumber yang sama melempar `IllegalArgumentException`; `recorded_at` pukul 23.59 dan 00.01 WIB menjadi dua tanggal berbeda.
- [x] **Step 3: Implementasi inti**

```kotlin
override suspend fun add(transaction: TransactionEntity): Long {
    validate(transaction)
    return db.withTransaction {
        ledger.applyDeltas(transaction.balanceDeltas())
        dao.insert(transaction.copy(id = 0, recordedAt = clock.millis()))
    }
}

override suspend fun update(transaction: TransactionEntity) {
    validate(transaction)
    db.withTransaction {
        val old = checkNotNull(dao.getById(transaction.id)) { "Transaksi ${transaction.id} tidak ada" }
        ledger.applyDeltas(old.balanceDeltas().undo() + transaction.balanceDeltas())
        dao.update(transaction.copy(recordedAt = old.recordedAt, inputSource = old.inputSource))
    }
}

override suspend fun delete(id: Long) = db.withTransaction {
    val old = dao.getById(id) ?: return@withTransaction
    ledger.applyDeltas(old.balanceDeltas().undo())
    dao.delete(old)
}

private fun validate(t: TransactionEntity) {
    require(t.amount > 0) { "Nominal harus lebih dari 0" }
    if (t.type == TransactionType.TRANSFER) {
        require(t.toAssetId != null && (t.toAssetId != t.assetId || t.toPocketId != t.pocketId)) { "Tujuan harus berbeda" }
    } else {
        require(t.category != null) { "Kategori wajib diisi" }
    }
}
```

- [x] **Step 4:** Test PASS. Commit `feat: tambah TransactionRepository`.

### Task 4: AssetRepository

**Files:** Create `AssetRepository.kt`, `RoomAssetRepository.kt`, `androidTest/…/RoomAssetRepositoryTest.kt`.

**Interfaces — Produces:**

```kotlin
data class AssetWithPockets(
    @Embedded val asset: AssetEntity,
    @Relation(parentColumn = "id", entityColumn = "asset_id") val pockets: List<PocketEntity>,
) {
    val unallocated: Long get() = asset.balance - pockets.sumOf { it.balance }
}
/** [id] null untuk kantong baru. */
data class PocketInput(val id: Long?, val name: String, val balance: Long)

interface AssetRepository {
    fun observeAssets(): Flow<List<AssetWithPockets>>
    suspend fun addAsset(name: String, provider: String, source: String, balance: Long): Long
    /** Menyimpan seluruh isi Atur kantong; kantong yang tidak ada di [pockets] dihapus. */
    suspend fun savePockets(assetId: Long, pockets: List<PocketInput>)
    /** Saldo kantong, atau bagian Tak dialokasikan jika pocketId null. */
    suspend fun balanceOf(source: FundSource): Long
}
```

- [x] **Step 1: Test gagal:** `addAsset` mengembalikan id dan semua saldo Tak dialokasikan; `savePockets` menambah, mengubah, dan menghapus dalam satu simpan tanpa mengubah saldo aset; total kantong melebihi aset ditolak tanpa perubahan apa pun; kantong yang dihapus mengubah referensi transaksi, bajet, dan langganan menjadi `null`; id kantong milik aset lain ditolak; nama kosong atau saldo minus ditolak.
- [x] **Step 2: Implementasi:** `observeAssets` memakai query baru `AssetDao.observeWithPockets()` (keputusan 10). `savePockets` di dalam `withTransaction`: untuk setiap kantong terhapus panggil `transactionDao.clearPocketReferences`, `budgetDao.clearSourcePocket`, `subscriptionDao.clearPocketReferences`, lalu `pocketDao.delete`; simpan sisanya; akhiri dengan `ledger.requireValid(assetId)`.
- [x] **Step 3:** Test PASS. Commit `feat: tambah AssetRepository`.

### Task 5: BudgetRepository

**Files:** Create `BudgetRepository.kt`, `RoomBudgetRepository.kt`, `androidTest/…/RoomBudgetRepositoryTest.kt`. Modify `BudgetDao.kt`.

**Interfaces — Consumes:** `AssetRepository.balanceOf`. **Produces:**

```kotlin
data class BudgetWithUsage(@Embedded val budget: BudgetEntity, val used: Long)

data class BudgetInput(
    val name: String, val category: String, val source: FundSource?,
    val limitType: LimitType, val limitValue: BigDecimal,
    val period: BudgetPeriodType, val repeat: Boolean, val dailyMode: Boolean,
)

interface BudgetRepository {
    fun observeBudgets(): Flow<List<BudgetWithUsage>>
    suspend fun add(input: BudgetInput, today: LocalDate): Long
    suspend fun update(id: Long, input: BudgetInput, today: LocalDate)
    suspend fun delete(id: Long)
    suspend fun refreshPeriods(today: LocalDate)
    /** Sumber dana bajet aktif pertama di kategori itu yang punya sumber (FR-006). */
    suspend fun sourceForCategory(category: String): FundSource?
}
```

- [x] **Step 1: Query pemakaian** (FR-026; ikut berubah saat transaksi berubah)

```kotlin
@Query(
    "SELECT b.*, COALESCE(SUM(t.amount), 0) AS used FROM budgets b " +
        "LEFT JOIN transactions t ON t.type = 'EXPENSE' AND t.category = b.category " +
        "AND t.date BETWEEN b.start_date AND b.end_date " +
        "GROUP BY b.id ORDER BY b.finished ASC, b.id ASC",
)
fun observeWithUsage(): Flow<List<BudgetWithUsage>>
```

- [x] **Step 2: Test gagal**

| Kasus | Harapan |
| --- | --- |
| Value 0,25 × Utama 2.000.000, dibuat 14 Des 2026, bulanan | batas 500.000; 1–31 Des |
| Dua bajet Makanan (mingguan, bulanan) | pemakaian dihitung per rentang masing-masing, dari kantong mana pun |
| Pemasukan dan pindah dana | tidak dihitung |
| `refreshPeriods(5 Jan 2027)`, Ulangi, value, saldo kini 1.000.000 | 1–31 Jan 2027, batas 250.000, pemakaian 0 |
| `refreshPeriods` setelah 3 bulan tidak dibuka | langsung ke periode yang memuat hari ini |
| `refreshPeriods`, tanpa Ulangi | `finished = true`, tanggal tetap |
| `refreshPeriods` dua kali | hasil sama |
| Ubah nama setelah saldo sumber berubah | batas tetap |
| Value tanpa sumber dana, nama kosong, batas ≤ 0 | `IllegalArgumentException` |

- [x] **Step 3: Implementasi inti**

```kotlin
override suspend fun refreshPeriods(today: LocalDate) = db.withTransaction {
    dao.getActive().filter { today > it.endDate }.forEach { budget ->
        val renewed = if (budget.repeat) {
            val period = budget.period.toPeriod()
            budget.copy(startDate = period.start(today), endDate = period.end(today), limitAmount = limitOf(budget))
        } else {
            budget.copy(finished = true)
        }
        dao.update(renewed)
    }
}

private suspend fun limitOf(b: BudgetEntity): Long = when (b.limitType) {
    LimitType.RUPIAH -> b.limitValue.toLong()
    LimitType.VALUE -> BudgetCalculator.limitFromValue(
        b.limitValue,
        assets.balanceOf(FundSource(requireNotNull(b.sourceAssetId), b.sourcePocketId)),
    )
}
```

Saat periode baru dimulai dan saldo sumbernya Rp0, batas menjadi Rp0; bajet tidak dihapus.

- [x] **Step 4:** Test PASS. Commit `feat: tambah BudgetRepository dan pergantian periode`.

### Task 6: SubscriptionRepository

**Files:** Create `SubscriptionRepository.kt`, `RoomSubscriptionRepository.kt`, `androidTest/…/RoomSubscriptionRepositoryTest.kt`.

**Interfaces — Consumes:** `TransactionRepository.add`, `DueDate.advance`. **Produces:**

```kotlin
interface SubscriptionRepository {
    fun observeAll(): Flow<List<SubscriptionEntity>>
    /** Jatuh tempo sampai akhir bulan [today], termasuk yang terlewat (FR-031). */
    fun observeUnpaid(today: LocalDate): Flow<List<SubscriptionEntity>>
    suspend fun add(name: String, amount: Long, period: BillingPeriod, dueDate: LocalDate, category: String, source: FundSource): Long
    /** [source] bisa berbeda dari sumber bawaan; tagihan berikutnya tetap memakai sumber bawaan. */
    suspend fun pay(id: Long, source: FundSource, today: LocalDate): Long
}
```

- [x] **Step 1: Test gagal:** bayar mencatat pengeluaran berkategori langganan dengan catatan nama tagihan dan memajukan jatuh tempo; saldo kurang membuat jatuh tempo **dan** transaksi tidak berubah; jatuh tempo 31 Jan → 28 Feb → 31 Mar; tagihan terlewat dua bulan maju satu periode per pembayaran; nama kosong dan total ≤ 0 ditolak.
- [x] **Step 2: Implementasi inti**

```kotlin
override suspend fun pay(id: Long, source: FundSource, today: LocalDate): Long = db.withTransaction {
    val bill = checkNotNull(dao.getById(id)) { "Langganan $id tidak ada" }
    val transactionId = transactions.add(
        TransactionEntity(
            type = TransactionType.EXPENSE, amount = bill.amount, date = today, recordedAt = 0,
            note = bill.name, category = bill.category, assetId = source.assetId, pocketId = source.pocketId,
        ),
    )
    dao.update(bill.copy(nextDueDate = DueDate.advance(bill.nextDueDate, bill.period, bill.dueDay)))
    transactionId
}
```

- [x] **Step 3:** Test PASS. Commit `feat: tambah SubscriptionRepository dan pembayaran tagihan`.

### Task 7: CategoryRepository dan ReportCalculator

**Files:** Create `CategoryRepository.kt`, `domain/report/ReportCalculator.kt`, `test/domain/report/ReportCalculatorTest.kt`, `androidTest/…/CategoryRepositoryTest.kt`.

**Interfaces — Produces:**

```kotlin
class CategoryRepository(private val dao: CustomCategoryDao, private val prefs: UserPreferencesRepository, private val clock: Clock) {
    val custom: Flow<List<Category>>
    val order: Flow<List<String>>
    /** Melempar IllegalArgumentException jika Category.validateCustomName menolak nama. */
    suspend fun add(name: String, icon: Category, type: TransactionType): Category
    suspend fun saveOrder(keys: List<String>)
}

data class DateRange(val start: LocalDate, val end: LocalDate)
data class ReportSlice<K>(val key: K, val amount: Long, val percent: Int)
data class Report<K>(val total: Long, val previousTotal: Long, val slices: List<ReportSlice<K>>)

object ReportCalculator {
    fun month(period: YearMonth): DateRange
    /** Minggu yang memuat hari ini, atau minggu terakhir pada bulan lampau yang dipilih. */
    fun week(period: YearMonth, today: LocalDate): DateRange
    fun previousMonth(period: YearMonth): DateRange
    fun previousWeek(range: DateRange): DateRange
    /** K = kunci kategori untuk pengeluaran, id aset untuk pemasukan. */
    fun <K> summarize(current: List<Pair<K, Long>>, previousTotal: Long): Report<K>
}
```

- [x] **Step 1: Test gagal:** irisan digabung per kunci dan diurutkan dari terbesar; daftar kosong menghasilkan total 0 tanpa pembagian nol; minggu 14 Des 2026 = 14–20 Des dan sebelumnya 7–13 Des; minggu pada bulan lampau Nov 2026 = 30 Nov–6 Des; bulan sebelum Jan 2027 = Des 2026. Kategori: nama kembar beda huruf besar ditolak, ikon dipulihkan dari `icon_key`, `icon_key` tak dikenal memakai ikon Lainnya, reset urutan mengosongkan daftar.
- [x] **Step 2: Implementasi** `summarize`: `groupBy` kunci, `sumOf`, urutkan menurun, `percent = (amount * 100.0 / total).roundToInt()`. Rentang minggu memakai `WeeklyPeriod`, rentang bulan memakai `MonthlyPeriod`.
- [x] **Step 3:** Test PASS. Commit `feat: tambah ReportCalculator dan CategoryRepository`.

### Task 8: Parser teks offline

**Files:** Create `ai/AmountText.kt`, `ai/CategoryKeywords.kt`, `ai/SourceMatcher.kt`, `ai/PurchaseParser.kt`, `ai/TransactionDraftParser.kt`, `ai/OfflineTransactionParser.kt`, dan test JVM masing-masing.

**Interfaces — Produces:**

```kotlin
object AmountText { fun parse(text: String): Long? }
object CategoryKeywords { fun find(text: String, type: TransactionType): Category? }

data class NamedSource(val source: FundSource, val assetName: String, val pocketName: String?)
object SourceMatcher {
    fun find(text: String, sources: List<NamedSource>): NamedSource?
    /** Mengganti nama aset dan kantong dengan "sumber dana" sebelum teks dikirim ke Gemini. */
    fun redact(text: String, sources: List<NamedSource>): String
}

data class PurchaseQuery(val price: Long, val category: Category?)
object PurchaseParser { /** null jika harga tidak disebut */ fun parse(text: String): PurchaseQuery? }

data class TransactionDraft(
    val type: TransactionType, val category: Category?, val amount: Long?, val note: String,
    val date: LocalDate?, val sourceHint: String?, val receiptUri: String?, val inputSource: InputSource,
)
interface TransactionDraftParser {
    suspend fun parseVoice(transcript: String, today: LocalDate): TransactionDraft
    suspend fun parseReceipt(imageBytes: ByteArray, today: LocalDate): TransactionDraft
}
```

- [x] **Step 1: Test gagal untuk `AmountText`**

| Teks | Hasil |
| --- | --- |
| `sepatu 800rb`, `800 ribu`, `800k` | 800.000 |
| `1,2jt`, `1.2 juta` | 1.200.000 |
| `Rp800.000`, `Rp 800.000.` | 800.000 |
| `1 juta 500 ribu` | 1.500.000 |
| `beli 2 kopi 28 ribu` | 28.000 |
| `beli 2 kopi` | null |
| `sepatu 800000` | 800.000 |
| `Rp99999999999999999999` | null |

- [x] **Step 2: Implementasi `AmountText`**

```kotlin
object AmountText {
    private const val MIN_WITHOUT_UNIT = 1_000L
    private const val MAX_AMOUNT = 999_999_999_999L
    private val COMPOUND = Regex("""(\d+(?:[.,]\d+)?)\s*(?:jt|juta)\s+(\d{1,3})\s*(?:rb|ribu)\b""", RegexOption.IGNORE_CASE)
    private val AMOUNT = Regex("""(rp\.?\s*)?(\d+(?:[.,]\d+)*)\s*(rb|ribu|k|jt|juta)?\b""", RegexOption.IGNORE_CASE)

    fun parse(text: String): Long? {
        COMPOUND.find(text)?.let { m ->
            return valid(scaled(m.groupValues[1], 1_000_000) + scaled(m.groupValues[2], 1_000))
        }
        val found = AMOUNT.findAll(text).mapNotNull { m ->
            val (prefix, number, unit) = m.destructured
            val value = when (unit.lowercase()) {
                "rb", "ribu", "k" -> scaled(number, 1_000)
                "jt", "juta" -> scaled(number, 1_000_000)
                else -> number.filter(Char::isDigit).toBigDecimal()
            }
            valid(value)?.let { (prefix.isNotEmpty() || unit.isNotEmpty()) to it }
        }.toList()
        return found.filter { it.first }.maxOfOrNull { it.second }
            ?: found.map { it.second }.filter { it >= MIN_WITHOUT_UNIT }.maxOrNull()
    }

    private fun scaled(number: String, factor: Int): BigDecimal =
        number.replace(',', '.').toBigDecimalOrNull()?.multiply(factor.toBigDecimal()) ?: BigDecimal.ZERO

    private fun valid(value: BigDecimal): Long? =
        value.takeIf { it > BigDecimal.ZERO && it <= MAX_AMOUNT.toBigDecimal() }?.toLong()
}
```

- [x] **Step 3: Test dan implementasi sisanya.** Kata dicocokkan utuh, bukan potongan ("air" tidak cocok dengan "pairing"). Kata kunci: Makanan (makan, nasi, ayam, bakso, sarapan), Minuman (minum, kopi, teh, jus, boba), Transportasi (ojek, gojek, grab, bensin, parkir, bus, kereta), Belanja (sepatu, baju, tas, celana, keyboard, hp, laptop), Pulsa & Internet (pulsa, kuota, wifi, internet), Kebutuhan Pribadi (sabun, sampo, skincare), Hiburan (film, bioskop, game, konser), Langganan (spotify, netflix, langganan), Listrik (listrik, token), Air (pdam, air), Kesehatan (obat, dokter, vitamin), Pendidikan (buku, kuliah, kursus, ukt), Sewa (kos, kost, sewa), Keluarga (keluarga, orang tua), Hadiah (hadiah, kado); pemasukan: Gaji (gaji, freelance, honor), Investasi (dividen, investasi), Bunga (bunga), Cashback (cashback). Saat dua kategori cocok, kata yang muncul lebih dulu yang dipakai.

`OfflineTransactionParser.parseVoice`: jenis INCOME jika ada `gaji|terima|dapat|masuk|cashback|dividen`, TRANSFER jika ada `pindah|top up|topup`, selain itu EXPENSE; tanggal `kemarin` = kemarin, selain itu hari ini; `sourceHint` = teks setelah `pakai|dari|lewat|via`; catatan = transkrip. `"Beli kopi susu 28 ribu pakai GoPay"` → EXPENSE, Minuman, 28.000, hint `GoPay`. `parseReceipt` mengembalikan draft `RECEIPT` dengan nominal `null`, sehingga layar meminta isi manual.

`SourceMatcher.find`: nama aset **dan** kantong > nama aset saja > nama kantong saja jika hanya satu yang cocok; ragu berarti `null`.

- [x] **Step 4:** Test PASS. Commit `feat: tambah parser nominal, kategori, dan transaksi offline`.

### Task 9: Simulasi dan asisten offline

**Files:** Create `ai/PurchaseSimulator.kt`, `ai/FinanceAssistant.kt`, `ai/OfflineFinanceAssistant.kt`, test JVM. `org.json` untuk unit test sudah ada di `testImplementation`.

**Interfaces — Produces:**

```kotlin
data class BudgetSnapshot(val limit: Long, val used: Long, val remainingDays: Int)
data class PurchaseContext(val balance: Long, val unpaidBills: Long, val budgets: List<BudgetSnapshot>)
data class BudgetImpact(val remainingBefore: Long, val remainingAfter: Long, val dailyBefore: Long, val dailyAfter: Long, val percentAfter: Double)
data class PurchaseSimulation(
    val price: Long, val balanceBefore: Long, val balanceAfter: Long,
    val unpaidBills: Long, val balanceAfterBills: Long, val budgets: List<BudgetImpact>,
)
object PurchaseSimulator { fun simulate(price: Long, context: PurchaseContext): PurchaseSimulation }

enum class PurchaseDecision(val label: String) {
    SAFE("Aman"), CAUTION("Aman dengan catatan"), RISKY("Bisa, tapi berisiko"), NOT_ENOUGH("Saldo belum cukup")
}
data class FinanceAdvice(val decision: PurchaseDecision, val reasons: List<String>, val alternatives: List<String>)
interface FinanceAssistant {
    /** [question] sudah disamarkan lewat SourceMatcher.redact. */
    suspend fun advise(question: String, simulation: PurchaseSimulation): FinanceAdvice
}
```

- [x] **Step 1: Test gagal**

| Kasus | Keputusan |
| --- | --- |
| Harga 800.000, saldo 1.975.000, tagihan 35.000, bajet 430.000/350.000 | RISKY; setelah beli 1.175.000, setelah tagihan 1.140.000 |
| Harga melebihi saldo | NOT_ENOUGH |
| Cukup, tetapi minus setelah tagihan | RISKY |
| Bajet menjadi 80–100% | CAUTION |
| Tanpa bajet, saldo longgar | SAFE, tanpa kalimat bajet |

- [x] **Step 2: Implementasi.** Urutan aturan: `balanceAfter < 0` → NOT_ENOUGH, lalu `balanceAfterBills < 0 || percentAfter > 100` → RISKY, lalu `percentAfter >= 80` → CAUTION, selain itu SAFE. Aturan ini berada di `fun PurchaseSimulation.ruleDecision()` agar dipakai juga oleh Task 11. Persen memakai `BudgetCalculator.usedPercent`, jatah memakai `dailyAllowance`, angka di kalimat memakai `toRupiah()`.
- [x] **Step 3:** Test PASS. Commit `feat: tambah simulasi pembelian dan asisten offline`.

### Task 10: ChatRepository dan input pintar

**Files:** Create `ChatRepository.kt`, `RoomChatRepository.kt`, `ai/SmartTransactionParser.kt`, `androidTest/…/RoomChatRepositoryTest.kt`, `test/ai/SmartTransactionParserTest.kt`.

**Interfaces — Produces:**

```kotlin
data class SimulationRow(val label: String, val value: String)
data class ChatAnswer(
    val text: String = "", val simulation: List<SimulationRow> = emptyList(),
    val advice: FinanceAdvice? = null, val isOffline: Boolean = false,
) { fun toJson(): String; companion object { fun fromJson(json: String): ChatAnswer } }

enum class ChatResult { ANSWERED, NEEDS_PRICE, QUOTA_EXHAUSTED }
interface ChatRepository {
    fun observeMessages(): Flow<List<ChatMessageEntity>>
    suspend fun ask(question: String, today: LocalDate): ChatResult
}

/** Gemini jika kuota tersisa, selain itu atau saat gagal memakai parser offline. */
class SmartTransactionParser(gemini: TransactionDraftParser, offline: TransactionDraftParser, prefs: UserPreferencesRepository) : TransactionDraftParser
```

- [x] **Step 1: Test gagal** (asisten palsu): alur normal menyimpan dua pesan dan kuota menjadi 1; pertanyaan ke-21 → `QUOTA_EXHAUSTED` tanpa pesan baru; tanpa harga → pertanyaan balik dan kuota tetap 0; lalu `"800rb"` digabung dengan pertanyaan sebelumnya; asisten melempar error atau lewat 20 detik → jawaban offline dengan `isOffline = true`; pembatalan coroutine tidak menghasilkan jawaban offline; teks yang diterima asisten tidak memuat "BCA" atau "Utama"; JSON bolak-balik utuh. Input pintar: kuota habis tidak memanggil Gemini; Gemini gagal memakai offline; kuota hanya bertambah jika Gemini berhasil.
- [x] **Step 2: Implementasi `ask`:** cek kuota → `PurchaseParser` (gabungkan dengan pertanyaan pengguna sebelumnya jika pesan terakhir asisten adalah pertanyaan harga) → tentukan sumber: disebut di pertanyaan > sumber bajet kategori > semua saldo → bangun `PurchaseContext` (tagihan belum dibayar dari sumber itu saja, atau semua jika sumber tidak diketahui) → `withTimeout(20_000)` ke asisten utama dengan teks tersamar → simpan pesan dan naikkan kuota. Baris simulasi boleh memuat nama aset karena hanya disimpan di HP.

`TimeoutCancellationException` adalah turunan `CancellationException`, jadi harus ditangkap lebih dulu:

```kotlin
val (advice, isOffline) = try {
    withTimeout(GEMINI_TIMEOUT_MS) { assistant.advise(safeQuestion, simulation) } to false
} catch (e: TimeoutCancellationException) {
    offline.advise(safeQuestion, simulation) to true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w(TAG, "Gemini gagal, memakai jawaban offline", e)
    offline.advise(safeQuestion, simulation) to true
}
```

- [x] **Step 3:** Test PASS. Commit `feat: tambah ChatRepository dan fallback input pintar`.

### Task 11: Gemini lewat Firebase AI Logic

**Prasyarat pemilik proyek:** AI Logic aktif dengan Gemini Developer API.

**Files:** Create `ai/GeminiFinanceAssistant.kt`, `ai/GeminiTransactionParser.kt`, `src/debug/…/AppCheck.kt`, `src/release/…/AppCheck.kt`, `test/ai/GeminiMappingTest.kt`. Modify `RupiKuApplication.kt`.

- [x] **Step 1: Dependensi** Firebase, Credential Manager, dan `org.json` untuk Task 9, 11, dan 12 sudah ada di version catalog.
- [x] **Step 2: App Check.** Konsol Firebase otomatis mewajibkan App Check untuk AI Logic. Varian debug memasang `DebugAppCheckProviderFactory`; token dari logcat didaftarkan pemilik proyek di konsol **untuk setiap HP atau emulator**. Varian release berisi fungsi kosong, sehingga chatbot memakai jawaban offline sampai Play Integrity disiapkan.
- [x] **Step 3: Test gagal untuk pemetaan JSON** (`internal fun parseAdvice(json, simulation)`, `internal fun parseDraft(json, today, inputSource)`): JSON sah; field opsional hilang; keputusan tak dikenal memakai `ruleDecision()`; `NOT_ENOUGH` dari aturan tidak bisa ditimpa Gemini; kunci kategori tak dikenal → `null`; tanggal rusak atau di masa depan → `null`; nominal ≤ 0 → `null`; bukan JSON melempar exception agar fallback berjalan.
- [x] **Step 4: Implementasi**

```kotlin
const val GEMINI_MODEL = "gemini-3.8-flash"

private val adviceSchema = Schema.obj(
    mapOf(
        "decision" to Schema.enumeration(PurchaseDecision.entries.map { it.name }),
        "reasons" to Schema.array(Schema.string()),
        "alternatives" to Schema.array(Schema.string()),
    ),
)
private val draftSchema = Schema.obj(
    mapOf(
        "type" to Schema.enumeration(TransactionType.entries.map { it.name }),
        "categoryKey" to Schema.enumeration(Category.entries.map { it.key }),
        "amount" to Schema.long(),
        "note" to Schema.string(),
        "date" to Schema.string(),
        "sourceHint" to Schema.string(),
    ),
    optionalProperties = listOf("categoryKey", "amount", "date", "sourceHint"),
)
private fun model(schema: Schema) = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
    modelName = GEMINI_MODEL,
    generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
    },
)
```

Prompt memuat angka simulasi, aturan "jangan menghitung ulang angka", dan bahasa Indonesia santai maksimal dua kalimat per alasan. Gambar struk dikecilkan ke sisi terpanjang 1024 px, JPEG 80%. Nama API dicek ulang terhadap SDK saat kompilasi.

- [ ] **Step 5:** Test pemetaan PASS dan satu percobaan sungguhan di emulator untuk chat, suara (teks), dan struk. Commit `feat: sambungkan Gemini lewat Firebase AI Logic`.

### Task 12: Login Google

**Prasyarat pemilik proyek (terpenuhi 22 Des 2026):** `google-services.json` memuat client OAuth, sehingga `R.string.default_web_client_id` terbentuk.

**Files:** Create `AuthRepository.kt`, `FirebaseAuthRepository.kt`, `test/data/repository/SignInErrorTest.kt`.

**Interfaces — Produces:**

```kotlin
data class AuthUser(val name: String, val email: String)
sealed interface SignInResult {
    data class Success(val user: AuthUser) : SignInResult
    data object Cancelled : SignInResult
    data class Failed(val message: String) : SignInResult
}
interface AuthRepository {
    val currentUser: AuthUser?
    /** [activity] dibutuhkan Credential Manager untuk menampilkan pilihan akun. */
    suspend fun signIn(activity: Activity): SignInResult
    suspend fun signOut()
}
```

- [x] **Step 1: Test gagal** untuk `internal fun signInResultFor(error: Exception): SignInResult`: dibatalkan pengguna → `Cancelled`; `FirebaseNetworkException` → pesan sambungkan internet; tidak ada akun Google → pesan tambah akun; selain itu → pesan umum tanpa isi error mentah.
- [x] **Step 2: Implementasi:** `GetGoogleIdOption` dengan `setServerClientId(default_web_client_id)` dan `setFilterByAuthorizedAccounts(false)` agar pengguna baru bisa memilih akun, `getCredential`, `GoogleIdTokenCredential.createFrom`, `signInWithCredential(...).await()`. `signOut`: `auth.signOut()` lalu `clearCredentialState`; kegagalan membersihkan kredensial dicatat di log dan tidak membatalkan keluar.
- [ ] **Step 3:** Login, tutup aplikasi, buka lagi (`currentUser` masih ada), dan keluar dicoba di emulator dengan Play Store; akun Google dimasukkan pemilik proyek. Commit `feat: tambah login Google lewat Firebase`.

### Task 13: AppContainer dan pemeriksaan akhir

- [x] **Step 1:** Daftarkan ledger, semua repository, asisten, dan parser di `AppContainer` sebagai `by lazy`. Perbarui KDoc-nya.
- [x] **Step 2:** Unit test, instrumented test, lint, dan `assembleDebug` lulus. Cakupan `domain`, `ai` (selain Gemini), dan `data` diukur; target 80%.
- [x] **Step 3:** `grep -rn 'import com.nucleus.rupiku.ui' app/src/main/java/com/nucleus/rupiku/{domain,data,ai}` tidak menghasilkan apa pun.
- [x] **Step 4:** Aplikasi dibuka di emulator; tampilan sama seperti akhir Fase 1.
- [x] **Step 5:** Perbarui Status di `AGENTS.md`. Commit `docs: tandai Fase 3 selesai`. Berhenti dan minta pemilik proyek memeriksa sebelum Fase 4.

## Catatan untuk Fase 4

- Mode tema (`ThemeModeSelected`) dan streak terbaik (`bestDays`) ada di UI, tetapi belum punya tempat penyimpanan di spec.
- Tombol "Ubah aset" di Detail aset belum punya alur di desain.
- `BudgetRepository.refreshPeriods(today)` harus dipanggil saat aplikasi dibuka, sebelum layar bajet dan chatbot membaca bajet.
- `ChatRepository.ask` dan tombol simpan tidak dikunci; ViewModel harus mencegah ketukan ganda selama proses berjalan.
- Keputusan Gemini tidak pernah lebih longgar dari `ruleDecision()`.
