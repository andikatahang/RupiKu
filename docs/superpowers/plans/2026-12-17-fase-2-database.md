# Fase 2 (Database) RupiKu — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Lapisan penyimpanan lokal RupiKu siap dan teruji — Room (`RupiKuDatabase`, 6 entity + relasi, 6 DAO, `Converters`), DataStore Preferences (`UserPreferencesRepository`), dan DI manual (`AppContainer`, `RupiKuApplication`) — tanpa mengubah layar UI (UI tetap memakai `SampleData` dan `SampleSessionStore` sampai Fase 4). Repository Room, `BalanceLedger`, domain tersisa, serta Firebase/AI dikerjakan di Fase 3.

**Architecture:** Database SQLite dikelola Room (`androidx.room` 2.8.x + KSP 2.3.x) dengan seluruh operasi baca reaktif mengekspos `Flow` dan seluruh operasi tulis berupa fungsi `suspend`. Preferensi ringan, kuota harian (chat & input pintar), status login, badge streak, dan level peringatan bajet per `budget.id + start_date` disimpan di DataStore Preferences. `AppContainer` dibuat sekali di `RupiKuApplication` untuk menyiapkan ketergantungan lintas fase.

**Tech Stack:** Kotlin 2.2.10, AGP 9.5.3 (Kotlin bawaan, tanpa plugin `kotlin-android` dan tanpa `kapt`), KSP 2.3.15, Room 2.8.5 (`androidx.room` + Room Gradle plugin, **bukan** `room3`), DataStore Preferences 1.3.0, kotlinx-coroutines-test 1.11.0, AndroidX Test Core/Runner 1.7.0, JUnit 4. *(Catatan: verifikasi kompatibilitas versi saat Task 1; jika Gradle sync gagal, gunakan rilis stabil terbaru yang cocok dengan AGP 9.5.3 + Kotlin 2.2.10.)*

**Spec:** `docs/superpowers/specs/2026-12-15-rupiku-android-design.md` (§3, §4, §11, §12). Acuan jika bertentangan: `DECISIONS.md` > `PRD.md` > lembar kerja > spec > rencana ini.

## Global Constraints

- Package `com.nucleus.rupiku` (namespace dan applicationId); minSdk 26; compileSdk/targetSdk 37.
- Nama class harus sama persis dengan lembar kerja: `RupiKuDatabase`, `UserPreferencesRepository`, `AppContainer`, `RupiKuApplication`.
- Uang disimpan sebagai `Long` Rupiah tanpa desimal.
- Tanggal `LocalDate` disimpan sebagai teks ISO `yyyy-MM-dd` (urut leksikografis, sehingga `BETWEEN` dan `substr(date, 1, 4)` valid).
- Paket `data.*` **tidak boleh** mengimpor `ui.*`.
- Database versi `1`, `exportSchema = true`, skema JSON di `app/schemas/` ikut di-commit; tidak perlu `Migration` karena aplikasi belum rilis.
- Tidak ada repository Room (`Room*Repository`), `BalanceLedger`, ViewModel, WorkManager, atau Firebase di fase ini. Semua layar UI tetap memakai `SampleData` dan `SampleSessionStore` tanpa perubahan.
- Target cakupan pengujian ≥ 80% untuk paket `data`.
- Commit memakai format `<type>: <deskripsi>`, tanpa baris `Co-Authored-By` atau atribusi AI apa pun (lihat `AGENTS.md`).

## Perbedaan dari spec yang disengaja & keputusan baru

- **Konverter enum domain:** `TransactionType`, `BudgetPeriodType`, `LimitType`, `BillingPeriod`, dan enum baru `InputSource` disimpan menggunakan konverter enum bawaan Room (nama enum, mis. `"EXPENSE"`, `"MONTHLY"`, `"MANUAL"`).
- **Konverter `Category`:** disimpan sebagai `Category.key` (`"makanan"`, `"pulsa_internet"`, dst.) melalui `Converters` (`Category? <-> String?`, memakai `Category.fromKey`), bukan nama enum.
- **`assets.source` dan `chat_messages.role` disimpan sebagai `String`** (`"BANK"`/`"EWALLET"`/`"CASH"` dan `"USER"`/`"ASSISTANT"`): enum `AssetSource` dan `ChatRole` saat ini berada di `ui.model` (dan `AssetSource` membawa `ImageVector` Compose), sedangkan paket `data.*` tidak boleh mengimpor `ui.*`. Pemetaan `String ↔ enum` dilakukan oleh repository/mapper di Fase 3. **[Perlu konfirmasi tim]**
- **`budgets.limit_value` disimpan sebagai `String` lewat TypeConverter `BigDecimal <-> String` (`toPlainString()`)**: menghindari kesalahan presisi floating-point untuk nilai `VALUE` (0 < value ≤ 1, mis. `"0.25"`); untuk tipe `RUPIAH`, berisi teks angka Rupiah (mis. `"500000"`). **[Perlu konfirmasi tim]**
- **Enum baru `domain/InputSource.kt` (`MANUAL`, `VOICE`, `RECEIPT`)**: ditambahkan di Fase 2 karena dipakai langsung oleh kolom `transactions.input_source` (spec §4.1).
- **Kebijakan Foreign Key & Index:**
  - `pockets.asset_id` → `assets.id` (`CASCADE`)
  - `transactions.asset_id` & `transactions.to_asset_id` → `assets.id` (`RESTRICT`: aset hanya bisa dihapus jika tidak punya transaksi)
  - `transactions.pocket_id` & `transactions.to_pocket_id` → `pockets.id` (`SET_NULL`: hapus kantong memindahkan transaksi ke Tak dialokasikan)
  - `budgets.source_asset_id` → `assets.id` (`SET_NULL`) dan `budgets.source_pocket_id` → `pockets.id` (`SET_NULL`)
  - `subscriptions.asset_id` → `assets.id` (`RESTRICT`: aset yang masih punya langganan aktif tidak bisa dihapus sebelum langganannya dipindah/dihapus) **[Keputusan baru — perlu konfirmasi tim]**
  - `subscriptions.pocket_id` → `pockets.id` (`SET_NULL`)
  - Index dipasang pada semua kolom foreign key, ditambah `transactions.date`, `transactions.category`, `budgets.category`, dan `subscriptions.next_due_date`.
- **Toggle notifikasi DataStore:** memakai tiga boolean (`budgetNearAlert`, `budgetOverAlert`, `dailyReminder`, semua default `true`), menyelaraskan dengan `MoreUiState` dari Fase 1.

## File Structure

```
gradle/libs.versions.toml                                           versi & library KSP, Room, DataStore, coroutines-test, androidx.test
build.gradle.kts                                                    plugin ksp & androidx.room (apply false)
app/build.gradle.kts                                                plugin ksp & androidx.room, schemaDirectory, coverage debug, deps
app/schemas/com.nucleus.rupiku.data.db.RupiKuDatabase/1.json        skema Room versi 1 (dihasilkan saat build)
app/src/main/AndroidManifest.xml                                    android:name=".RupiKuApplication"
app/src/main/java/com/nucleus/rupiku/
├── RupiKuApplication.kt                                            inisialisasi AppContainer
├── AppContainer.kt                                                 DI manual (database + userPreferences)
├── domain/InputSource.kt                                           enum MANUAL, VOICE, RECEIPT
└── data/
    ├── db/
    │   ├── Converters.kt                                           LocalDate, Category?, BigDecimal?
    │   ├── RupiKuDatabase.kt                                       @Database versi 1 + 6 DAO + build(context)
    │   ├── entity/
    │   │   ├── AssetEntity.kt
    │   │   ├── PocketEntity.kt
    │   │   ├── AssetWithPockets.kt
    │   │   ├── TransactionEntity.kt
    │   │   ├── BudgetEntity.kt
    │   │   ├── SubscriptionEntity.kt
    │   │   └── ChatMessageEntity.kt
    │   └── dao/
    │       ├── AssetDao.kt
    │       ├── PocketDao.kt
    │       ├── TransactionDao.kt
    │       ├── BudgetDao.kt
    │       ├── SubscriptionDao.kt
    │       └── ChatMessageDao.kt
    └── prefs/
        └── UserPreferencesRepository.kt                            UserPreferences + DataStore + kuota + alert level
app/src/test/java/com/nucleus/rupiku/data/
├── db/ConvertersTest.kt                                            unit test Converters (JVM)
└── prefs/UserPreferencesRepositoryTest.kt                          unit test DataStore (JVM, TemporaryFolder)
app/src/androidTest/java/com/nucleus/rupiku/data/db/                folder androidTest dibuat ulang (dihapus di Fase 1)
├── AssetAndPocketDaoTest.kt
├── TransactionDaoTest.kt
├── BudgetDaoTest.kt
└── SubscriptionAndChatDaoTest.kt
```

---

### Task 1: Dependensi dan plugin Gradle (Room, KSP, DataStore, Test)

**Files:**
- Modify: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`

**Interfaces:**
- Produces: plugin `com.google.devtools.ksp` dan `androidx.room`, dependensi `room-runtime`, `room-ktx`, `ksp(room-compiler)`, `room-testing`, `datastore-preferences`, `kotlinx-coroutines-test`, `androidx.test:core`, `androidx.test:runner`, serta konfigurasi `room { schemaDirectory("$projectDir/schemas") }` dan cakupan test pada buildType `debug`.

- [ ] **Step 1: Tambah versi, library, dan plugin di `gradle/libs.versions.toml`**

Di `[versions]` tambahkan:
```toml
ksp = "2.3.15"
room = "2.8.5"
datastore = "1.3.0"
coroutinesTest = "1.11.0"
androidxTestCore = "1.7.0"
androidxTestRunner = "1.7.0"
```

Di `[libraries]` tambahkan:
```toml
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-room-testing = { group = "androidx.room", name = "room-testing", version.ref = "room" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutinesTest" }
androidx-test-core = { group = "androidx.test", name = "core", version.ref = "androidxTestCore" }
androidx-test-runner = { group = "androidx.test", name = "runner", version.ref = "androidxTestRunner" }
```

Di `[plugins]` tambahkan:
```toml
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
androidx-room = { id = "androidx.room", version.ref = "room" }
```

- [ ] **Step 2: Daftarkan plugin di `build.gradle.kts` (root)**

```kotlin
// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.androidx.room) apply false
}
```

- [ ] **Step 3: Terapkan plugin, konfigurasi Room & coverage, dan tambah dependensi di `app/build.gradle.kts`**

Di blok `plugins`:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
}
```

Di blok `android { buildTypes { ... } }`, tambahkan blok `debug` di sebelah `release`:
```kotlin
    buildTypes {
        debug {
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
```

Di luar blok `android` (sejajar `android` dan `dependencies`), tambahkan blok `room`:
```kotlin
room {
    schemaDirectory("$projectDir/schemas")
}
```

Di blok `dependencies`, tambahkan:
```kotlin
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
```

- [ ] **Step 4: Verifikasi Gradle sync & debug build**

> **Catatan jaringan:** Unduh dependensi Room, KSP, DataStore, dan library test membutuhkan akses jaringan. Jalankan perintah Gradle di luar sandbox jika lingkungan sandbox memblokir jaringan. Jika ada ketidakcocokan versi dengan AGP 9.5.3 / Kotlin 2.2.10, sesuaikan ke rilis stabil terbaru yang kompatibel dan catat di commit.

Run: `./gradlew :app:assembleDebug --console=plain -q`
Expected: `BUILD SUCCESSFUL` tanpa error.

- [ ] **Step 5: Commit**

```bash
git add gradle/libs.versions.toml build.gradle.kts app/build.gradle.kts
git commit -m "chore: add room, ksp, datastore, and test dependencies"
```

---

### Task 2: Enum `InputSource` dan `Converters` (TDD, JVM)

**Files:**
- Create: `app/src/main/java/com/nucleus/rupiku/domain/InputSource.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/Converters.kt`
- Create: `app/src/test/java/com/nucleus/rupiku/data/db/ConvertersTest.kt`

**Interfaces:**
- Produces: `InputSource` (`MANUAL`, `VOICE`, `RECEIPT`); `Converters` dengan konversi `LocalDate? <-> String?`, `Category? <-> String?`, `BigDecimal? <-> String?`.

- [ ] **Step 1: Buat `InputSource.kt`**

```kotlin
package com.nucleus.rupiku.domain

/** Asal pencatatan transaksi (spec §4.1, FR-009, FR-038, FR-039). */
enum class InputSource {
    MANUAL,
    VOICE,
    RECEIPT,
}
```

- [ ] **Step 2: Tulis unit test gagal `ConvertersTest.kt` terlebih dahulu (TDD)**

```kotlin
package com.nucleus.rupiku.data.db

import com.nucleus.rupiku.domain.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun localDate_roundTripAndIsoFormat() {
        val date = LocalDate.of(2026, 12, 17)
        val raw = converters.fromLocalDate(date)
        assertEquals("2026-12-17", raw)
        assertEquals(date, converters.toLocalDate(raw))
    }

    @Test
    fun localDate_nullReturnsNull() {
        assertNull(converters.fromLocalDate(null))
        assertNull(converters.toLocalDate(null))
    }

    @Test
    fun category_roundTripAllEntriesViaKey() {
        Category.entries.forEach { category ->
            val raw = converters.fromCategory(category)
            assertEquals(category.key, raw)
            assertEquals(category, converters.toCategory(raw))
        }
    }

    @Test
    fun category_nullAndUnknownKeyReturnNull() {
        assertNull(converters.fromCategory(null))
        assertNull(converters.toCategory(null))
        assertNull(converters.toCategory("laundry"))
        assertNull(converters.toCategory(""))
    }

    @Test
    fun bigDecimal_roundTripPreservesPrecision() {
        val fraction = BigDecimal("0.25")
        val rawFraction = converters.fromBigDecimal(fraction)
        assertEquals("0.25", rawFraction)
        assertEquals(0, fraction.compareTo(converters.toBigDecimal(rawFraction)))

        val rupiah = BigDecimal("1500000")
        val rawRupiah = converters.fromBigDecimal(rupiah)
        assertEquals("1500000", rawRupiah)
        assertEquals(0, rupiah.compareTo(converters.toBigDecimal(rawRupiah)))
    }

    @Test
    fun bigDecimal_nullReturnsNull() {
        assertNull(converters.fromBigDecimal(null))
        assertNull(converters.toBigDecimal(null))
    }
}
```

Run: `./gradlew :app:testDebugUnitTest --tests "com.nucleus.rupiku.data.db.ConvertersTest" --console=plain`
Expected: gagal kompilasi (`Unresolved reference: Converters`).

- [ ] **Step 3: Implementasikan `Converters.kt`**

```kotlin
package com.nucleus.rupiku.data.db

import androidx.room.TypeConverter
import com.nucleus.rupiku.domain.Category
import java.math.BigDecimal
import java.time.LocalDate

class Converters {

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun fromCategory(value: Category?): String? = value?.key

    @TypeConverter
    fun toCategory(value: String?): Category? = value?.let(Category::fromKey)

    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? = value?.let(::BigDecimal)
}
```

- [ ] **Step 4: Jalankan unit test**

Run: `./gradlew :app:testDebugUnitTest --tests "com.nucleus.rupiku.data.db.ConvertersTest" --console=plain`
Expected: semua 6 test PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/nucleus/rupiku/domain/InputSource.kt \
        app/src/main/java/com/nucleus/rupiku/data/db/Converters.kt \
        app/src/test/java/com/nucleus/rupiku/data/db/ConvertersTest.kt
git commit -m "feat: add InputSource enum and Room type converters"
```

---

### Task 3: Entity Room dan relasi `AssetWithPockets`

**Files:**
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/entity/AssetEntity.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/entity/PocketEntity.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/entity/AssetWithPockets.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/entity/TransactionEntity.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/entity/BudgetEntity.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/entity/SubscriptionEntity.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/entity/ChatMessageEntity.kt`

**Interfaces:**
- Produces: 6 tabel Room sesuai spec §4.1 (`assets`, `pockets`, `transactions`, `budgets`, `subscriptions`, `chat_messages`) dan POJO relasi `AssetWithPockets`.

- [ ] **Step 1: Buat `AssetEntity.kt`, `PocketEntity.kt`, dan `AssetWithPockets.kt`**

`AssetEntity.kt`:
```kotlin
package com.nucleus.rupiku.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "provider")
    val provider: String,
    /** "BANK", "EWALLET", atau "CASH". */
    @ColumnInfo(name = "source")
    val source: String,
    @ColumnInfo(name = "balance")
    val balance: Long,
)
```

`PocketEntity.kt`:
```kotlin
package com.nucleus.rupiku.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pockets",
    foreignKeys = [
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["asset_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["asset_id"])],
)
data class PocketEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "asset_id")
    val assetId: Long,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "balance")
    val balance: Long,
)
```

`AssetWithPockets.kt`:
```kotlin
package com.nucleus.rupiku.data.db.entity

import androidx.room.Embedded
import androidx.room.Relation

data class AssetWithPockets(
    @Embedded
    val asset: AssetEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "asset_id",
    )
    val pockets: List<PocketEntity>,
)
```

- [ ] **Step 2: Buat `TransactionEntity.kt`**

```kotlin
package com.nucleus.rupiku.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import java.time.LocalDate

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["asset_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = PocketEntity::class,
            parentColumns = ["id"],
            childColumns = ["pocket_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["to_asset_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = PocketEntity::class,
            parentColumns = ["id"],
            childColumns = ["to_pocket_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["asset_id"]),
        Index(value = ["pocket_id"]),
        Index(value = ["to_asset_id"]),
        Index(value = ["to_pocket_id"]),
        Index(value = ["date"]),
        Index(value = ["category"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "type")
    val type: TransactionType,
    @ColumnInfo(name = "amount")
    val amount: Long,
    @ColumnInfo(name = "date")
    val date: LocalDate,
    /** Epoch millis waktu sistem saat pengguna menyimpan transaksi (dasar StreakCalculator). */
    @ColumnInfo(name = "recorded_at")
    val recordedAt: Long,
    @ColumnInfo(name = "note")
    val note: String = "",
    /** Null untuk pemasukan dan pindah dana. */
    @ColumnInfo(name = "category")
    val category: Category? = null,
    @ColumnInfo(name = "asset_id")
    val assetId: Long,
    @ColumnInfo(name = "pocket_id")
    val pocketId: Long? = null,
    @ColumnInfo(name = "to_asset_id")
    val toAssetId: Long? = null,
    @ColumnInfo(name = "to_pocket_id")
    val toPocketId: Long? = null,
    @ColumnInfo(name = "receipt_uri")
    val receiptUri: String? = null,
    @ColumnInfo(name = "input_source")
    val inputSource: InputSource = InputSource.MANUAL,
)
```

- [ ] **Step 3: Buat `BudgetEntity.kt`, `SubscriptionEntity.kt`, dan `ChatMessageEntity.kt`**

`BudgetEntity.kt`:
```kotlin
package com.nucleus.rupiku.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import java.math.BigDecimal
import java.time.LocalDate

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["source_asset_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = PocketEntity::class,
            parentColumns = ["id"],
            childColumns = ["source_pocket_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["source_asset_id"]),
        Index(value = ["source_pocket_id"]),
        Index(value = ["category"]),
    ],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "category")
    val category: Category,
    @ColumnInfo(name = "source_asset_id")
    val sourceAssetId: Long? = null,
    @ColumnInfo(name = "source_pocket_id")
    val sourcePocketId: Long? = null,
    @ColumnInfo(name = "limit_type")
    val limitType: LimitType,
    /** Untuk VALUE: 0 < value <= 1 (mis. 0.25); untuk RUPIAH: nominal Rupiah. */
    @ColumnInfo(name = "limit_value")
    val limitValue: BigDecimal,
    /** Batas dalam Rupiah yang dibekukan untuk periode berjalan (spec §4.1). */
    @ColumnInfo(name = "limit_amount")
    val limitAmount: Long,
    @ColumnInfo(name = "period")
    val period: BudgetPeriodType,
    @ColumnInfo(name = "repeat")
    val repeat: Boolean,
    @ColumnInfo(name = "daily_mode")
    val dailyMode: Boolean,
    @ColumnInfo(name = "finished")
    val finished: Boolean = false,
    @ColumnInfo(name = "start_date")
    val startDate: LocalDate,
    @ColumnInfo(name = "end_date")
    val endDate: LocalDate,
)
```

`SubscriptionEntity.kt`:
```kotlin
package com.nucleus.rupiku.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import java.time.LocalDate

@Entity(
    tableName = "subscriptions",
    foreignKeys = [
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["asset_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = PocketEntity::class,
            parentColumns = ["id"],
            childColumns = ["pocket_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["asset_id"]),
        Index(value = ["pocket_id"]),
        Index(value = ["next_due_date"]),
    ],
)
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "amount")
    val amount: Long,
    @ColumnInfo(name = "period")
    val period: BillingPeriod,
    /** Tanggal jatuh tempo asli (1-31) agar tanggal 31 kembali setelah Februari (spec §4.1). */
    @ColumnInfo(name = "due_day")
    val dueDay: Int,
    @ColumnInfo(name = "next_due_date")
    val nextDueDate: LocalDate,
    @ColumnInfo(name = "category")
    val category: Category,
    @ColumnInfo(name = "asset_id")
    val assetId: Long,
    @ColumnInfo(name = "pocket_id")
    val pocketId: Long? = null,
)
```

`ChatMessageEntity.kt`:
```kotlin
package com.nucleus.rupiku.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    /** "USER" atau "ASSISTANT". */
    @ColumnInfo(name = "role")
    val role: String,
    @ColumnInfo(name = "text")
    val text: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
)
```

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/nucleus/rupiku/data/db/entity/
git commit -m "feat: add Room entities and AssetWithPockets relation"
```

---

### Task 4: DAO Room (`AssetDao`, `PocketDao`, `TransactionDao`, `BudgetDao`, `SubscriptionDao`, `ChatMessageDao`)

**Files:**
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/dao/AssetDao.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/dao/PocketDao.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/dao/TransactionDao.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/dao/BudgetDao.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/dao/SubscriptionDao.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/dao/ChatMessageDao.kt`

**Interfaces:**
- Produces: 6 DAO sesuai kontrak spec §4.1 (termasuk `AssetDao.insert(): Long`, `TransactionDao.observeBetween`, `TransactionDao.observeYears`, `sumExpenseByCategoryBetween`, `getAllRecordedAt`, `BudgetDao.getActiveEndedBefore`, `SubscriptionDao.observeDueBy`).

- [ ] **Step 1: Buat `AssetDao.kt` dan `PocketDao.kt`**

`AssetDao.kt`:
```kotlin
package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import kotlinx.coroutines.flow.Flow

@Dao
interface AssetDao {

    /** Mengembalikan ID aset baru agar layar Tambah Aset bisa navigasi langsung ke asset/{newAssetId}. */
    @Insert
    suspend fun insert(asset: AssetEntity): Long

    @Update
    suspend fun update(asset: AssetEntity)

    @Delete
    suspend fun delete(asset: AssetEntity)

    @Query("SELECT * FROM assets WHERE id = :id")
    suspend fun getById(id: Long): AssetEntity?

    @Query("SELECT * FROM assets WHERE id = :id")
    fun observeById(id: Long): Flow<AssetEntity?>

    @Transaction
    @Query("SELECT * FROM assets ORDER BY id ASC")
    fun observeAllWithPockets(): Flow<List<AssetWithPockets>>

    @Query("UPDATE assets SET balance = balance + :delta WHERE id = :id")
    suspend fun adjustBalance(id: Long, delta: Long)
}
```

`PocketDao.kt`:
```kotlin
package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.nucleus.rupiku.data.db.entity.PocketEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PocketDao {

    @Insert
    suspend fun insert(pocket: PocketEntity): Long

    @Insert
    suspend fun insertAll(pockets: List<PocketEntity>): List<Long>

    @Update
    suspend fun update(pocket: PocketEntity)

    @Delete
    suspend fun delete(pocket: PocketEntity)

    @Query("SELECT * FROM pockets WHERE asset_id = :assetId ORDER BY id ASC")
    fun observeByAsset(assetId: Long): Flow<List<PocketEntity>>

    @Query("SELECT * FROM pockets WHERE asset_id = :assetId ORDER BY id ASC")
    suspend fun getByAsset(assetId: Long): List<PocketEntity>

    @Query("SELECT COALESCE(SUM(balance), 0) FROM pockets WHERE asset_id = :assetId")
    suspend fun sumBalanceByAsset(assetId: Long): Long

    @Query("UPDATE pockets SET balance = balance + :delta WHERE id = :id")
    suspend fun adjustBalance(id: Long, delta: Long)
}
```

- [ ] **Step 2: Buat `TransactionDao.kt`**

```kotlin
package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.Category
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TransactionDao {

    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE id = :id")
    fun observeById(id: Long): Flow<TransactionEntity?>

    @Query("SELECT * FROM transactions ORDER BY date DESC, recorded_at DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query(
        "SELECT * FROM transactions " +
            "WHERE date BETWEEN :start AND :end " +
            "ORDER BY date DESC, recorded_at DESC, id DESC"
    )
    fun observeBetween(start: LocalDate, end: LocalDate): Flow<List<TransactionEntity>>

    @Query("SELECT DISTINCT substr(date, 1, 4) AS year FROM transactions ORDER BY year DESC")
    fun observeYears(): Flow<List<String>>

    @Query(
        "SELECT * FROM transactions " +
            "WHERE asset_id = :assetId OR to_asset_id = :assetId " +
            "ORDER BY date DESC, recorded_at DESC, id DESC"
    )
    fun observeByAsset(assetId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT COUNT(*) FROM transactions WHERE asset_id = :assetId OR to_asset_id = :assetId")
    suspend fun countByAsset(assetId: Long): Int

    @Query(
        "SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE type = 'EXPENSE' AND category = :category AND date BETWEEN :start AND :end"
    )
    suspend fun sumExpenseByCategoryBetween(
        category: Category,
        start: LocalDate,
        end: LocalDate,
    ): Long

    @Query(
        "SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE type = 'EXPENSE' AND category = :category AND date BETWEEN :start AND :end"
    )
    fun observeSumExpenseByCategoryBetween(
        category: Category,
        start: LocalDate,
        end: LocalDate,
    ): Flow<Long>

    @Query("SELECT recorded_at FROM transactions ORDER BY recorded_at ASC")
    suspend fun getAllRecordedAt(): List<Long>
}
```

- [ ] **Step 3: Buat `BudgetDao.kt`, `SubscriptionDao.kt`, dan `ChatMessageDao.kt`**

`BudgetDao.kt`:
```kotlin
package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.domain.Category
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface BudgetDao {

    @Insert
    suspend fun insert(budget: BudgetEntity): Long

    @Update
    suspend fun update(budget: BudgetEntity)

    @Delete
    suspend fun delete(budget: BudgetEntity)

    @Query("SELECT * FROM budgets WHERE id = :id")
    suspend fun getById(id: Long): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE id = :id")
    fun observeById(id: Long): Flow<BudgetEntity?>

    @Query("SELECT * FROM budgets WHERE finished = 0 ORDER BY id ASC")
    fun observeActive(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY finished ASC, id ASC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE finished = 0 AND category = :category ORDER BY id ASC")
    suspend fun getActiveByCategory(category: Category): List<BudgetEntity>

    /** Untuk BudgetRepository.refreshPeriods(today) di Fase 3: bajet aktif yang sudah melewati end_date. */
    @Query("SELECT * FROM budgets WHERE finished = 0 AND end_date < :today ORDER BY id ASC")
    suspend fun getActiveEndedBefore(today: LocalDate): List<BudgetEntity>
}
```

`SubscriptionDao.kt`:
```kotlin
package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface SubscriptionDao {

    @Insert
    suspend fun insert(subscription: SubscriptionEntity): Long

    @Update
    suspend fun update(subscription: SubscriptionEntity)

    @Delete
    suspend fun delete(subscription: SubscriptionEntity)

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun getById(id: Long): SubscriptionEntity?

    @Query("SELECT * FROM subscriptions ORDER BY next_due_date ASC, id ASC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE next_due_date <= :date ORDER BY next_due_date ASC, id ASC")
    fun observeDueBy(date: LocalDate): Flow<List<SubscriptionEntity>>
}
```

`ChatMessageDao.kt`:
```kotlin
package com.nucleus.rupiku.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatMessageDao {

    @Insert
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("SELECT * FROM chat_messages ORDER BY created_at ASC, id ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAll()
}
```

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/nucleus/rupiku/data/db/dao/
git commit -m "feat: add Room DAOs for all tables"
```

---

### Task 5: `RupiKuDatabase` dan ekspor skema v1

**Files:**
- Create: `app/src/main/java/com/nucleus/rupiku/data/db/RupiKuDatabase.kt`
- Generated (commit): `app/schemas/com.nucleus.rupiku.data.db.RupiKuDatabase/1.json`

**Interfaces:**
- Produces: `RupiKuDatabase` dengan 6 DAO abstrak dan `RupiKuDatabase.build(context)`.

- [ ] **Step 1: Buat `RupiKuDatabase.kt`**

```kotlin
package com.nucleus.rupiku.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nucleus.rupiku.data.db.dao.AssetDao
import com.nucleus.rupiku.data.db.dao.BudgetDao
import com.nucleus.rupiku.data.db.dao.ChatMessageDao
import com.nucleus.rupiku.data.db.dao.PocketDao
import com.nucleus.rupiku.data.db.dao.SubscriptionDao
import com.nucleus.rupiku.data.db.dao.TransactionDao
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity

@Database(
    entities = [
        AssetEntity::class,
        PocketEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        SubscriptionEntity::class,
        ChatMessageEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class RupiKuDatabase : RoomDatabase() {

    abstract fun assetDao(): AssetDao
    abstract fun pocketDao(): PocketDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        const val DB_NAME = "rupiku.db"

        fun build(context: Context): RupiKuDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                RupiKuDatabase::class.java,
                DB_NAME,
            ).build()
    }
}
```

- [ ] **Step 2: Build debug untuk memverifikasi KSP dan ekspor skema Room**

Run: `./gradlew :app:assembleDebug --console=plain -q && ls -la app/schemas/com.nucleus.rupiku.data.db.RupiKuDatabase/1.json`
Expected: build sukses tanpa peringatan Room tentang missing index/foreign key; file `1.json` terbentuk.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/nucleus/rupiku/data/db/RupiKuDatabase.kt \
        app/schemas/com.nucleus.rupiku.data.db.RupiKuDatabase/1.json
git commit -m "feat: add RupiKuDatabase v1 and exported schema"
```

---

### Task 6: `UserPreferencesRepository` (DataStore Preferences, TDD di JVM)

**Files:**
- Create: `app/src/main/java/com/nucleus/rupiku/data/prefs/UserPreferencesRepository.kt`
- Create: `app/src/test/java/com/nucleus/rupiku/data/prefs/UserPreferencesRepositoryTest.kt`

**Interfaces:**
- Produces: `UserPreferences`, `Context.userPreferencesDataStore`, `UserPreferencesRepository` dengan:
  - `preferences: Flow<UserPreferences>` (default: `budgetNearAlert = true`, `budgetOverAlert = true`, `dailyReminder = true`, `hasLoggedIn = false`, `earnedBadges = emptySet()`)
  - `setBudgetNearAlert`, `setBudgetOverAlert`, `setDailyReminder`, `setHasLoggedIn`, `addEarnedBadge`
  - Kuota harian atomik: `tryConsumeChatQuota(today)` (`CHAT_DAILY_LIMIT = 20`), `observeRemainingChatQuota(today)`, `tryConsumeSmartInputQuota(today)` (`SMART_INPUT_DAILY_LIMIT = 30`), `observeRemainingSmartInputQuota(today)`
  - Level peringatan per bajet & periode: `lastAlertLevel(budgetId, startDate): Int`, `setLastAlertLevel(budgetId, startDate, level)` berkunci `alert_level_<budgetId>_<startDate>`
  - `clear()`

- [ ] **Step 1: Tulis unit test gagal `UserPreferencesRepositoryTest.kt` terlebih dahulu (TDD)**

Setiap test membuat file DataStore baru di `TemporaryFolder` dengan `PreferenceDataStoreFactory.create` dan `backgroundScope` milik `runTest` sehingga terisolasi penuh dan cepat di JVM.

```kotlin
package com.nucleus.rupiku.data.prefs

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

class UserPreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun TestScope.createRepo(name: String = "prefs"): UserPreferencesRepository {
        val file = File(tempFolder.newFolder(), "$name.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { file },
        )
        return UserPreferencesRepository(dataStore)
    }

    @Test
    fun defaultsMatchMoreUiState() = runTest {
        val repo = createRepo()
        val prefs = repo.preferences.first()
        assertTrue(prefs.budgetNearAlert)
        assertTrue(prefs.budgetOverAlert)
        assertTrue(prefs.dailyReminder)
        assertFalse(prefs.hasLoggedIn)
        assertEquals(emptySet<Int>(), prefs.earnedBadges)
    }

    @Test
    fun togglesLoginAndBadgesPersist() = runTest {
        val repo = createRepo()
        repo.setBudgetNearAlert(false)
        repo.setBudgetOverAlert(false)
        repo.setDailyReminder(false)
        repo.setHasLoggedIn(true)
        repo.addEarnedBadge(3)
        repo.addEarnedBadge(7)
        repo.addEarnedBadge(3) // duplikat tidak menggandakan

        val prefs = repo.preferences.first()
        assertFalse(prefs.budgetNearAlert)
        assertFalse(prefs.budgetOverAlert)
        assertFalse(prefs.dailyReminder)
        assertTrue(prefs.hasLoggedIn)
        assertEquals(setOf(3, 7), prefs.earnedBadges)
    }

    @Test
    fun chatQuota_consumesUpToLimitAndResetsNextDay() = runTest {
        val repo = createRepo()
        val day1 = LocalDate.of(2026, 12, 17)
        val day2 = LocalDate.of(2026, 12, 18)

        assertEquals(UserPreferencesRepository.CHAT_DAILY_LIMIT, repo.observeRemainingChatQuota(day1).first())

        repeat(UserPreferencesRepository.CHAT_DAILY_LIMIT) {
            assertTrue("harus berhasil pada konsumsi ke-${it + 1}", repo.tryConsumeChatQuota(day1))
        }
        assertEquals(0, repo.observeRemainingChatQuota(day1).first())
        assertFalse(repo.tryConsumeChatQuota(day1))

        // Hari berganti -> kuota penuh lagi
        assertEquals(UserPreferencesRepository.CHAT_DAILY_LIMIT, repo.observeRemainingChatQuota(day2).first())
        assertTrue(repo.tryConsumeChatQuota(day2))
        assertEquals(UserPreferencesRepository.CHAT_DAILY_LIMIT - 1, repo.observeRemainingChatQuota(day2).first())
    }

    @Test
    fun smartInputQuota_independentFromChatAndResetsNextDay() = runTest {
        val repo = createRepo()
        val day1 = LocalDate.of(2026, 12, 17)
        val day2 = LocalDate.of(2026, 12, 18)

        assertTrue(repo.tryConsumeChatQuota(day1))
        assertEquals(UserPreferencesRepository.SMART_INPUT_DAILY_LIMIT, repo.observeRemainingSmartInputQuota(day1).first())

        repeat(UserPreferencesRepository.SMART_INPUT_DAILY_LIMIT) {
            assertTrue(repo.tryConsumeSmartInputQuota(day1))
        }
        assertEquals(0, repo.observeRemainingSmartInputQuota(day1).first())
        assertFalse(repo.tryConsumeSmartInputQuota(day1))

        assertEquals(UserPreferencesRepository.SMART_INPUT_DAILY_LIMIT, repo.observeRemainingSmartInputQuota(day2).first())
        assertTrue(repo.tryConsumeSmartInputQuota(day2))
    }

    @Test
    fun alertLevel_isolatedByBudgetIdAndStartDate() = runTest {
        val repo = createRepo()
        val dec = LocalDate.of(2026, 12, 1)
        val jan = LocalDate.of(2027, 1, 1)

        assertEquals(0, repo.lastAlertLevel(1L, dec))

        repo.setLastAlertLevel(budgetId = 1L, startDate = dec, level = 80)
        repo.setLastAlertLevel(budgetId = 2L, startDate = dec, level = 100)

        assertEquals(80, repo.lastAlertLevel(1L, dec))
        assertEquals(100, repo.lastAlertLevel(2L, dec))
        // Periode baru untuk budget yang sama belum terkirim
        assertEquals(0, repo.lastAlertLevel(1L, jan))
    }

    @Test
    fun clear_resetsAllPreferencesQuotasAndAlerts() = runTest {
        val repo = createRepo()
        val today = LocalDate.of(2026, 12, 17)
        repo.setBudgetNearAlert(false)
        repo.setHasLoggedIn(true)
        repo.addEarnedBadge(30)
        repo.tryConsumeChatQuota(today)
        repo.tryConsumeSmartInputQuota(today)
        repo.setLastAlertLevel(1L, LocalDate.of(2026, 12, 1), 100)

        repo.clear()

        val prefs = repo.preferences.first()
        assertTrue(prefs.budgetNearAlert)
        assertFalse(prefs.hasLoggedIn)
        assertEquals(emptySet<Int>(), prefs.earnedBadges)
        assertEquals(UserPreferencesRepository.CHAT_DAILY_LIMIT, repo.observeRemainingChatQuota(today).first())
        assertEquals(UserPreferencesRepository.SMART_INPUT_DAILY_LIMIT, repo.observeRemainingSmartInputQuota(today).first())
        assertEquals(0, repo.lastAlertLevel(1L, LocalDate.of(2026, 12, 1)))
    }
}
```

Run: `./gradlew :app:testDebugUnitTest --tests "com.nucleus.rupiku.data.prefs.UserPreferencesRepositoryTest" --console=plain`
Expected: gagal kompilasi (`Unresolved reference: UserPreferencesRepository`).

- [ ] **Step 2: Implementasikan `UserPreferencesRepository.kt`**

```kotlin
package com.nucleus.rupiku.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rupiku_user_preferences",
)

data class UserPreferences(
    val budgetNearAlert: Boolean = true,
    val budgetOverAlert: Boolean = true,
    val dailyReminder: Boolean = true,
    val hasLoggedIn: Boolean = false,
    val earnedBadges: Set<Int> = emptySet(),
)

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) {

    val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            budgetNearAlert = prefs[KEY_BUDGET_NEAR_ALERT] ?: true,
            budgetOverAlert = prefs[KEY_BUDGET_OVER_ALERT] ?: true,
            dailyReminder = prefs[KEY_DAILY_REMINDER] ?: true,
            hasLoggedIn = prefs[KEY_HAS_LOGGED_IN] ?: false,
            earnedBadges = prefs[KEY_EARNED_BADGES]
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet()
                ?: emptySet(),
        )
    }

    suspend fun setBudgetNearAlert(enabled: Boolean) {
        dataStore.edit { it[KEY_BUDGET_NEAR_ALERT] = enabled }
    }

    suspend fun setBudgetOverAlert(enabled: Boolean) {
        dataStore.edit { it[KEY_BUDGET_OVER_ALERT] = enabled }
    }

    suspend fun setDailyReminder(enabled: Boolean) {
        dataStore.edit { it[KEY_DAILY_REMINDER] = enabled }
    }

    suspend fun setHasLoggedIn(loggedIn: Boolean) {
        dataStore.edit { it[KEY_HAS_LOGGED_IN] = loggedIn }
    }

    suspend fun addEarnedBadge(days: Int) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_EARNED_BADGES].orEmpty()
            prefs[KEY_EARNED_BADGES] = current + days.toString()
        }
    }

    fun observeRemainingChatQuota(today: LocalDate): Flow<Int> =
        observeRemainingQuota(KEY_CHAT_QUOTA_DATE, KEY_CHAT_QUOTA_COUNT, CHAT_DAILY_LIMIT, today)

    suspend fun tryConsumeChatQuota(today: LocalDate): Boolean =
        tryConsumeQuota(KEY_CHAT_QUOTA_DATE, KEY_CHAT_QUOTA_COUNT, CHAT_DAILY_LIMIT, today)

    fun observeRemainingSmartInputQuota(today: LocalDate): Flow<Int> =
        observeRemainingQuota(
            KEY_SMART_INPUT_QUOTA_DATE,
            KEY_SMART_INPUT_QUOTA_COUNT,
            SMART_INPUT_DAILY_LIMIT,
            today,
        )

    suspend fun tryConsumeSmartInputQuota(today: LocalDate): Boolean =
        tryConsumeQuota(
            KEY_SMART_INPUT_QUOTA_DATE,
            KEY_SMART_INPUT_QUOTA_COUNT,
            SMART_INPUT_DAILY_LIMIT,
            today,
        )

    suspend fun lastAlertLevel(budgetId: Long, startDate: LocalDate): Int =
        dataStore.data.first()[alertLevelKey(budgetId, startDate)] ?: 0

    suspend fun setLastAlertLevel(budgetId: Long, startDate: LocalDate, level: Int) {
        dataStore.edit { it[alertLevelKey(budgetId, startDate)] = level }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private fun observeRemainingQuota(
        dateKey: Preferences.Key<String>,
        countKey: Preferences.Key<Int>,
        limit: Int,
        today: LocalDate,
    ): Flow<Int> = dataStore.data.map { prefs ->
        val used = if (prefs[dateKey] == today.toString()) prefs[countKey] ?: 0 else 0
        (limit - used).coerceAtLeast(0)
    }

    private suspend fun tryConsumeQuota(
        dateKey: Preferences.Key<String>,
        countKey: Preferences.Key<Int>,
        limit: Int,
        today: LocalDate,
    ): Boolean {
        val todayText = today.toString()
        var consumed = false
        dataStore.edit { prefs ->
            val used = if (prefs[dateKey] == todayText) prefs[countKey] ?: 0 else 0
            if (used < limit) {
                prefs[dateKey] = todayText
                prefs[countKey] = used + 1
                consumed = true
            }
        }
        return consumed
    }

    private fun alertLevelKey(budgetId: Long, startDate: LocalDate): Preferences.Key<Int> =
        intPreferencesKey("alert_level_${budgetId}_$startDate")

    companion object {
        const val CHAT_DAILY_LIMIT = 20
        const val SMART_INPUT_DAILY_LIMIT = 30

        private val KEY_BUDGET_NEAR_ALERT = booleanPreferencesKey("budget_near_alert")
        private val KEY_BUDGET_OVER_ALERT = booleanPreferencesKey("budget_over_alert")
        private val KEY_DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        private val KEY_HAS_LOGGED_IN = booleanPreferencesKey("has_logged_in")
        private val KEY_EARNED_BADGES = stringSetPreferencesKey("earned_badges")

        private val KEY_CHAT_QUOTA_DATE = stringPreferencesKey("chat_quota_date")
        private val KEY_CHAT_QUOTA_COUNT = intPreferencesKey("chat_quota_count")
        private val KEY_SMART_INPUT_QUOTA_DATE = stringPreferencesKey("smart_input_date")
        private val KEY_SMART_INPUT_QUOTA_COUNT = intPreferencesKey("smart_input_count")
    }
}
```

- [ ] **Step 3: Jalankan unit test**

Run: `./gradlew :app:testDebugUnitTest --tests "com.nucleus.rupiku.data.prefs.UserPreferencesRepositoryTest" --console=plain`
Expected: semua 6 test PASS.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/nucleus/rupiku/data/prefs/UserPreferencesRepository.kt \
        app/src/test/java/com/nucleus/rupiku/data/prefs/UserPreferencesRepositoryTest.kt
git commit -m "feat: add UserPreferencesRepository with daily quotas and alert levels"
```

---

### Task 7: `AppContainer` dan `RupiKuApplication`

**Files:**
- Create: `app/src/main/java/com/nucleus/rupiku/AppContainer.kt`
- Create: `app/src/main/java/com/nucleus/rupiku/RupiKuApplication.kt`
- Modify: `app/src/main/AndroidManifest.xml`

**Interfaces:**
- Produces: `AppContainer(context)` dengan `database: RupiKuDatabase` dan `userPreferences: UserPreferencesRepository` (diinisialisasi secara `lazy`); `RupiKuApplication.container`. Layar UI tidak disentuh.

- [ ] **Step 1: Buat `AppContainer.kt`**

```kotlin
package com.nucleus.rupiku

import android.content.Context
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.prefs.userPreferencesDataStore

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: RupiKuDatabase by lazy {
        RupiKuDatabase.build(appContext)
    }

    val userPreferences: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext.userPreferencesDataStore)
    }
}
```

- [ ] **Step 2: Buat `RupiKuApplication.kt`**

```kotlin
package com.nucleus.rupiku

import android.app.Application

class RupiKuApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
```

- [ ] **Step 3: Daftarkan `RupiKuApplication` di `app/src/main/AndroidManifest.xml`**

Tambahkan atribut `android:name=".RupiKuApplication"` pada elemen `<application>`:
```xml
    <application
        android:name=".RupiKuApplication"
        android:allowBackup="true"
```

- [ ] **Step 4: Verifikasi build debug dan startup aplikasi di emulator**

Run: `./gradlew :app:assembleDebug --console=plain -q`
Expected: `BUILD SUCCESSFUL`. Jika emulator `Medium_Phone` berjalan, pasang debug APK dan pastikan aplikasi terbuka normal seperti akhir Fase 1 tanpa crash.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/nucleus/rupiku/AppContainer.kt \
        app/src/main/java/com/nucleus/rupiku/RupiKuApplication.kt \
        app/src/main/AndroidManifest.xml
git commit -m "feat: add AppContainer and RupiKuApplication"
```

---

### Task 8: Instrumented test DAO (Room in-memory di emulator)

**Files:**
- Create: `app/src/androidTest/java/com/nucleus/rupiku/data/db/AssetAndPocketDaoTest.kt`
- Create: `app/src/androidTest/java/com/nucleus/rupiku/data/db/TransactionDaoTest.kt`
- Create: `app/src/androidTest/java/com/nucleus/rupiku/data/db/BudgetDaoTest.kt`
- Create: `app/src/androidTest/java/com/nucleus/rupiku/data/db/SubscriptionAndChatDaoTest.kt`

**Interfaces:**
- Verifies: semua query DAO, return ID `insert()`, relasi `AssetWithPockets`, `adjustBalance`, foreign key (`CASCADE`, `RESTRICT` pada aset bertransaksi & berlangganan, `SET_NULL` saat hapus kantong), `observeBetween` inklusif, `observeYears` distinct desc, `sumExpenseByCategoryBetween`, round-trip `Category = null` & `BigDecimal("0.25")`, banyak bajet aktif satu kategori, urutan langganan & chat.

- [ ] **Step 1: Buat `AssetAndPocketDaoTest.kt`**

```kotlin
package com.nucleus.rupiku.data.db

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class AssetAndPocketDaoTest {

    private lateinit var db: RupiKuDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            RupiKuDatabase::class.java,
        ).build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertReturnsGeneratedIdAndObserveAllWithPockets() = runTest {
        val assetId = db.assetDao().insert(
            AssetEntity(name = "BCA Utama", provider = "BCA", source = "BANK", balance = 2_000_000L),
        )
        assertTrue(assetId > 0L)

        val pocketIds = db.pocketDao().insertAll(
            listOf(
                PocketEntity(assetId = assetId, name = "Makan", balance = 700_000L),
                PocketEntity(assetId = assetId, name = "Kost", balance = 800_000L),
            ),
        )
        assertEquals(2, pocketIds.size)

        val all = db.assetDao().observeAllWithPockets().first()
        assertEquals(1, all.size)
        assertEquals("BCA Utama", all.first().asset.name)
        assertEquals(listOf("Makan", "Kost"), all.first().pockets.map { it.name })
        assertEquals(1_500_000L, db.pocketDao().sumBalanceByAsset(assetId))
    }

    @Test
    fun adjustBalanceUpdatesAssetAndPocket() = runTest {
        val assetId = db.assetDao().insert(
            AssetEntity(name = "GoPay", provider = "GoPay", source = "EWALLET", balance = 500_000L),
        )
        val pocketId = db.pocketDao().insert(
            PocketEntity(assetId = assetId, name = "Jajan", balance = 200_000L),
        )

        db.assetDao().adjustBalance(assetId, -50_000L)
        db.pocketDao().adjustBalance(pocketId, -50_000L)

        assertEquals(450_000L, db.assetDao().getById(assetId)?.balance)
        assertEquals(150_000L, db.pocketDao().getByAsset(assetId).single().balance)
    }

    @Test
    fun deleteAssetCascadesPocketsWhenNoTransactions() = runTest {
        val assetId = db.assetDao().insert(
            AssetEntity(name = "Tunai", provider = "Tunai", source = "CASH", balance = 100_000L),
        )
        db.pocketDao().insert(PocketEntity(assetId = assetId, name = "Darurat", balance = 50_000L))

        val asset = db.assetDao().getById(assetId)!!
        db.assetDao().delete(asset)

        assertTrue(db.pocketDao().getByAsset(assetId).isEmpty())
    }

    @Test
    fun deleteAssetWithTransactionThrowsConstraintException() = runTest {
        val assetId = db.assetDao().insert(
            AssetEntity(name = "BCA", provider = "BCA", source = "BANK", balance = 1_000_000L),
        )
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 25_000L,
                date = LocalDate.of(2026, 12, 17),
                recordedAt = 1_797_500_000_000L,
                category = Category.MAKANAN,
                assetId = assetId,
            ),
        )

        val asset = db.assetDao().getById(assetId)!!
        try {
            db.assetDao().delete(asset)
            fail("Seharusnya melempar SQLiteConstraintException karena aset masih punya transaksi")
        } catch (_: SQLiteConstraintException) {
            // diharapkan
        }
    }
}
```

- [ ] **Step 2: Buat `TransactionDaoTest.kt`**

```kotlin
package com.nucleus.rupiku.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class TransactionDaoTest {

    private lateinit var db: RupiKuDatabase
    private var assetA: Long = 0L
    private var assetB: Long = 0L
    private var pocketA: Long = 0L

    @Before
    fun setUp() = runTest {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            RupiKuDatabase::class.java,
        ).build()
        assetA = db.assetDao().insert(
            AssetEntity(name = "BCA", provider = "BCA", source = "BANK", balance = 2_000_000L),
        )
        assetB = db.assetDao().insert(
            AssetEntity(name = "GoPay", provider = "GoPay", source = "EWALLET", balance = 500_000L),
        )
        pocketA = db.pocketDao().insert(
            PocketEntity(assetId = assetA, name = "Makan", balance = 500_000L),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun deletePocketSetsTransactionPocketIdToNull() = runTest {
        val txId = db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 20_000L,
                date = LocalDate.of(2026, 12, 10),
                recordedAt = 1000L,
                category = Category.MAKANAN,
                assetId = assetA,
                pocketId = pocketA,
            ),
        )

        db.pocketDao().delete(db.pocketDao().getByAsset(assetA).single())

        val reloaded = db.transactionDao().getById(txId)!!
        assertEquals(assetA, reloaded.assetId)
        assertNull(reloaded.pocketId)
    }

    @Test
    fun observeBetweenIsInclusiveAndObserveYearsDistinctDesc() = runTest {
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 10_000L,
                date = LocalDate.of(2025, 11, 30),
                recordedAt = 100L,
                category = Category.MINUMAN,
                assetId = assetA,
            ),
        )
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 15_000L,
                date = LocalDate.of(2026, 12, 1),
                recordedAt = 200L,
                category = Category.MAKANAN,
                assetId = assetA,
            ),
        )
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 30_000L,
                date = LocalDate.of(2026, 12, 31),
                recordedAt = 300L,
                category = Category.MAKANAN,
                assetId = assetA,
            ),
        )
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 5_000L,
                date = LocalDate.of(2027, 1, 1),
                recordedAt = 400L,
                category = Category.MAKANAN,
                assetId = assetA,
            ),
        )

        val dec = db.transactionDao().observeBetween(
            start = LocalDate.of(2026, 12, 1),
            end = LocalDate.of(2026, 12, 31),
        ).first()
        assertEquals(listOf(30_000L, 15_000L), dec.map { it.amount })

        val years = db.transactionDao().observeYears().first()
        assertEquals(listOf("2027", "2026", "2025"), years)
    }

    @Test
    fun sumExpenseByCategoryBetweenIgnoresIncomeTransferOtherCategoryAndOutOfRange() = runTest {
        val start = LocalDate.of(2026, 12, 1)
        val end = LocalDate.of(2026, 12, 31)

        // Dihitung
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 25_000L,
                date = LocalDate.of(2026, 12, 5),
                recordedAt = 1L,
                category = Category.MAKANAN,
                assetId = assetA,
            ),
        )
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 35_000L,
                date = LocalDate.of(2026, 12, 20),
                recordedAt = 2L,
                category = Category.MAKANAN,
                assetId = assetB,
            ),
        )
        // Diabaikan: kategori lain
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 100_000L,
                date = LocalDate.of(2026, 12, 10),
                recordedAt = 3L,
                category = Category.TRANSPORTASI,
                assetId = assetA,
            ),
        )
        // Diabaikan: pemasukan (category null)
        val incomeId = db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.INCOME,
                amount = 1_000_000L,
                date = LocalDate.of(2026, 12, 12),
                recordedAt = 4L,
                category = null,
                assetId = assetA,
                inputSource = InputSource.VOICE,
            ),
        )
        // Diabaikan: pindah dana
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.TRANSFER,
                amount = 200_000L,
                date = LocalDate.of(2026, 12, 13),
                recordedAt = 5L,
                category = null,
                assetId = assetA,
                toAssetId = assetB,
            ),
        )
        // Diabaikan: di luar rentang
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 50_000L,
                date = LocalDate.of(2026, 11, 30),
                recordedAt = 6L,
                category = Category.MAKANAN,
                assetId = assetA,
            ),
        )

        assertEquals(60_000L, db.transactionDao().sumExpenseByCategoryBetween(Category.MAKANAN, start, end))
        assertEquals(60_000L, db.transactionDao().observeSumExpenseByCategoryBetween(Category.MAKANAN, start, end).first())

        val reloadedIncome = db.transactionDao().getById(incomeId)!!
        assertNull(reloadedIncome.category)
        assertEquals(InputSource.VOICE, reloadedIncome.inputSource)
        assertEquals(2, db.transactionDao().countByAsset(assetB))
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), db.transactionDao().getAllRecordedAt())
    }
}
```

- [ ] **Step 3: Buat `BudgetDaoTest.kt`**

```kotlin
package com.nucleus.rupiku.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class BudgetDaoTest {

    private lateinit var db: RupiKuDatabase
    private var assetId: Long = 0L
    private var pocketId: Long = 0L

    @Before
    fun setUp() = runTest {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            RupiKuDatabase::class.java,
        ).build()
        assetId = db.assetDao().insert(
            AssetEntity(name = "BCA", provider = "BCA", source = "BANK", balance = 2_000_000L),
        )
        pocketId = db.pocketDao().insert(
            PocketEntity(assetId = assetId, name = "Makan", balance = 800_000L),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun bigDecimalRoundTripAndMultipleActiveBudgetsPerCategory() = runTest {
        val id1 = db.budgetDao().insert(
            BudgetEntity(
                name = "Makan harian",
                category = Category.MAKANAN,
                sourceAssetId = assetId,
                sourcePocketId = pocketId,
                limitType = LimitType.VALUE,
                limitValue = BigDecimal("0.25"),
                limitAmount = 200_000L,
                period = BudgetPeriodType.MONTHLY,
                repeat = true,
                dailyMode = true,
                finished = false,
                startDate = LocalDate.of(2026, 12, 1),
                endDate = LocalDate.of(2026, 12, 31),
            ),
        )
        db.budgetDao().insert(
            BudgetEntity(
                name = "Makan enak",
                category = Category.MAKANAN,
                sourceAssetId = assetId,
                sourcePocketId = null,
                limitType = LimitType.RUPIAH,
                limitValue = BigDecimal("300000"),
                limitAmount = 300_000L,
                period = BudgetPeriodType.MONTHLY,
                repeat = false,
                dailyMode = false,
                finished = false,
                startDate = LocalDate.of(2026, 11, 1),
                endDate = LocalDate.of(2026, 11, 30),
            ),
        )
        db.budgetDao().insert(
            BudgetEntity(
                name = "Makan selesai",
                category = Category.MAKANAN,
                limitType = LimitType.RUPIAH,
                limitValue = BigDecimal("100000"),
                limitAmount = 100_000L,
                period = BudgetPeriodType.WEEKLY,
                repeat = false,
                dailyMode = false,
                finished = true,
                startDate = LocalDate.of(2026, 10, 5),
                endDate = LocalDate.of(2026, 10, 11),
            ),
        )

        val reloaded = db.budgetDao().getById(id1)!!
        assertEquals(0, BigDecimal("0.25").compareTo(reloaded.limitValue))

        val active = db.budgetDao().observeActive().first()
        assertEquals(listOf("Makan harian", "Makan enak"), active.map { it.name })

        val activeMakanan = db.budgetDao().getActiveByCategory(Category.MAKANAN)
        assertEquals(2, activeMakanan.size)

        val ended = db.budgetDao().getActiveEndedBefore(LocalDate.of(2026, 12, 17))
        assertEquals(listOf("Makan enak"), ended.map { it.name })
    }

    @Test
    fun deletePocketSetsBudgetSourcePocketIdToNull() = runTest {
        val budgetId = db.budgetDao().insert(
            BudgetEntity(
                name = "Makan harian",
                category = Category.MAKANAN,
                sourceAssetId = assetId,
                sourcePocketId = pocketId,
                limitType = LimitType.RUPIAH,
                limitValue = BigDecimal("500000"),
                limitAmount = 500_000L,
                period = BudgetPeriodType.MONTHLY,
                repeat = true,
                dailyMode = true,
                startDate = LocalDate.of(2026, 12, 1),
                endDate = LocalDate.of(2026, 12, 31),
            ),
        )

        db.pocketDao().delete(db.pocketDao().getByAsset(assetId).single())

        val reloaded = db.budgetDao().getById(budgetId)!!
        assertEquals(assetId, reloaded.sourceAssetId)
        assertNull(reloaded.sourcePocketId)
    }
}
```

- [ ] **Step 4: Buat `SubscriptionAndChatDaoTest.kt`**

```kotlin
package com.nucleus.rupiku.data.db

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class SubscriptionAndChatDaoTest {

    private lateinit var db: RupiKuDatabase
    private var assetId: Long = 0L
    private var pocketId: Long = 0L

    @Before
    fun setUp() = runTest {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            RupiKuDatabase::class.java,
        ).build()
        assetId = db.assetDao().insert(
            AssetEntity(name = "GoPay", provider = "GoPay", source = "EWALLET", balance = 500_000L),
        )
        pocketId = db.pocketDao().insert(
            PocketEntity(assetId = assetId, name = "Langganan", balance = 200_000L),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun subscriptionsOrderedByNextDueDateAndFilteredByDueBy() = runTest {
        db.subscriptionDao().insert(
            SubscriptionEntity(
                name = "iCloud+",
                amount = 15_000L,
                period = BillingPeriod.MONTHLY,
                dueDay = 31,
                nextDueDate = LocalDate.of(2027, 1, 31),
                category = Category.LANGGANAN,
                assetId = assetId,
                pocketId = pocketId,
            ),
        )
        val spotifyId = db.subscriptionDao().insert(
            SubscriptionEntity(
                name = "Spotify",
                amount = 54_990L,
                period = BillingPeriod.MONTHLY,
                dueDay = 19,
                nextDueDate = LocalDate.of(2026, 12, 19),
                category = Category.LANGGANAN,
                assetId = assetId,
                pocketId = pocketId,
            ),
        )

        val all = db.subscriptionDao().observeAll().first()
        assertEquals(listOf("Spotify", "iCloud+"), all.map { it.name })

        val dueThisMonth = db.subscriptionDao().observeDueBy(LocalDate.of(2026, 12, 31)).first()
        assertEquals(listOf("Spotify"), dueThisMonth.map { it.name })

        // Hapus kantong -> pocket_id langganan jadi null
        db.pocketDao().delete(db.pocketDao().getByAsset(assetId).single())
        assertNull(db.subscriptionDao().getById(spotifyId)?.pocketId)

        // Hapus aset yang masih punya langganan -> RESTRICT
        try {
            db.assetDao().delete(db.assetDao().getById(assetId)!!)
            fail("Seharusnya melempar SQLiteConstraintException karena aset masih punya langganan")
        } catch (_: SQLiteConstraintException) {
            // diharapkan
        }
    }

    @Test
    fun chatMessagesOrderedByCreatedAtThenIdAndClearedOnDeleteAll() = runTest {
        db.chatMessageDao().insert(ChatMessageEntity(role = "USER", text = "Halo", createdAt = 100L))
        db.chatMessageDao().insert(ChatMessageEntity(role = "ASSISTANT", text = "Hai!", createdAt = 100L))
        db.chatMessageDao().insert(ChatMessageEntity(role = "USER", text = "Boleh beli kopi?", createdAt = 200L))

        val messages = db.chatMessageDao().observeAll().first()
        assertEquals(listOf("Halo", "Hai!", "Boleh beli kopi?"), messages.map { it.text })

        db.chatMessageDao().deleteAll()
        assertTrue(db.chatMessageDao().observeAll().first().isEmpty())
    }
}
```

- [ ] **Step 5: Jalankan instrumented test di emulator `Medium_Phone`**

Pastikan emulator `Medium_Phone` aktif (`adb devices`), lalu jalankan:
Run: `./gradlew :app:connectedDebugAndroidTest --console=plain`
Expected: semua instrumented test (4 kelas test DAO) PASS.

- [ ] **Step 6: Commit**

```bash
git add app/src/androidTest/java/com/nucleus/rupiku/data/db/
git commit -m "test: add Room DAO instrumented tests"
```

---

### Task 9: Pemeriksaan akhir Fase 2

**Files:**
- Modify: `AGENTS.md` (bagian Status)
- Modify (jika ada keputusan baru yang disetujui): `docs/DECISIONS.md`, `docs/superpowers/specs/2026-12-15-rupiku-android-design.md`

- [ ] **Step 1: Jalankan seluruh test, build, dan lint**

Run:
```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug :app:connectedDebugAndroidTest --console=plain
```
Expected: semua unit test JVM (Fase 1 + Fase 2) PASS, semua instrumented test DAO PASS, build debug & lint lulus tanpa error.

- [ ] **Step 2: Cek laporan cakupan paket `data` (target ≥ 80%)**

Cari nama task laporan coverage yang tersedia di AGP 9.5.3:
```bash
./gradlew :app:tasks --all | grep -i coverage
```
Jalankan task coverage yang ditemukan (mis. `createDebugCoverageReport` atau `createDebugUnitTestCoverageReport` + laporan AndroidTest) dan periksa cakupan paket `com.nucleus.rupiku.data` mencapai ≥ 80%.

- [ ] **Step 3: Perbarui dokumentasi**

- Perbarui bagian `## Status` di `AGENTS.md`: tandai **Fase 2 (Database)** selesai, langkah berikutnya menyusun rencana **Fase 3 (Logika, Repository, Firebase & AI)**.
- Jika keputusan baru di rencana ini sudah disetujui pemilik proyek (FK `RESTRICT` pada `subscriptions.asset_id`, `assets.source` & `chat_messages.role` sebagai `String`, `budgets.limit_value` sebagai `BigDecimal`-string), catat secara ringkas di `docs/DECISIONS.md` dan `docs/superpowers/specs/2026-12-15-rupiku-android-design.md`.
- Catatan untuk pemilik proyek: perbarui diagram ERD di `docs/PAB Final Project - Nucleus.docx` untuk mencerminkan kolom tambahan spec §4.1 (`recorded_at`, `input_source`, `name`, `limit_amount`, `due_day`).

- [ ] **Step 4: Commit akhir Fase 2 dan laporkan**

```bash
git add AGENTS.md docs/
git commit -m "docs: mark phase 2 database complete and record schema decisions"
```
(Sesuaikan daftar file jika hanya `AGENTS.md` yang berubah.) Berhenti dan minta pemilik proyek memeriksa hasil Fase 2 sebelum memulai Fase 3.

---

> **Prasyarat sebelum Fase 3:** Pemilik proyek perlu menyiapkan **Firebase** (`google-services.json`, autentikasi Google, dan Firebase AI Logic sesuai spec §7.1) terlebih dahulu sebelum rencana/implementasi Fase 3 dimulai, karena `FirebaseAuthRepository` dan `GeminiFinanceAssistant` dibangun di Fase 3. Jangan pernah men-commit `google-services.json`.
