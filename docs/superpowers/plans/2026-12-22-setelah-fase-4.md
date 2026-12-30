# Setelah Fase 4 — Implementation Plan

> **For agentic workers:** Jangan dikerjakan sebelum Fase 4 selesai dan diperiksa pemilik proyek. Setelah itu, kerjakan per task (superpowers:subagent-driven-development atau superpowers:executing-plans).

**Goal:** Dua pekerjaan yang ditunda pemilik proyek pada 22 Desember 2026: Ubah aset (saldo total, kantong, hapus aset) dan menampilkan foto struk di aplikasi dengan Coil.

**Architecture:** Melanjutkan ViewModel dan komponen dari [rencana Fase 4](2026-12-22-fase-4-viewmodel.md), dengan Global Constraints yang sama. Skema database tidak berubah.

**Spec:** [DECISIONS.md](../../DECISIONS.md) §4, spec §2 (Coil).

## Usulan yang belum dikonfirmasi pemilik proyek

- Mengubah saldo tidak dicatat sebagai transaksi, sama seperti Atur kantong, jadi laporan tidak berubah.
- Menghapus aset **tidak menghapus riwayat transaksinya**, supaya laporan bulan lalu tetap benar. Nama asetnya tampil sebagai "Aset dihapus", dan transaksi itu tidak bisa diubah atau dihapus lagi karena saldonya sudah tidak ada.
- Bajet yang memakai aset itu tetap berjalan tanpa sumber dana. Batas berbentuk value menjadi Rupiah sebesar batas yang sedang berlaku.
- Langganan tetap ada. Saat dibayar, pengguna memilih sumber dana baru, lalu pilihan itu disimpan untuk tagihan berikutnya.

---

### Task 1: Ubah dan hapus aset

**Files:**
- Create: `ui/asset/EditAssetSheets.kt`
- Modify: `data/repository/{AssetRepository,RoomAssetRepository,RoomSubscriptionRepository}.kt`, `ui/model/FundSources.kt`, `AssetViewModel.kt`, `AssetDetailUiState.kt`, `AssetDetailScreen.kt`, `PocketAllocationEditor.kt`, `TransactionViewModel.kt`, `HomeViewModel.kt`, `ui/model/Reports.kt`
- Test: `androidTest/data/repository/{RoomAssetRepositoryTest,RoomSubscriptionRepositoryTest}.kt`, `FundSourcesTest.kt`, `AssetViewModelTest.kt`, `TransactionViewModelTest.kt`, `HomeViewModelTest.kt`, `ReportsTest.kt`

**Interfaces — Produces:**

```kotlin
// AssetRepository
/** Saldo dan kantong disimpan bersama: keduanya berhasil atau keduanya batal. */
suspend fun updateAsset(assetId: Long, balance: Long, pockets: List<PocketInput>)
suspend fun deleteAsset(assetId: Long)

// ui/model/FundSources.kt
const val DELETED_ASSET = "Aset dihapus"     // hasil labelOf jika asetnya sudah tidak ada

// AssetDetailUiState
val balanceInput: Long? = null        // terisi hanya di Ubah aset; null di Atur kantong
val isConfirmingDelete: Boolean = false
val editorTotal: Long get() = balanceInput ?: asset.balance

// event baru
BalanceChanged(balance: Long), DeleteAssetClicked, DeleteAssetDismissed, DeleteAssetConfirmed
```

- [ ] **Step 1: Test gagal repository** (instrumented, `RoomAssetRepositoryTest`):

```kotlin
@Test
fun hapusAsetMempertahankanRiwayatDanMelepasBajet() = runTest {
    val bca = assets.addAsset("BCA", "BCA", "BANK", 1_000_000)
    transactions.add(expense(assetId = bca, amount = 25_000))
    budgets.add(valueBudget(source = FundSource(bca, null), value = "0.25"), today)
    val limit = db.budgetDao().getAll().single().limitAmount

    assets.deleteAsset(bca)

    assertNull(db.assetDao().getById(bca))
    assertEquals(1, db.transactionDao().getAll().size)
    val budget = db.budgetDao().getAll().single()
    assertNull(budget.sourceAssetId)
    assertEquals(LimitType.RUPIAH, budget.limitType)
    assertEquals(0, budget.limitValue.compareTo(limit.toBigDecimal()))
    assertEquals(limit, budget.limitAmount)
}
```

  `expense` dan `valueBudget` adalah helper kecil di file test itu. Kasus lain:
  - `updateAsset(bca, 2_000_000, [Utama 500_000])` → saldo 2.000.000, Tak dialokasikan 1.500.000, tidak ada transaksi baru.
  - Total kantong melebihi saldo baru → `InsufficientBalanceException`, saldo dan kantong lama tidak berubah. Saldo minus ditolak.
  - Aset dihapus → kantongnya ikut terhapus dan aset lain tidak berubah.
  - Transaksi milik aset yang dihapus: `update` dan `delete` melempar, dan saldo aset lain (tujuan pindah dana) tidak berubah.
  - Langganan milik aset yang dihapus: `pay` dengan sumber baru berhasil dan sumber baru itu tersimpan di langganan. Jika aset lamanya masih ada, sumber langganan tidak berubah.
- [ ] **Step 2: Implementasi repository.** Isi transaksi `savePockets` dipindah ke `private suspend fun writePockets(assetId, pockets)` yang dipakai kedua fungsi simpan, termasuk validasinya:

```kotlin
override suspend fun updateAsset(assetId: Long, balance: Long, pockets: List<PocketInput>) {
    require(balance >= 0) { "Saldo aset minus" }
    db.withTransaction {
        checkNotNull(db.assetDao().getById(assetId)) { "Aset $assetId tidak ada" }
        db.assetDao().updateBalance(assetId, balance)
        writePockets(assetId, pockets)
    }
}

/** Riwayat transaksi sengaja tidak dihapus agar laporan lama tetap benar. */
override suspend fun deleteAsset(assetId: Long) = db.withTransaction {
    val asset = db.assetDao().getById(assetId) ?: return@withTransaction
    writePockets(assetId, emptyList()) // melepas kantong dari transaksi, bajet, dan langganan
    db.budgetDao().getAll().filter { it.sourceAssetId == assetId }.forEach {
        val limit = if (it.limitType == LimitType.VALUE) it.limitAmount.toBigDecimal() else it.limitValue
        db.budgetDao().update(it.copy(sourceAssetId = null, limitType = LimitType.RUPIAH, limitValue = limit))
    }
    db.assetDao().delete(asset)
}
```

  DAO dan skema tidak berubah, jadi tidak perlu migrasi. Id aset memakai AUTOINCREMENT, sehingga aset baru tidak pernah mewarisi riwayat aset lama.
- [ ] **Step 3: Test gagal ViewModel:**
  - Ubah aset memuat saldo dan kantong sekarang. Simpan memanggil `updateAsset` sekali walau diketuk dua kali. Total kantong melebihi saldo → tombol Simpan nonaktif.
  - `DeleteAssetClicked` hanya membuka konfirmasi. Batal tidak menghapus apa pun. `DeleteAssetConfirmed` memanggil `deleteAsset` sekali, lalu `isMissing` setelah `SaveSettled`. Gagal → konfirmasi tetap terbuka dengan pesan "Aset belum terhapus. Coba lagi."
  - `labelOf` untuk aset yang tidak ada → "Aset dihapus" (test lama yang mengharapkan teks kosong diperbarui).
  - Transaksi yang aset asal atau tujuannya sudah dihapus → tombol simpan dan hapus nonaktif, dengan keterangan "Aset transaksi ini sudah dihapus, jadi transaksinya tidak bisa diubah atau dihapus."
  - Tagihan yang aset sumbernya sudah dihapus → pilihan sumber kosong dan tombol Bayar nonaktif sampai pengguna memilih sumber baru.
  - Pemasukan ke aset yang sudah dihapus tetap dihitung di laporan sebagai "Aset dihapus".
- [ ] **Step 4:** Implementasi ViewModel. Pesan sementara "Ubah aset belum tersedia." dihapus.
- [ ] **Step 5: Pop-up** di `EditAssetSheets.kt`, memakai komponen yang sudah ada karena papan desainnya belum ada:
  - **Ubah aset**: `StepBottomSheet` berisi kolom "Saldo total", `PocketAllocationEditor`, tombol Simpan, dan tombol teks merah "Hapus aset" di bawahnya. Aset tanpa kantong membuka daftar kosong.
  - **Hapus aset**: `StepBottomSheet` seperti `LogoutConfirmSheet`, berjudul "Hapus <nama aset>?", dengan isi "Saldo <nominal> dan semua kantongnya akan dihapus dari RupiKu. Riwayat transaksi tetap ada, tetapi tidak bisa diubah lagi. Tindakan ini tidak bisa dibatalkan." Tombolnya "Hapus aset" (merah) dan "Batal".
  - `PocketAllocationEditor` selalu menampilkan tombol hapus kantong. Sekarang kantong terakhir tidak bisa dihapus karena tombolnya hanya muncul jika kantongnya lebih dari satu.
- [ ] **Step 6:** Unit dan instrumented test lulus. Commit `feat: tambah ubah dan hapus aset`.

### Task 2: Foto struk di Ubah transaksi

> **Sudah digantikan** (26 Des 2026) oleh [rencana Finishing 1](2026-12-26-finishing-1.md): foto struk tampil di halaman konfirmasi dan Ubah transaksi tanpa Coil. Jangan dikerjakan lagi.

**Files:** Modify `gradle/libs.versions.toml`, `app/build.gradle.kts`, `ui/transaction/TransactionFormScreen.kt`. Create `ui/transaction/ReceiptPhoto.kt`.

- [ ] **Step 1:** Tambah dependency Coil untuk Compose (cek versi stabil terbaru di dokumentasi resminya saat mengerjakan).
- [ ] **Step 2:** Ubah transaksi yang punya struk menampilkan baris "Foto struk"; ketuk membuka `StepBottomSheet` berisi `AsyncImage` dari `File(context.filesDir, receiptUri)`. File hilang → "Foto tidak ditemukan di HP ini."
- [ ] **Step 3:** Periksa di emulator dengan foto tegak dan mendatar, serta file yang sudah dihapus. Commit `feat: tampilkan foto struk di Ubah transaksi`.
