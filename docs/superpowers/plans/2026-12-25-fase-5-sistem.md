# Fase 5 (Sistem) RupiKu — Implementation Plan

> **For agentic workers:** Kerjakan per task setelah pemilik proyek menyetujui rencana ini (superpowers:subagent-driven-development atau superpowers:executing-plans). Langkah memakai checkbox (`- [ ]`) untuk pelacakan.

**Goal:** RupiKu memberi tahu saat bajet hampir habis atau terlampaui, mengingatkan pukul 19.00 agar streak tidak padam, dan memberi badge streak 3, 7, dan 30 hari.

**Architecture:** Aturan "perlu memberi tahu atau tidak" ada di kelas biasa yang bisa diuji (`BudgetAlertCheck`, `DailyReminderCheck`). Dua `CoroutineWorker` tipis hanya memanggilnya. `RoomTransactionRepository` memicu pemeriksaan bajet setelah pengeluaran tersimpan, jadi form transaksi dan pembayaran tagihan sama-sama tercakup.

**Tech Stack:** yang sudah ada, ditambah `androidx.work:work-runtime` dan `androidx.work:work-testing` 2.12.0 (minSdk dan compileSdk proyek sudah memenuhi).

**Spec:** [2026-12-15-rupiku-android-design.md](../specs/2026-12-15-rupiku-android-design.md) §8, §9, §11; [DECISIONS.md](../../DECISIONS.md); PRD FR-020, FR-021, FR-032, FR-033, FR-036, FR-037.

## Global Constraints

- Urutan acuan: `DECISIONS.md` > PRD > lembar kerja > spec.
- Nama worker persis: `BudgetAlertWorker`, `DailyReminderWorker`.
- Notifikasi bajet dilacak per `budget.id` + `start_date`, menyebut nama bajet, dan setiap level dikirim sekali per periode.
- Pengingat pukul **19.00**, hanya jika `StreakCalculator` memberi `needsReminderToday == true`.
- Kedua worker hanya mengirim jika toggle-nya di Lainnya aktif.
- `domain/` dan `data/` tidak boleh meng-import `ui/` atau `notification/`.
- `CancellationException` selalu dilempar ulang. Error dicatat dengan `logFailure`, tanpa isi data.
- Teks UI berbahasa Indonesia, mengikuti papan `NotifikasiF`.
- Test tidak boleh menyentuh database atau DataStore asli aplikasi.
- Commit `<type>: <deskripsi>`, tanpa atribusi AI.
- **Di luar cakupan:** notifikasi tagihan (statusnya dihitung saat layar dibuka), membuka halaman tertentu dari notifikasi, FR-024, Ubah aset, dan menampilkan foto struk.

## Keputusan rencana ini (mohon dicek)

1. **Izin notifikasi diminta sekali saat Beranda pertama kali terbuka.** Spec memintanya saat toggle dinyalakan, tetapi semua toggle sudah menyala sejak awal. Akibatnya, di Android 13+ izin tidak akan pernah diminta dan notifikasi tidak pernah muncul.
2. **Toggle di Lainnya tampil mati selama izin HP ditolak.** Menyalakannya meminta izin lagi. Jika HP menolak, muncul pesan "Nyalakan notifikasi RupiKu di Pengaturan HP dulu."
3. **Pengingat dijadwalkan ulang ke 19.00** setiap aplikasi dibuka dan setiap worker selesai. Tanpa ini jamnya bergeser sedikit demi sedikit. Android tetap bisa menundanya saat HP tidur.
4. **Papan `NotifikasiF` menulis 20.00; yang dipakai 19.00** sesuai DECISIONS. Judul pengingat mengikuti papan, isinya menyebut streak.
5. **Badge tampil sebagai satu baris di Detail streak**, karena belum ada layar yang menampilkannya. Badge yang sudah didapat tidak hilang walau transaksi lama dihapus. Tidak ada notifikasi badge.
6. **Mengetuk notifikasi membuka RupiKu seperti biasa**, belum langsung ke bajetnya.
7. **"Perapian animasi" berarti memeriksa animasi yang ada dan memperbaiki yang rusak**, bukan menambah animasi baru.

## Urutan

Task 1 → 2 → 3 → 4 berurutan. Task 5 butuh Task 2. Task 6 berdiri sendiri. Task 7 terakhir.

## Struktur file

| File | Isi |
| ----- | ----- |
| `domain/budget/BudgetAlert.kt` | Level peringatan bajet |
| `domain/ReminderTime.kt` | Waktu 19.00 berikutnya |
| `notification/Notifier.kt` | Channel, izin, dan pengiriman notifikasi |
| `notification/BudgetAlertWorker.kt` | `BudgetAlertCheck` dan worker-nya |
| `notification/DailyReminderWorker.kt` | `DailyReminderCheck` dan worker-nya |
| `notification/WorkScheduler.kt` | Memasang dan membatalkan pekerjaan |

Path relatif terhadap `app/src/main/java/com/nucleus/rupiku/`; `test/` dan `androidTest/` relatif terhadap paket yang sama di source set-nya.

**Menjalankan instrumented test.** Jangan memakai `connectedDebugAndroidTest`, karena menghapus aplikasi beserta datanya dari emulator. Pakai:

```bash
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class <kelas> com.nucleus.rupiku.test/androidx.test.runner.AndroidJUnitRunner
```

---

### Task 1: Aturan level bajet dan jam pengingat

**Files:**
- Create: `domain/budget/BudgetAlert.kt`, `domain/ReminderTime.kt`
- Test: `test/domain/budget/BudgetAlertLevelTest.kt`, `test/domain/ReminderTimeTest.kt`

**Interfaces — Produces:** `budgetAlertLevel(used: Long, limit: Long): Int`, `ALERT_NEAR = 80`, `ALERT_OVER = 100`, `REMINDER_HOUR = 19`, `nextReminderAt(now: ZonedDateTime): ZonedDateTime`.

- [ ] **Step 1: Test gagal**

```kotlin
package com.nucleus.rupiku.domain.budget

import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetAlertLevelTest {
    @Test
    fun `level mengikuti batas 80 dan lebih dari 100 persen`() {
        assertEquals(0, budgetAlertLevel(used = 79_999, limit = 100_000))
        assertEquals(ALERT_NEAR, budgetAlertLevel(used = 80_000, limit = 100_000))
        assertEquals(ALERT_NEAR, budgetAlertLevel(used = 100_000, limit = 100_000))
        assertEquals(ALERT_OVER, budgetAlertLevel(used = 100_001, limit = 100_000))
    }

    @Test
    fun `batas nol tidak memicu peringatan`() {
        assertEquals(0, budgetAlertLevel(used = 50_000, limit = 0))
    }
}
```

```kotlin
package com.nucleus.rupiku.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimeTest {
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, ZoneId.of("Asia/Jakarta"))

    @Test
    fun `sebelum jam 19 dijadwalkan hari ini`() = assertEquals(at(25, 19), nextReminderAt(at(25, 18, 59)))

    @Test
    fun `tepat atau setelah jam 19 dijadwalkan besok`() {
        assertEquals(at(26, 19), nextReminderAt(at(25, 19)))
        assertEquals(at(26, 19), nextReminderAt(at(25, 23, 30)))
    }
}
```

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest --tests '*BudgetAlertLevelTest' --tests '*ReminderTimeTest'` → gagal kompilasi (`Unresolved reference`).

- [ ] **Step 3: Implementasi**

```kotlin
package com.nucleus.rupiku.domain.budget

const val ALERT_NEAR = 80
const val ALERT_OVER = 100

/** 0 jika belum perlu peringatan (FR-032). Batasnya sama dengan status yang tampil di layar. */
fun budgetAlertLevel(used: Long, limit: Long): Int =
    when (BudgetCalculator.status(BudgetCalculator.usedPercent(used, limit))) {
        BudgetStatus.SAFE -> 0
        BudgetStatus.WARNING -> ALERT_NEAR
        BudgetStatus.OVER -> ALERT_OVER
    }
```

```kotlin
package com.nucleus.rupiku.domain

import java.time.LocalTime
import java.time.ZonedDateTime

const val REMINDER_HOUR = 19

fun nextReminderAt(now: ZonedDateTime): ZonedDateTime {
    val today = now.with(LocalTime.of(REMINDER_HOUR, 0))
    return if (today.isAfter(now)) today else today.plusDays(1)
}
```

- [ ] **Step 4:** Jalankan lagi perintah Step 2 → `BUILD SUCCESSFUL`.
- [ ] **Step 5:** `git add app && git commit -m "feat: tambah aturan level bajet dan jam pengingat"`

---

### Task 2: Pengiriman notifikasi

**Files:**
- Create: `notification/Notifier.kt`, `res/drawable/ic_notification.xml`
- Modify: `AndroidManifest.xml`, `gradle/libs.versions.toml`, `app/build.gradle.kts`

**Interfaces — Produces:** `NotificationTopic.BUDGET` dan `.REMINDER`, `notificationsAllowed(context: Context): Boolean`, `Notifier.send(topic, key, title, text): Boolean`, `SystemNotifier(context)`.

- [ ] **Step 1: Dependensi.** `libs.versions.toml`: `work = "2.12.0"` di `[versions]`, lalu di `[libraries]`:

```toml
androidx-work-runtime = { group = "androidx.work", name = "work-runtime", version.ref = "work" }
androidx-work-testing = { group = "androidx.work", name = "work-testing", version.ref = "work" }
```

`app/build.gradle.kts`: `implementation(libs.androidx.work.runtime)` dan `androidTestImplementation(libs.androidx.work.testing)`.

- [ ] **Step 2: Manifest dan ikon.** Tambahkan `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />` setelah `RECORD_AUDIO`. Ikon status bar harus satu warna (dompet):

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FFFFFFFF"
        android:fillType="evenOdd"
        android:pathData="M5,4h13a2,2 0,0 1,2 2v1h-7a3,3 0,0 0,-3 3v4a3,3 0,0 0,3 3h7v1a2,2 0,0 1,-2 2H5a2,2 0,0 1,-2 -2V6a2,2 0,0 1,2 -2zM13,9h8v6h-8a1,1 0,0 1,-1 -1v-4a1,1 0,0 1,1 -1zM16,10.7a1.3,1.3 0,1 0,0 2.6a1.3,1.3 0,1 0,0 -2.6z" />
</vector>
```

- [ ] **Step 3: `Notifier.kt`**

```kotlin
package com.nucleus.rupiku.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.nucleus.rupiku.MainActivity
import com.nucleus.rupiku.R

enum class NotificationTopic(val channelId: String, val label: String) {
    BUDGET("budget", "Peringatan bajet"),
    REMINDER("reminder", "Pengingat streak"),
}

/** ContextCompat juga menjawab untuk Android di bawah 13, yang belum punya izin ini. */
fun notificationsAllowed(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED &&
        NotificationManagerCompat.from(context).areNotificationsEnabled()

fun interface Notifier {
    /** False jika HP tidak mengizinkan, supaya pemanggil tidak menandainya terkirim. */
    fun send(topic: NotificationTopic, key: String, title: String, text: String): Boolean
}

class SystemNotifier(private val context: Context) : Notifier {
    override fun send(topic: NotificationTopic, key: String, title: String, text: String): Boolean {
        if (!notificationsAllowed(context)) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(topic.channelId, topic.label, NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, topic.channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(key, 0, notification)
        return true
    }
}
```

- [ ] **Step 4:** `./gradlew :app:assembleDebug :app:lintDebug` → `BUILD SUCCESSFUL`, tanpa peringatan `MissingPermission`.
- [ ] **Step 5:** `git add app gradle && git commit -m "feat: tambah pengiriman notifikasi"`

---

### Task 3: Peringatan bajet (FR-032)

**Files:**
- Create: `notification/BudgetAlertWorker.kt`, `notification/WorkScheduler.kt`
- Modify: `data/db/dao/BudgetDao.kt`, `data/repository/RoomTransactionRepository.kt`, `AppContainer.kt`
- Test: `androidTest/notification/BudgetAlertTest.kt`, `androidTest/data/repository/RoomTransactionRepositoryTest.kt`

**Interfaces:**
- Consumes: Task 1 dan 2.
- Produces: `BudgetDao.getActiveUsage(category)`, `BudgetAlertCheck.run(category)`, `CoroutineWorker.runCheck(block)`, `WorkScheduler.checkBudget(category)`, parameter terakhir `RoomTransactionRepository(onExpenseSaved: (String) -> Unit = {})`.

- [ ] **Step 1: Test gagal** `androidTest/notification/BudgetAlertTest.kt`:

```kotlin
package com.nucleus.rupiku.notification

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.BudgetInput
import com.nucleus.rupiku.data.repository.RoomAssetRepository
import com.nucleus.rupiku.data.repository.RoomBudgetRepository
import com.nucleus.rupiku.data.repository.RoomTransactionRepository
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class BudgetAlertTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefsFile = File(context.cacheDir, "alert_${UUID.randomUUID()}.preferences_pb")
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val today = LocalDate.of(2026, 12, 14)
    private val zone = ZoneId.of("Asia/Jakarta")
    private val clock = Clock.fixed(today.atTime(12, 0).atZone(zone).toInstant(), zone)
    private val sent = mutableListOf<String>()
    private var allowed = true

    private lateinit var db: RupiKuDatabase
    private lateinit var prefs: UserPreferencesRepository
    private lateinit var transactions: RoomTransactionRepository
    private lateinit var check: BudgetAlertCheck
    private var bca = 0L

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, RupiKuDatabase::class.java).build()
        prefs = UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = scope) { prefsFile })
        val ledger = BalanceLedger(db)
        val assets = RoomAssetRepository(db, ledger)
        val budgets = RoomBudgetRepository(db, assets)
        transactions = RoomTransactionRepository(db, ledger, clock)
        bca = assets.addAsset("BCA", "BCA", AssetEntity.SOURCE_BANK, 5_000_000)
        budgets.add(
            BudgetInput(
                name = "Makan",
                category = "makanan",
                source = null,
                limitType = LimitType.RUPIAH,
                limitValue = BigDecimal(200_000),
                period = BudgetPeriodType.MONTHLY,
                repeat = true,
                dailyMode = false,
            ),
            today,
        )
        check = BudgetAlertCheck(db, budgets, prefs, clock) { _, _, title, text ->
            if (allowed) sent += "$title|$text"
            allowed
        }
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        prefsFile.delete()
    }

    private suspend fun save(amount: Long, category: String = "makanan") {
        transactions.add(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = amount,
                date = today,
                recordedAt = 0,
                note = "",
                category = category,
                assetId = bca,
            ),
        )
    }

    private suspend fun spend(amount: Long, category: String = "makanan") {
        save(amount, category)
        check.run(category)
    }

    @Test
    fun setiapLevelDikirimSekaliPerPeriode() = runBlocking {
        spend(100_000)
        assertEquals(emptyList<String>(), sent)

        spend(70_000)
        spend(10_000)
        assertEquals(listOf("Bajet Makan hampir habis|Terpakai 85%, sisa Rp30.000."), sent)

        spend(40_000)
        spend(10_000)
        assertEquals("Bajet Makan terlampaui|Terpakai 110%, lebih Rp20.000.", sent.last())
        assertEquals(2, sent.size)
    }

    @Test
    fun kategoriLainTidakMemicu() = runBlocking {
        spend(190_000, category = "belanja")
        assertEquals(emptyList<String>(), sent)
    }

    @Test
    fun toggleMatiTidakMengirimDanBisaMenyusul() = runBlocking {
        prefs.setBudgetNearAlert(false)
        spend(170_000)
        assertEquals(emptyList<String>(), sent)

        prefs.setBudgetNearAlert(true)
        spend(1_000)
        assertEquals(1, sent.size)
    }

    @Test
    fun izinDitolakTidakDianggapTerkirim() = runBlocking {
        allowed = false
        spend(170_000)
        allowed = true
        spend(1_000)
        assertEquals(1, sent.size)
    }

    @Test
    fun workerMemeriksaKategoriDariInput() = runBlocking {
        save(170_000)
        val worker = TestListenableWorkerBuilder<BudgetAlertWorker>(context)
            .setInputData(workDataOf(BudgetAlertWorker.CATEGORY to "makanan"))
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker = BudgetAlertWorker(appContext, workerParameters, check)
            })
            .build()

        assertEquals(ListenableWorker.Result.success(), worker.doWork())
        assertEquals(1, sent.size)
    }
}
```

Di `RoomTransactionRepositoryTest`, memakai helper yang sudah ada di file itu:

```kotlin
@Test
fun onlySavedExpensesReportTheirCategory() = runTest {
    val reported = mutableListOf<String>()
    val repo = RoomTransactionRepository(db, BalanceLedger(db), onExpenseSaved = { reported += it })

    val id = repo.add(expense(1_000L))
    repo.update(expense(1_000L).copy(id = id, category = "belanja"))
    repo.add(income(1_000L))
    repo.delete(id)

    assertEquals(listOf("makan", "belanja"), reported)
}
```

- [ ] **Step 2:** `./gradlew :app:compileDebugAndroidTestKotlin` → gagal, `BudgetAlertCheck` belum ada.

- [ ] **Step 3: DAO dan repository.** Di `BudgetDao`:

```kotlin
    @Query(
        "SELECT b.*, COALESCE(SUM(t.amount), 0) AS used FROM budgets b " +
            "LEFT JOIN transactions t ON t.type = 'EXPENSE' AND t.category = b.category " +
            "AND t.date BETWEEN b.start_date AND b.end_date " +
            "WHERE b.finished = 0 AND b.category = :category GROUP BY b.id ORDER BY b.id ASC",
    )
    suspend fun getActiveUsage(category: String): List<BudgetWithUsage>
```

Di `RoomTransactionRepository`, tambah parameter konstruktor terakhir dan panggil setelah transaksi database:

```kotlin
    /** Dipanggil dengan kategorinya setelah pengeluaran ditambah atau diubah (FR-032). */
    private val onExpenseSaved: (String) -> Unit = {},
```

```kotlin
    override suspend fun add(transaction: TransactionEntity): Long {
        validate(transaction)
        val id = db.withTransaction {
            ledger.applyDeltas(transaction.balanceDeltas())
            dao.insert(transaction.copy(id = 0, recordedAt = clock.millis()))
        }
        reportExpense(transaction)
        return id
    }

    override suspend fun update(transaction: TransactionEntity) {
        validate(transaction)
        db.withTransaction {
            val old = checkNotNull(dao.getById(transaction.id)) { "Transaksi ${transaction.id} tidak ada" }
            ledger.applyDeltas(old.balanceDeltas().undo() + transaction.balanceDeltas())
            dao.update(transaction.copy(recordedAt = old.recordedAt, inputSource = old.inputSource))
        }
        reportExpense(transaction)
    }

    private fun reportExpense(t: TransactionEntity) {
        if (t.type == TransactionType.EXPENSE) t.category?.let(onExpenseSaved)
    }
```

- [ ] **Step 4: `BudgetAlertWorker.kt`**

```kotlin
package com.nucleus.rupiku.notification

import android.content.Context
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.nucleus.rupiku.RupiKuApplication
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.BudgetRepository
import com.nucleus.rupiku.domain.budget.ALERT_OVER
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.budgetAlertLevel
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.common.logFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate

private const val MAX_RETRIES = 3

class BudgetAlertCheck(
    private val db: RupiKuDatabase,
    private val budgets: BudgetRepository,
    private val prefs: UserPreferencesRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val notifier: Notifier,
) {
    suspend fun run(category: String) {
        // Aplikasi bisa terbuka melewati pergantian bulan tanpa memperbarui periode.
        budgets.refreshPeriods(LocalDate.now(clock))
        val saved = prefs.preferences.first()
        // withTransaction: menunggu pembayaran tagihan yang memicu pemeriksaan ini selesai tersimpan.
        db.withTransaction { db.budgetDao().getActiveUsage(category) }.forEach { row ->
            val budget = row.budget
            val level = budgetAlertLevel(row.used, budget.limitAmount)
            if (level <= prefs.getBudgetAlertLevel(budget.id, budget.startDate)) return@forEach
            val isEnabled = if (level == ALERT_OVER) saved.budgetOverAlert else saved.budgetNearAlert
            if (isEnabled && send(row, isOver = level == ALERT_OVER)) {
                prefs.setBudgetAlertLevel(budget.id, budget.startDate, level)
            }
        }
    }

    private fun send(row: BudgetWithUsage, isOver: Boolean): Boolean {
        val limit = row.budget.limitAmount
        val percent = formatPercent(BudgetCalculator.usedPercent(row.used, limit))
        return notifier.send(
            NotificationTopic.BUDGET,
            key = "budget_${row.budget.id}",
            title = "Bajet ${row.budget.name} ${if (isOver) "terlampaui" else "hampir habis"}",
            text = if (isOver) {
                "Terpakai $percent, lebih ${(row.used - limit).toRupiah()}."
            } else {
                "Terpakai $percent, sisa ${(limit - row.used).toRupiah()}."
            },
        )
    }
}

class BudgetAlertWorker @JvmOverloads constructor(
    context: Context,
    params: WorkerParameters,
    private val check: BudgetAlertCheck =
        (context.applicationContext as RupiKuApplication).container.budgetAlertCheck,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = runCheck {
        inputData.getString(CATEGORY)?.let { check.run(it) }
    }

    companion object {
        const val CATEGORY = "category"
    }
}

internal suspend fun CoroutineWorker.runCheck(block: suspend () -> Unit): ListenableWorker.Result = try {
    block()
    ListenableWorker.Result.success()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    logFailure(e)
    if (runAttemptCount < MAX_RETRIES) ListenableWorker.Result.retry() else ListenableWorker.Result.failure()
}
```

- [ ] **Step 5: `WorkScheduler.kt`**

```kotlin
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
```

- [ ] **Step 6: `AppContainer.kt`.** `transactions` diganti, sisanya baru:

```kotlin
    val scheduler: WorkScheduler by lazy { WorkScheduler(appContext) }
    private val notifier: Notifier by lazy { SystemNotifier(appContext) }

    val transactions: TransactionRepository by lazy {
        RoomTransactionRepository(database, ledger, onExpenseSaved = scheduler::checkBudget)
    }
    val budgetAlertCheck: BudgetAlertCheck by lazy {
        BudgetAlertCheck(database, budgets, userPreferences, notifier = notifier)
    }
```

- [ ] **Step 7:** Instrumented test dengan `-e class com.nucleus.rupiku.notification.BudgetAlertTest,com.nucleus.rupiku.data.repository.RoomTransactionRepositoryTest` → `OK`.
- [ ] **Step 8:** `git add app && git commit -m "feat: kirim notifikasi bajet hampir habis dan terlampaui"`

---

### Task 4: Pengingat streak pukul 19.00 (FR-033) dan pembatalan (FR-021)

**Files:**
- Create: `notification/DailyReminderWorker.kt`
- Modify: `notification/WorkScheduler.kt`, `AppContainer.kt`, `data/repository/UserDataRepository.kt`
- Test: `androidTest/notification/DailyReminderTest.kt`, `androidTest/data/repository/UserDataRepositoryTest.kt`

**Interfaces:**
- Consumes: `nextReminderAt`, `REMINDER_HOUR`, `runCheck`, `Notifier`.
- Produces: `DailyReminderCheck.run()`, `WorkScheduler.scheduleReminder()`, `WorkScheduler.cancelAll()`, `LocalUserDataRepository(..., cancelWork: () -> Unit)`.

- [ ] **Step 1: Test gagal**

```kotlin
package com.nucleus.rupiku.notification

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DailyReminderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefsFile = File(context.cacheDir, "reminder_${UUID.randomUUID()}.preferences_pb")
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val prefs = UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = scope) { prefsFile })
    private val today = LocalDate.of(2026, 12, 14)
    private val zone = ZoneId.of("Asia/Jakarta")

    @After
    fun tearDown() {
        scope.cancel()
        prefsFile.delete()
    }

    /** [daysAgo]: hari-hari pencatatan, dihitung mundur dari hari ini. */
    private fun sentWhen(vararg daysAgo: Long, hour: Int = 19): List<String> = runBlocking {
        val sent = mutableListOf<String>()
        val clock = Clock.fixed(today.atTime(hour, 5).atZone(zone).toInstant(), zone)
        val dates = daysAgo.map { today.minusDays(it) }
        DailyReminderCheck(flowOf(dates), prefs, clock) { _, _, title, text -> sent.add("$title|$text") }.run()
        sent
    }

    @Test
    fun streakMenyalaDanBelumMencatatDiingatkan() = assertEquals(
        listOf("Belum ada catatan hari ini|Catat satu transaksi agar streak 2 harimu tidak padam."),
        sentWhen(3, 2, 1),
    )

    @Test
    fun hariToleransiTetapDiingatkan() = assertEquals(1, sentWhen(4, 3, 2).size)

    @Test
    fun sudahMencatatAtauStreakPadamTidakDiingatkan() {
        assertEquals(emptyList<String>(), sentWhen(2, 1, 0))
        assertEquals(emptyList<String>(), sentWhen(5, 4, 3))
        assertEquals(emptyList<String>(), sentWhen(1))
    }

    @Test
    fun workerYangTertundaLewatTengahMalamTidakMengirim() =
        assertEquals(emptyList<String>(), sentWhen(3, 2, 1, hour = 1))

    @Test
    fun toggleMatiTidakMengirim() {
        runBlocking { prefs.setDailyReminder(false) }
        assertEquals(emptyList<String>(), sentWhen(3, 2, 1))
    }
}
```

Di `UserDataRepositoryTest`: tambah `private var cancelled = 0`, ubah konstruktor menjadi `LocalUserDataRepository(context, db, prefs, receipts) { cancelled++ }`, dan tambahkan `assertEquals(1, cancelled)` di akhir `deleteAllMengosongkanTabelPreferensiDanStruk`.

- [ ] **Step 2:** `./gradlew :app:compileDebugAndroidTestKotlin` → gagal, `DailyReminderCheck` belum ada.

- [ ] **Step 3: `DailyReminderWorker.kt`**

```kotlin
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
        container.scheduler.scheduleReminder()
        return result
    }
}
```

- [ ] **Step 4: Jadwal dan pembatalan** di `WorkScheduler`:

```kotlin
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
```

Import tambahan: `androidx.core.app.NotificationManagerCompat`, `androidx.work.ExistingPeriodicWorkPolicy`, `androidx.work.PeriodicWorkRequestBuilder`, `com.nucleus.rupiku.domain.nextReminderAt`, `java.time.Duration`, `java.time.ZonedDateTime`.

- [ ] **Step 5: Sambungkan.** `LocalUserDataRepository` mendapat parameter terakhir `private val cancelWork: () -> Unit`, dan `deleteAll()` memanggil `cancelWork()` sebelum `db.clearAllTables()`. Di `AppContainer`:

```kotlin
    val dailyReminderCheck: DailyReminderCheck by lazy {
        DailyReminderCheck(transactions.observeRecordedDates(), userPreferences, notifier = notifier)
    }
    val userData: UserDataRepository by lazy {
        LocalUserDataRepository(appContext, database, userPreferences, receipts, scheduler::cancelAll)
    }
```

Baris pertama `onAppResumed()`: `scheduler.scheduleReminder()`. Jangan memanggilnya dari `RupiKuApplication.onCreate`: proses yang dibangunkan untuk mengirim pengingat akan memindahkan pengingat itu ke besok sebelum sempat jalan.

- [ ] **Step 6:** Instrumented test dengan `-e class com.nucleus.rupiku.notification.DailyReminderTest,com.nucleus.rupiku.data.repository.UserDataRepositoryTest` → `OK`.
- [ ] **Step 7:** `git add app && git commit -m "feat: ingatkan streak pukul 19.00"`

---

### Task 5: Izin dan pengaturan notifikasi (FR-020)

**Files:**
- Modify: `data/prefs/UserPreferencesRepository.kt`, `ui/home/HomeRoute.kt`, `ui/more/{MoreUiState,MoreRoutes,MoreScreen}.kt`
- Test: `test/data/prefs/UserPreferencesRepositoryTest.kt`, `test/ui/more/MoreViewModelTest.kt`

**Interfaces:**
- Consumes: `notificationsAllowed(context)`.
- Produces: `UserPreferences.notificationAsked`, `setNotificationAsked()`, `MoreUiState.notificationsAllowed`, `MoreEvent.NotificationsChecked(allowed)`, `MoreEvent.NotificationsDenied`.

- [ ] **Step 1: Test gagal.** Di `UserPreferencesRepositoryTest`, dalam test baru yang memakai pembuat `repo` di file itu:

```kotlin
assertFalse(repo.preferences.first().notificationAsked)
repo.setNotificationAsked()
assertTrue(repo.preferences.first().notificationAsked)
```

Di `MoreViewModelTest`:

```kotlin
@Test
fun `izin HP ditolak menampilkan petunjuk tanpa mengubah pilihan`() {
    val vm = viewModel()

    vm.onEvent(MoreEvent.NotificationsChecked(false))
    vm.onEvent(MoreEvent.NotificationsDenied)

    assertFalse(vm.state().notificationsAllowed)
    assertEquals("Nyalakan notifikasi RupiKu di Pengaturan HP dulu.", vm.state().message)
    assertTrue(runBlocking { prefs.preferences.first() }.dailyReminder)
}
```

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest --tests '*MoreViewModelTest' --tests '*UserPreferencesRepositoryTest'` → gagal kompilasi.

- [ ] **Step 3: Preferensi dan state.** Di `UserPreferencesRepository.kt`:

```kotlin
    /** Izin notifikasi sudah pernah diminta di Beranda. */
    val notificationAsked: Boolean = false,

    notificationAsked = prefs[Keys.NOTIFICATION_ASKED] ?: false,

    suspend fun setNotificationAsked() {
        dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_ASKED] = true
        }
    }

    val NOTIFICATION_ASKED = booleanPreferencesKey("notification_asked")
```

Di `MoreUiState.kt`, field, event, dan cabang reducer:

```kotlin
    /** Izin dari HP; false membuat semua toggle notifikasi tampil mati. */
    val notificationsAllowed: Boolean = true,

    data class NotificationsChecked(val allowed: Boolean) : MoreEvent
    data object NotificationsDenied : MoreEvent

    is MoreEvent.NotificationsChecked -> copy(notificationsAllowed = event.allowed)
    MoreEvent.NotificationsDenied -> copy(message = "Nyalakan notifikasi RupiKu di Pengaturan HP dulu.")
```

- [ ] **Step 4: Beranda meminta sekali.** Panggil `AskNotificationsOnce()` di awal `composable(Routes.HOME)`:

```kotlin
@Composable
private fun AskNotificationsOnce() {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || notificationsAllowed(context)) return@LaunchedEffect
        val prefs = (context.applicationContext as RupiKuApplication).container.userPreferences
        try {
            if (prefs.preferences.first().notificationAsked) return@LaunchedEffect
            prefs.setNotificationAsked()
        } catch (e: IOException) {
            logFailure(e)
            return@LaunchedEffect
        }
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
```

- [ ] **Step 5: Lainnya.** Di `moreDestination`, sebelum `ProvideAnimatedVisibilityScope`:

```kotlin
        val context = LocalContext.current
        // Izin bisa berubah di Pengaturan HP saat aplikasi di latar belakang.
        LifecycleResumeEffect(Unit) {
            viewModel.onEvent(MoreEvent.NotificationsChecked(notificationsAllowed(context)))
            onPauseOrDispose {}
        }
        var pendingToggle by remember { mutableStateOf<MoreEvent?>(null) }
        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            val allowed = notificationsAllowed(context)
            viewModel.onEvent(MoreEvent.NotificationsChecked(allowed))
            if (allowed) pendingToggle?.let(viewModel::onEvent) else viewModel.onEvent(MoreEvent.NotificationsDenied)
            pendingToggle = null
        }
```

Sebelum cabang `else` pada `when (event)`:

```kotlin
                    is MoreEvent.BudgetNearToggled, is MoreEvent.BudgetOverToggled, is MoreEvent.ReminderToggled ->
                        if (state.notificationsAllowed) {
                            viewModel.onEvent(event)
                        } else {
                            // Toggle tampil mati selama izin ditolak, jadi ketukannya selalu berarti menyalakan.
                            pendingToggle = event
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
```

Di `MoreScreen`, ketiga `checked` menjadi `state.notificationsAllowed && state.budgetNearAlert`, `state.notificationsAllowed && state.budgetOverAlert`, dan `state.notificationsAllowed && state.dailyReminder`.

- [ ] **Step 6:** Jalankan lagi perintah Step 2, lalu `./gradlew :app:lintDebug :app:assembleDebug` → `BUILD SUCCESSFUL`.
- [ ] **Step 7:** `git add app && git commit -m "feat: minta izin notifikasi dan sesuaikan pengaturannya"`

---

### Task 6: Badge streak (FR-037)

**Files:**
- Modify: `ui/model/Mappers.kt`, `ui/more/MoreViewModel.kt`, `ui/streak/StreakDetailScreen.kt`
- Test: `test/ui/model/MappersTest.kt`, `test/ui/more/MoreViewModelTest.kt`

**Interfaces — Consumes:** `StreakUi.MILESTONES`, `StreakUi.earned`, `UserPreferencesRepository.addEarnedBadge(Int)` (semuanya sudah ada).

- [ ] **Step 1: Test gagal.** Di `MappersTest`:

```kotlin
@Test
fun `badge didapat dari rekor dan yang tersimpan tidak hilang`() {
    val day = LocalDate.of(2026, 12, 22)
    val fourDays = (0L..3L).map { day.minusDays(it) } // hari pertama belum menyala, jadi rekornya 3

    assertEquals(setOf(3), streakUi(fourDays, emptySet(), day).earned)
    assertEquals(setOf(7), streakUi(emptyList(), setOf(7), day).earned)
}
```

Di `MoreViewModelTest`:

```kotlin
@Test
fun `badge baru disimpan agar tidak hilang saat transaksi dihapus`() {
    transactions.transactions.value = (0L..3L).map { offset ->
        val recordedAt = today.value.minusDays(offset).atTime(12, 0).atZone(ZoneId.systemDefault())
        TransactionEntity(
            id = offset + 1,
            type = TransactionType.EXPENSE,
            amount = 1_000,
            date = today.value,
            recordedAt = recordedAt.toInstant().toEpochMilli(),
            note = "",
            category = "makanan",
            assetId = 1,
        )
    }

    viewModel()

    assertEquals(setOf(3), runBlocking { prefs.preferences.first() }.earnedBadges)
}
```

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest --tests '*MappersTest' --tests '*MoreViewModelTest'` → kedua test baru gagal.

- [ ] **Step 3: Implementasi.** Di `streakUi`: `earned = earned + StreakUi.MILESTONES.filter { it <= status.bestDays },`. Di `MoreViewModel`, awal lambda `combine`:

```kotlin
            val streak = streakUi(recorded, saved.earnedBadges, day)
            saveBadges(streak.earned - saved.earnedBadges)
```

lalu `streak = streak` di `it.copy(...)`, dan:

```kotlin
    private fun saveBadges(badges: Set<Int>) {
        if (badges.isEmpty()) return
        viewModelScope.launch {
            try {
                badges.forEach { prefs.addEarnedBadge(it) }
            } catch (e: IOException) {
                logFailure(e) // Dicoba lagi saat layar dibuka berikutnya.
            }
        }
    }
```

- [ ] **Step 4: Baris badge** di `StreakDetailScreen`, setelah `BestRecordRow`: `BadgeRow(streak.earned, tier, isDark, Modifier.fadeUpReveal(4))`. `StreakRulesCard` menjadi `fadeUpReveal(5)`.

```kotlin
@Composable
private fun BadgeRow(earned: Set<Int>, tier: StreakFlameTier, isDark: Boolean, modifier: Modifier = Modifier) {
    val accent = if (isDark) tier.accentDark else tier.accentLight
    val earnedBg = if (isDark) tier.pillBgDark else tier.pillBgLight
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .border(1.dp, RupiKuColors.Line, RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        StreakUi.MILESTONES.forEach { days ->
            val isEarned = days in earned
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.semantics(mergeDescendants = true) {
                    stateDescription = if (isEarned) "Badge sudah didapat" else "Badge belum didapat"
                },
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isEarned) earnedBg else RupiKuColors.Note),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isEarned) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (isEarned) accent else RupiKuColors.Secondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    "$days hari",
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isEarned) RupiKuColors.Ink else RupiKuColors.Secondary,
                )
            }
        }
    }
}
```

- [ ] **Step 5:** Jalankan lagi perintah Step 2 → `BUILD SUCCESSFUL`. Cek layar di emulator, terang dan gelap.
- [ ] **Step 6:** `git add app && git commit -m "feat: tampilkan badge streak"`

---

### Task 7: Pemeriksaan akhir

**Files:** Modify: `docs/DECISIONS.md`, `docs/superpowers/specs/2026-12-15-rupiku-android-design.md`, `AGENTS.md`

- [ ] **Step 1: Semua test.** `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest`, lalu semua instrumented test lewat `am instrument` tanpa `-e class`. Semuanya harus lulus.
- [ ] **Step 2: Alur di emulator `Medium_Phone`.** Cadangkan database emulator dulu.

| Uji | Hasil yang diharapkan |
| ----- | ----- |
| Buka Beranda pertama kali, tolak izin | Ketiga toggle di Lainnya tampil mati; menyalakannya meminta izin lagi atau menampilkan petunjuk |
| Izinkan, lalu catat pengeluaran sampai 85% | Satu notifikasi "hampir habis" |
| Bayar tagihan sampai lebih dari 100% | Satu notifikasi "terlampaui" |
| Ubah zona waktu emulator sehingga jam lokal 18.58, buka lalu tutup aplikasi | Pengingat streak muncul setelah 19.00 |
| Catat satu transaksi, ulangi | Tidak ada pengingat |
| Hapus semua data | `adb shell dumpsys jobscheduler` tidak lagi memuat pekerjaan RupiKu |

Setelah selesai, kembalikan zona waktu dan database emulator.

- [ ] **Step 3: Animasi.** Periksa perpindahan tab, bottom sheet, tombol + ke form, streak, dan badge dalam mode terang, gelap, dan dengan `adb shell settings put global animator_duration_scale 0` (kembalikan ke `1`). Perbaiki hanya yang tersangkut, berkedip, atau tertutup, satu commit `fix:` per masalah.
- [ ] **Step 4: Dokumen.** Tulis keputusan 1–5 rencana ini ke DECISIONS dan sesuaikan spec §8. Perbarui Status `AGENTS.md` dengan jumlah test yang sebenarnya.
- [ ] **Step 5:** `git add docs AGENTS.md && git commit -m "docs: tandai Fase 5 selesai"`. Berhenti dan minta pemilik proyek memeriksa.
