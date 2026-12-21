# Fase 2 (Database) RupiKu — Implementation Plan

> **For agentic workers:** Kerjakan rencana ini per task secara berurutan setelah mendapat persetujuan pemilik proyek. Langkah memakai checkbox (`- [ ]`) untuk pelacakan.

**Goal:** Lapisan penyimpanan lokal RupiKu selesai memakai **Room (SQLite)** dan **Jetpack DataStore Preferences**, lengkap dengan `RupiKuDatabase`, 6 Entity, 6 DAO (dengan `Flow`), `Converters`, `UserPreferencesRepository`, `AppContainer`, dan `RupiKuApplication`, serta lulus instrumented test Room *in-memory* dan unit test.

**Architecture:** Penyimpanan terstruktur (aset, kantong, transaksi, bajet, langganan, riwayat chat) disimpan di Room (`RupiKuDatabase`) agar integritas relasi, query filter, dan transaksi atomik saldo di Fase 3 (`BalanceLedger`) terjamin. Data preferensi ringan (kuota chat harian, streak, badge, 3 toggle notifikasi, level peringatan bajet per `budget.id + start_date`) disimpan di DataStore Preferences (`UserPreferencesRepository`). Manual DI lewat `AppContainer` di `RupiKuApplication`. UI Fase 1 tetap memakai `SampleData` sampai Fase 4.

**Tech Stack:** AGP 9.5.3 (built-in Kotlin 2.2.10), KSP 2.3.16, Room 2.8.5 (`room-runtime`, `room-ktx`, `room-compiler`, `room-testing`), DataStore Preferences 1.3.0, `kotlinx-coroutines-test` 1.9.0 (selaras dengan `kotlinx-coroutines-android` runtime aplikasi), JUnit 4, AndroidX Test.

**Spec:** [2026-12-15-rupiku-android-design.md](../specs/2026-12-15-rupiku-android-design.md) (§2, §3, §4, §11, §12) dan [DECISIONS.md](../../DECISIONS.md) (§4, §5, §6, §8).

## Global Constraints

- Package `com.nucleus.rupiku`; minSdk 26; compileSdk/targetSdk 37.
- Nama class wajib sama persis dengan lembar kerja: `RupiKuDatabase`, `UserPreferencesRepository`.
- Uang selalu disimpan sebagai `Long` Rupiah tanpa desimal.
- Tanggal `LocalDate` disimpan sebagai teks ISO `yyyy-MM-dd` lewat `Converters`.
- Kategori disimpan sebagai kunci string `Category.key` (16 kategori tetap, DECISIONS §8); `null` untuk pemasukan dan pindah dana.
- AGP 9 sudah membawa Kotlin bawaan — jangan menambahkan plugin `kotlin-android` atau `kotlin-kapt`. Gunakan `com.google.devtools.ksp`.
- **Di luar cakupan Fase 2:** `BalanceLedger`, repository `Room*Repository`, `FirebaseAuthRepository`, AI/Gemini, ViewModel, perubahan layar Compose, backup/sinkronisasi.
- Commit memakai format `<type>: <deskripsi>`, tanpa baris `Co-Authored-By` atau atribusi AI apa pun (lihat `AGENTS.md`).

## Catatan Desain yang Dikunci

- `budgets.limit_value` bertipe `BigDecimal` dan dikonversi ke `TEXT` lewat `Converters` (presisi akurat, selaras dengan `BudgetCalculator.parseValue`).
- `assets.source` disimpan sebagai `String` (`"BANK"`, `"EWALLET"`, `"CASH"`) dan `chat_messages.role` sebagai `String` (`"USER"`, `"ASSISTANT"`) agar paket `data/` tidak bergantung pada `ui/model/` (yang mengimpor Compose `ImageVector`).
- `pockets.asset_id` memakai `ForeignKey(onDelete = CASCADE)` ke `assets.id`.
- `transactions` **tidak** memakai cascade delete dari `assets` maupun `pockets`: aset hanya boleh dihapus jika tidak punya transaksi (`countByAsset == 0`), dan menghapus kantong memindahkan referensi transaksi/bajet/langganan ke `NULL` (query `clearPocketReferences` disediakan di DAO; orkestrasi `@Transaction` ada di Fase 3).
- `budgets` menyertakan kolom `name` (mendukung beberapa bajet aktif per kategori) dan `limit_amount` (batas Rupiah beku untuk periode berjalan).
- `subscriptions` menyertakan kolom `due_day` (1–31) agar jatuh tempo tanggal 29–31 kembali ke tanggal asli setelah melewati Februari.
- Level peringatan notifikasi bajet di DataStore memakai kunci `budget_alert_${budgetId}_${startDate}` (bukan per kategori).
- Tiga toggle notifikasi di `UserPreferencesRepository` mengikuti `MoreUiState`: `budgetNearAlert` (80%), `budgetOverAlert` (terlampaui), `dailyReminder` (pengingat 20.00).

## File Structure

```text
gradle/libs.versions.toml                       (modify: ksp, room, datastore, coroutines-test)
build.gradle.kts                                (modify: alias ksp apply false)
app/build.gradle.kts                            (modify: plugin ksp, room schemaLocation, deps)
app/src/main/AndroidManifest.xml                (modify: android:name=".RupiKuApplication")
app/src/main/java/com/nucleus/rupiku/
├── RupiKuApplication.kt                        (create)
├── AppContainer.kt                             (create)
└── data/
    ├── db/
    │   ├── Converters.kt                       (create)
    │   ├── RupiKuDatabase.kt                   (create)
    │   ├── entity/
    │   │   ├── AssetEntity.kt                  (create)
    │   │   ├── PocketEntity.kt                 (create)
    │   │   ├── TransactionEntity.kt            (create)
    │   │   ├── BudgetEntity.kt                 (create)
    │   │   ├── SubscriptionEntity.kt           (create)
    │   │   └── ChatMessageEntity.kt            (create)
    │   └── dao/
    │       ├── AssetDao.kt                     (create)
    │       ├── PocketDao.kt                    (create)
    │       ├── TransactionDao.kt               (create)
    │       ├── BudgetDao.kt                    (create)
    │       ├── SubscriptionDao.kt              (create)
    │       └── ChatMessageDao.kt               (create)
    └── prefs/
        └── UserPreferencesRepository.kt        (create)
app/src/test/java/com/nucleus/rupiku/data/
├── db/ConvertersTest.kt                        (create)
└── prefs/UserPreferencesRepositoryTest.kt      (create)
app/src/androidTest/java/com/nucleus/rupiku/data/db/
└── RupiKuDatabaseTest.kt                       (create)
```

---

### Task 1: Dependensi Room, KSP, DataStore, dan Coroutines Test

**Files:**
- Modify: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`

- [ ] **Step 1: Tambah versi, library, dan plugin KSP di `gradle/libs.versions.toml`**

Di `[versions]`:
```toml
ksp = "2.3.16"
room = "2.8.5"
datastore = "1.3.0"
coroutinesTest = "1.9.0"
```
Di `[libraries]`:
```toml
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-room-testing = { group = "androidx.room", name = "room-testing", version.ref = "room" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutinesTest" }
```
Di `[plugins]`:
```toml
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

- [ ] **Step 2: Daftarkan plugin KSP di root `build.gradle.kts`**

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
```

- [ ] **Step 3: Terapkan plugin KSP, schema export, dan dependensi di `app/build.gradle.kts`**

- Tambah `alias(libs.plugins.ksp)` di blok `plugins`.
- Tambah konfigurasi KSP:
  ```kotlin
  ksp {
      arg("room.schemaLocation", "$projectDir/schemas")
  }
  ```
- Tambah dependensi:
  ```kotlin
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)
  implementation(libs.androidx.datastore.preferences)
  testImplementation(libs.kotlinx.coroutines.test)
  androidTestImplementation(libs.androidx.room.testing)
  androidTestImplementation(libs.kotlinx.coroutines.test)
  ```

- [ ] **Step 4: Sync & verifikasi build**

Jalankan Gradle sync dan `./gradlew :app:assembleDebug --console=plain -q`.
Expected: sinkronisasi KSP 2.3.16 + AGP 9.5.3 berhasil tanpa error (jika ada konflik versi minor KSP, sesuaikan dan catat di commit).

---

### Task 2: `Converters` dan Unit Test (TDD)

**Files:**
- Create: `app/src/test/java/com/nucleus/rupiku/data/db/ConvertersTest.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/Converters.kt`

- [ ] **Step 1: Tulis unit test `ConvertersTest`**

Uji konversi bolak-balik dan nilai `null` untuk:
- `LocalDate` ↔ `String` (`yyyy-MM-dd`, termasuk 29 Feb kabisat)
- `TransactionType` ↔ `String`
- `LimitType` ↔ `String`
- `BudgetPeriodType` ↔ `String`
- `BillingPeriod` ↔ `String`
- `BigDecimal` ↔ `String` (mis. `0.10`, `1`, `0.25`)

- [ ] **Step 2: Implementasi `Converters`**

Gunakan `@TypeConverter` dengan `DateTimeFormatter.ISO_LOCAL_DATE` dan `toPlainString()`/`BigDecimal(value)` agar format deterministik.

- [ ] **Step 3: Jalankan test**

Run: `./gradlew :app:testDebugUnitTest --tests "com.nucleus.rupiku.data.db.ConvertersTest"`
Expected: semua test lulus.

---

### Task 3: 6 Entity Room

**Files:**
- Create di `app/src/main/java/com/nucleus/rupiku/data/db/entity/`:
  - `AssetEntity.kt`
  - `PocketEntity.kt`
  - `TransactionEntity.kt`
  - `BudgetEntity.kt`
  - `SubscriptionEntity.kt`
  - `ChatMessageEntity.kt`

- [ ] **Step 1: Buat skema sesuai spec §4.1**

| Entity | Tabel | Kolom & anotasi |
| --- | --- | --- |
| `AssetEntity` | `assets` | `id: Long = 0` (PK auto), `name: String`, `provider: String`, `source: String` (`"BANK"`/`"EWALLET"`/`"CASH"`), `balance: Long` |
| `PocketEntity` | `pockets` | `id: Long = 0` (PK auto), `asset_id: Long` (FK → `assets.id`, `CASCADE`, `Index`), `name: String`, `balance: Long` |
| `TransactionEntity` | `transactions` | `id: Long = 0` (PK auto), `type: TransactionType`, `amount: Long`, `date: LocalDate` (`Index`), `note: String`, `category: String?` (`Index`), `asset_id: Long` (`Index`), `pocket_id: Long?` (`Index`), `to_asset_id: Long?`, `to_pocket_id: Long?`, `receipt_uri: String?` |
| `BudgetEntity` | `budgets` | `id: Long = 0` (PK auto), `name: String`, `category: String` (`Index`), `source_asset_id: Long?`, `source_pocket_id: Long?`, `limit_type: LimitType`, `limit_value: BigDecimal`, `limit_amount: Long`, `period: BudgetPeriodType`, `repeat: Boolean`, `daily_mode: Boolean`, `finished: Boolean`, `start_date: LocalDate`, `end_date: LocalDate` |
| `SubscriptionEntity` | `subscriptions` | `id: Long = 0` (PK auto), `name: String`, `amount: Long`, `period: BillingPeriod`, `due_day: Int`, `next_due_date: LocalDate`, `category: String`, `asset_id: Long`, `pocket_id: Long?` |
| `ChatMessageEntity` | `chat_messages` | `id: Long = 0` (PK auto), `role: String` (`"USER"`/`"ASSISTANT"`), `text: String`, `created_at: Long` |

Tambahkan konstanta `companion object` (`SOURCE_BANK`, `SOURCE_EWALLET`, `SOURCE_CASH` di `AssetEntity`; `ROLE_USER`, `ROLE_ASSISTANT` di `ChatMessageEntity`) supaya pemanggil tidak menulis string mentah.

---

### Task 4: 6 DAO Room

**Files:**
- Create di `app/src/main/java/com/nucleus/rupiku/data/db/dao/`:
  - `AssetDao.kt`
  - `PocketDao.kt`
  - `TransactionDao.kt`
  - `BudgetDao.kt`
  - `SubscriptionDao.kt`
  - `ChatMessageDao.kt`

- [ ] **Step 1: Definisikan kontrak DAO**

- **`AssetDao`:** `observeAll()`, `observeById(id)`, `getAll()`, `getById(id)`, `insert(entity): Long` (mengembalikan `newAssetId` untuk navigasi `asset/{newAssetId}`), `update(entity)`, `updateBalance(id, balance)`, `delete(entity)`, `deleteAll()`.
- **`PocketDao`:** `observeAll()`, `observeByAsset(assetId)`, `getAll()`, `getByAsset(assetId)`, `getById(id)`, `insert(entity): Long`, `update(entity)`, `updateBalance(id, balance)`, `delete(entity)`, `deleteByAsset(assetId)`, `deleteAll()`.
- **`TransactionDao`:**
  - `observeAll()` (`ORDER BY date DESC, id DESC`)
  - `observeByMonth(startOfMonth: LocalDate, endOfMonth: LocalDate)` (`date BETWEEN :startOfMonth AND :endOfMonth ORDER BY date DESC, id DESC`)
  - `observeAvailableYears(): Flow<List<Int>>` (`SELECT DISTINCT CAST(substr(date, 1, 4) AS INTEGER) FROM transactions ORDER BY 1 DESC`)
  - `getAll()`, `getById(id)`
  - `getExpenseSumByCategory(category: String, startDate: LocalDate, endDate: LocalDate): Long` (`COALESCE(SUM(amount), 0)` dengan `type = 'EXPENSE'`)
  - `observeExpenseSumByCategory(category: String, startDate: LocalDate, endDate: LocalDate): Flow<Long>`
  - `countByAsset(assetId: Long): Int` (`asset_id = :assetId OR to_asset_id = :assetId`)
  - `countByDate(date: LocalDate): Int` (untuk `DailyReminderWorker`)
  - `clearPocketReferences(pocketId: Long)` (set `pocket_id = NULL` jika sama, dan set `to_pocket_id = NULL` jika sama — dua query atau `CASE WHEN`)
  - `insert(entity): Long`, `update(entity)`, `delete(entity)`, `deleteAll()`.
- **`BudgetDao`:** `observeAll()`, `observeActive()` (`finished = 0`), `observeById(id)`, `getAll()`, `getActive()`, `getActiveByCategory(category)`, `getById(id)`, `insert(entity): Long`, `update(entity)`, `clearSourcePocket(pocketId)`, `delete(entity)`, `deleteAll()`.
- **`SubscriptionDao`:** `observeAll()` (`ORDER BY next_due_date ASC, id ASC`), `observeDueUntil(endDate: LocalDate)`, `getAll()`, `getById(id)`, `insert(entity): Long`, `update(entity)`, `clearPocketReferences(pocketId)`, `delete(entity)`, `deleteAll()`.
- **`ChatMessageDao`:** `observeAll()` (`ORDER BY created_at ASC, id ASC`), `getAll()`, `insert(entity): Long`, `deleteAll()`.

---

### Task 5: `RupiKuDatabase`

**Files:**
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/RupiKuDatabase.kt`

- [ ] **Step 1: Buat `RupiKuDatabase`**

- Anotasi `@Database(entities = [AssetEntity::class, PocketEntity::class, TransactionEntity::class, BudgetEntity::class, SubscriptionEntity::class, ChatMessageEntity::class], version = 1, exportSchema = true)`.
- Anotasi `@TypeConverters(Converters::class)`.
- 6 abstract DAO getter: `assetDao()`, `pocketDao()`, `transactionDao()`, `budgetDao()`, `subscriptionDao()`, `chatMessageDao()`.
- `companion object` dengan konstanta `DATABASE_NAME = "rupiku.db"` dan fungsi factory `build(context: Context): RupiKuDatabase` memakai `Room.databaseBuilder`.
- Saat kompilasi, pastikan file skema `app/schemas/com.nucleus.rupiku.data.db.RupiKuDatabase/1.json` terbentuk.

---

### Task 6: `UserPreferencesRepository` (DataStore) dan Unit Test (TDD)

**Files:**
- Create: `app/src/main/java/com/nucleus/rupiku/data/prefs/UserPreferencesRepository.kt`
- Create: `app/src/test/java/com/nucleus/rupiku/data/prefs/UserPreferencesRepositoryTest.kt`

- [ ] **Step 1: Tulis unit test `UserPreferencesRepositoryTest`**

Gunakan `PreferenceDataStoreFactory.create` pada file sementara di `TemporaryFolder` dan `runTest`:
- Nilai default: kuota chat `0`, `chatQuotaDate == null`, `streakDays == 0`, `earnedBadges` kosong, 3 toggle notifikasi `true`, alert level `0`.
- Increment kuota chat di hari yang sama (0→1→2) dan reset otomatis saat berganti tanggal.
- Set streak + tanggal terakhir dan tambah badge (idempoten).
- Ubah masing-masing dari 3 toggle notifikasi secara independen.
- Set & get level peringatan bajet per `(budgetId, startDate)` tidak saling menimpa antar bajet pada kategori yang sama maupun antar periode.
- `clearAll()` mengembalikan semua preferensi ke nilai default.

- [ ] **Step 2: Implementasi `UserPreferencesRepository`**

- Constructor: `class UserPreferencesRepository(private val dataStore: DataStore<Preferences>)` (agar mudah diuji di JVM maupun Android).
- Ekspos `val preferences: Flow<UserPreferences>` dan helper spesifik sesuai test di atas.
- Tambah `data class UserPreferences` di file yang sama (tanpa ketergantungan UI).

- [ ] **Step 3: Jalankan test**

Run: `./gradlew :app:testDebugUnitTest --tests "com.nucleus.rupiku.data.prefs.UserPreferencesRepositoryTest"`
Expected: semua test lulus.

---

### Task 7: `AppContainer`, `RupiKuApplication`, dan `AndroidManifest.xml`

**Files:**
- Create: `app/src/main/java/com/nucleus/rupiku/AppContainer.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/RupiKuApplication.kt`
- Modify: `app/src/main/AndroidManifest.xml`

- [ ] **Step 1: Buat `AppContainer`**

- Menerima `context: Context`.
- Menyediakan `val database: RupiKuDatabase by lazy { RupiKuDatabase.build(appContext) }`.
- Menyediakan `val userPreferences: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext.rupikuDataStore) }` memakai `preferencesDataStore(name = "rupiku_prefs")`.

- [ ] **Step 2: Buat `RupiKuApplication`**

- Subclass `Application` dengan `val container: AppContainer by lazy { AppContainer(this) }`.

- [ ] **Step 3: Daftarkan di `AndroidManifest.xml`**

Tambahkan `android:name=".RupiKuApplication"` pada elemen `<application>`.

---

### Task 8: Instrumented Test DAO (Room *in-memory*), Verifikasi, dan Commit

**Files:**
- Create: `app/src/androidTest/java/com/nucleus/rupiku/data/db/RupiKuDatabaseTest.kt`
- Modify: `AGENTS.md` (perbarui bagian Status setelah semua lulus)

- [ ] **Step 1: Tulis `RupiKuDatabaseTest` (Room *in-memory*)**

Gunakan `Room.inMemoryDatabaseBuilder(...).allowMainThreadQueries().build()` dan tutup di `@After`. Uji seluruh DAO:
- `AssetDao`: insert mengembalikan `newAssetId > 0`, observe, updateBalance, delete.
- `PocketDao`: relasi FK ke `assets` dan **cascade delete** saat aset dihapus.
- `TransactionDao`:
  - `observeByMonth` memfilter rentang bulan dengan benar & urut `date DESC, id DESC`.
  - `observeAvailableYears` mengembalikan tahun unik terurut menurun.
  - `getExpenseSumByCategory` hanya menjumlah `EXPENSE` di rentang tanggal & kategori yang diminta (mengabaikan `INCOME` dan `TRANSFER`).
  - `countByAsset` menghitung baik `asset_id` maupun `to_asset_id`.
  - `countByDate` akurat untuk tanggal tertentu.
  - `clearPocketReferences` memindahkan `pocket_id` dan `to_pocket_id` menjadi `null`.
- `BudgetDao`: beberapa bajet aktif dalam satu kategori (nama berbeda), `observeActive` mengecualikan `finished = true`, `clearSourcePocket`.
- `SubscriptionDao`: `observeDueUntil` dan urutan `next_due_date ASC`, `due_day` tersimpan (mis. 31), `clearPocketReferences`.
- `ChatMessageDao`: urutan `created_at ASC, id ASC` dan `deleteAll`.

- [ ] **Step 2: Verifikasi build & semua test**

- `./gradlew :app:assembleDebug --console=plain`
- `./gradlew :app:testDebugUnitTest --console=plain`
- `./gradlew :app:connectedDebugAndroidTest --console=plain` (pada emulator `Medium_Phone` / perangkat terhubung)

Expected: build debug lulus, seluruh unit test & instrumented test lulus tanpa error.

- [ ] **Step 3: Perbarui status `AGENTS.md` dan commit**

Perbarui bagian **Status** di `AGENTS.md` (Fase 2 selesai, langkah berikutnya menyusun rencana Fase 3 + setup Firebase oleh pemilik proyek). Commit memakai format `feat: ...` / `test: ...` / `docs: ...` **tanpa atribusi AI**. Berhenti dan minta pemilik proyek memeriksa hasil Fase 2 sebelum lanjut ke Fase 3.
