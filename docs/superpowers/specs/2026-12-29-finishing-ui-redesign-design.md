# Desain Re-design Halaman & Pop-up Pasca Fase Utama (`finishing-2`)

**Tanggal:** 2026-12-29  
**Branch target:** `finishing-2`  
**Ruang lingkup:** Menyelaraskan tampilan dan interaksi halaman serta pop-up yang ditambahkan sejak `main` (`fase-5-sistem`) agar sesuai dengan bahasa desain RupiKu (tipografi `Plus Jakarta Sans`, `HeaderSheetLayout`, `StepBottomSheet`, palet adaptif `RupiKuColors` Terang & Gelap).

---

## Tujuan & Batasan

- **Tujuan:** Membuat seluruh layar dan pop-up baru terasa menyatu dengan layar inti RupiKu (Beranda, Detail Aset, Bajet), lebih ringkas dipindai, tidak terasa seperti template AI generik, serta melengkapi fitur **Edit Aset (ubah nama aset)**.
- **Non-tujuan:** Mengubah skema database Room (tidak perlu migrasi versi), mengubah logika parser AI/offline, atau merombak layar fase utama yang sudah memiliki papan desain final.
- **Anti-tujuan:** Gaya visual "AI assistant" (orb biru berpendar, gradien neon, ikon sparkle) di pop-up suara; viewfinder kamera gelap palsu sebelum kamera sistem dibuka; atau menumpuk tombol outline besar di bawah halaman konfirmasi.

---

## Pendekatan yang Dipilih

| Opsi | Ringkasan | Trade-off |
|---|---|---|
| **A. Re-design in-place memakai komponen & token RupiKu (Dipilih)** | Perbarui `TransactionDetailPage`, `ReceiptReview`, `VoiceInputSheet`, `CameraInputSheet`, `TransactionFormSheets`, dan `AssetDetailScreen` di tempat, plus ekstrak indikator morph-sukses bersama dari `MorphSaveButton.kt` dan tambah `renameAsset` di `AssetRepository`. | Perubahan terfokus, minim risiko regresi navigasi/state, langsung mendukung mode Terang & Gelap. |
| B. Pisahkan halaman Konfirmasi dari `TransactionDetailPage` sepenuhnya | Buat layar baru terpisah dari mode *Ubah transaksi*. | Menduplikasi hampir seluruh baris detail dan handler sheet; menambah beban perawatan. |

**Keputusan:** **Opsi A**, dengan membedakan header & susunan konten secara bersih antara mode *Konfirmasi* dan mode *Ubah transaksi* di `TransactionFormHeader` / `TransactionDetailPage`, serta menambahkan dukungan `renameAsset` pada repository aset.

---

## Rincian Desain per Bagian

### 1. Halaman Konfirmasi Catat Transaksi (`TransactionFormScreen.kt`, `TransactionDetailPage.kt`, `ReceiptReview.kt`)
- **Hero Header:**
  - `TopBar` menampilkan judul `"Konfirmasi transaksi"`, tombol kembali di kiri, dan tombol ikon kaca kontekstual di kanan (ikon mikrofon untuk *Ulangi suara* saat `inputSource == VOICE`, atau ikon kamera untuk *Ganti foto struk* saat `receiptUri != null`). Tombol outline besar *Ulangi suara* dan *Ganti foto struk* di bagian bawah halaman dihapus.
  - Di bawah `TopBar`, tampil pill kaca sumber transaksi (mis. `Pengeluaran · Scan struk`, `Pengeluaran · Suara`, `Pengeluaran`, `Pemasukan`, `Pindah dana`) diikuti **Nominal hero** (`Display36` / `"Belum terisi"`) yang dapat diketuk langsung (dengan ikon pensil kecil) untuk mengubah nominal.
- **Konten Lembar Putih:**
  - **Banner Peringatan Kontekstual:** Kotak info pasif *"Cocokkan dulu isinya sebelum menyimpan."* dihapus. Banner hanya tampil saat ada field wajib kosong (`missingFields`), saldo kurang (dilengkapi tombol pil cepat `"Pindah dana dulu"` di dalam kartu peringatan), atau kantong asal & tujuan sama pada Transfer.
  - **Kartu Struk & Rincian Barang Terpadu:** Jika ada foto struk / item, tampil satu kartu rapi: header thumbnail foto struk ringkas yang bisa diketuk untuk perbesar/ringkas (`expanded`), daftar barang dengan chevron edit, lalu footer berisi `Total barang` dan tombol teks ringkas `+ Tambah barang` (menggantikan `OutlineButton` penuh di luar kartu). Catatan selisih nominal tetap muncul di bawah kartu bila `total != amount`.
  - **Kartu Rincian Terpadu:** Baris `Nama produk` (untuk non-transfer saat konfirmasi) masuk di baris teratas kartu rincian bersama `Kategori`, `Bajet` (Pengeluaran), `Sumber dana / Masuk ke / Dari & Ke kantong`, dan `Tanggal`.
  - **Catatan:** Satu kolom `RupiKuTextField` ringkas di bawah kartu rincian.
- **Footer Aksi:** Garis pemisah halus di atas baris tombol `Batal` + `PrimaryButton` (`Simpan pengeluaran` / `Simpan pemasukan` / `Pindahkan`) dengan `morphOnClick = true`.

### 2. Edit Aset & Hapus Aset (`AssetDetailScreen.kt`, `AssetDetailUiState.kt`, `AssetViewModel.kt`, `AssetRepository.kt`, `AssetDao.kt`)
- **Edit Aset (`EditAssetSheet`):**
  - Dibuka dari tombol pensil `"Ubah aset"` di `TopBar` `AssetDetailScreen` (menggantikan pesan `"Ubah aset belum tersedia."`).
  - Berupa `StepBottomSheet` clean tanpa banyak outline, berjudul `"Ubah aset"` dengan **ikon 3D sumber aset** (`ic_aset_bank.webp` untuk Bank, ikon 3D dompet `ic_belum_ada_aset.webp` untuk Tunai & Dompet digital).
  - Menampilkan strip konteks lembut `Note` tanpa border (jenis aset, jumlah kantong, saldo saat ini, dan chip `"Saldo tetap aman"`).
  - Input `Nama aset` berlatar lembut `Note` (tanpa garis border tebal) dengan counter `n/30` dan validasi real-time (tidak kosong, maksimal 30 karakter, tidak duplikat case-insensitive).
  - Baris aksi pil: `Batal` (fill lembut `Note`, tanpa outline) sejajar dengan `Simpan nama` (`PrimaryButton` morph 1 detik loading → centang hijau `✓`).
  - Di bawahnya: tombol pil `Hapus aset` (fill lembut `ErrorTint` tanpa border + ikon tempat sampah) yang menutup lembar edit dan membuka konfirmasi **Hapus Aset** (`DeleteAssetSheet`).
- **Hapus Aset (`DeleteAssetSheet`):**
  - Leading **ikon 3D hapus (`ic_hapus_aset.webp`, 36dp)** di judul `"Hapus <Nama Aset>?"`.
  - Grid **2×2** tile lembut `Note` tanpa border (*Saldo aset*, *Kantong*, *Transaksi & struk*, *Tagihan langganan*) diikuti catatan singkat rata tengah.
  - Tombol pil `Hapus permanen` (merah solid) dan `Batal` (fill lembut `Note`, tanpa outline).

### 3. Pop-up Voice (`VoiceInputSheet.kt`) — Clean Minimalis + Morph Lingkaran Merekam
- **Desain clean tanpa banyak outline:** Permukaan lembut `Note` untuk kotak transkrip dan tombol sekunder (tanpa garis border bertumpuk), dan **teks selalu netral (`Ink` / `Secondary`)** — saat gagal, **hanya transisi lingkarannya yang merah**, bukan teksnya.
- **Morph pure-stroke tanpa background fill di seluruh fase (`60dp`):**
  1. **Merekam (`LISTENING`):** 5 bar audio monokrom `Ink` mengambang bersih di atas lembar (tanpa background lingkaran).
  2. **Menyiapkan (`PROCESSING`, minimal 1 detik):** Bar audio menyatu ke tengah dan bermorphing mulus menjadi busur spinner `Ink` tanpa fill berputar minimal `1000ms`; teks menjadi `"Menyiapkan transaksi…"`.
  3. **Berhasil (`SUCCESS`):** Busur spinner menutup menjadi cincin garis hijau emerald (`RupiKuColors.Safe`, tanpa fill) + halo garis tipis + centang `✓` yang digambar bertahap + haptic, judul `"Transaksi siap"`, lalu menutup otomatis ke **Konfirmasi transaksi**.
  4. **Gagal (`ERROR`):** Busur spinner berubah menjadi cincin garis merah (`RupiKuColors.Error`, tanpa fill) + ikon `×` + getar horizontal + halo garis merah (seluruh teks tetap netral `Ink` / `Secondary`), lalu bermorphing kembali ke ikon mikrofon bersih tanpa fill dan tombol **`Ulangi bicara`** muncul di bawah.

### 4. Pop-up Camera / Scan Struk (`CameraInputSheet.kt`)
- **Tahap Pilih / Ambil (`CAPTURE`):**
  - Menghapus kotak viewfinder gelap 216dp dan garis putus-putus.
  - Tampilan clean rata tengah seperti Pop-up Voice: **ikon 3D clay scan struk (`ic_scan_struk.webp`)** bergaya `icon/kategori` (`94dp`) mengambang bersih tanpa bingkai, judul `"Foto atau pilih gambar struk"`, subteks singkat, lalu tombol pil `"Ambil foto struk"` (solid `Ink`) dan `"Pilih gambar dari galeri"` (fill lembut `Note`, tanpa outline).
- **Tahap Memindai (`SCANNING`):**
  - Kartu kerangka struk `Note` tanpa border dengan beam pindai biru berjejak lembut, judul `"Membaca isi struk…"`, dan subteks rata tengah.

### 5. Pop-up Lainnya (`TransactionFormSheets.kt`)
- **Belum Ada Aset (`TxSheet.NEEDS_ASSET`):**
  - Layout clean rata tengah tanpa border dengan **ikon 3D clay dompet (`ic_belum_ada_aset.webp`)** bergaya `icon/kategori` (putih + biru `#0177E6` + koin Rp kuning `#F9C23C`), judul `"Tambahkan aset dulu"`, deskripsi singkat, kartu tip lembut `Note` khusus pemasukan pertama, dan tombol pil solid `Ink` `"Tambah aset sekarang"`.
- **Pilih Bajet (`BudgetPicker`):**
  - Tanpa kotak border luar; setiap bajet adalah kartu lembut `Note` radius 20dp dengan **ikon 3D kategori masing-masing (`CategoryIcon`, 40dp)** di kiri, nama bajet + label sisa/lebih berwarna status (`Safe` / `Warning` / `Error`), mini progress bar 5dp di bawahnya, dan indikator centang bulat di kanan (opsi terpilih memakai ring halus `Ink`). Diikuti kartu lembut `"Tanpa bajet"`.

### 6. Halaman Tambah Aset (`AddAssetScreen.kt`)
- **Grid kotak persegi 4 kolom seperti `CategoryTileGrid`:**
  - Rasio `1:1`, jarak `10dp`, radius `12dp`, latar `White` + border `1.5dp TileBorder` (dan efek `tiltLiftCard` seperti tile kategori).
  - **Bank & Dompet digital:** Logo resmi proporsional (`maxHeight = 20dp`, `maxWidth = 56dp`) dari `icon/banks/` & `icon/ewallet/` di atas label `Small12` dengan latar 100% transparan baik di mode Terang maupun Gelap (varian gelap `ic_asset_*_dark.webp` mencerahkan teks hitam/navy agar tajam tanpa kotak putih). Tile `"Lainnya"` memakai gaya `Note` + garis putus-putus seperti `"+ Baru"` pada `CategoryTileGrid`.
  - **Tunai:** Tile kotak `1:1` yang seragam dengan ikon 3D dompet `ic_belum_ada_aset.webp` (`34dp`) + label `"Tunai"`.

### 7. Transisi Loading Minimal 1 Detik & Morph Berhasil (`MorphSaveButton.kt`, `ViewModelSupport.kt`, `TransactionViewModel.kt`)
- **`launchSave` (`ViewModelSupport.kt`):**
  - Tambahkan parameter `minLoadingMs: Long = 1000L` (default 1 detik).
  - Catat waktu mulai (`elapsedRealtime` / `nanoTime` atau `delay` sisa waktu setelah `block()` selesai) agar fase `SaveMorphStatus.LOADING` tampil minimal **1 detik** sebelum beralih ke `SaveMorphStatus.SUCCESS` (dan morph menjadi lingkaran hijau `✓`).
  - Berlaku otomatis untuk simpan catatan transaksi (baru & ubah), simpan nama aset, simpan kantong, dan aksi simpan lain yang memakai `launchSave`.
- **Komponen Bersama `MorphStatusCircle` (`MorphSaveButton.kt`):**
  - Ekstrak animasi lingkaran loading → pop hijau `Safe` + halo + centang `✓` yang digambar bertahap agar dipakai bersama oleh `VoiceInputSheet` (saat `PROCESSING` → `SUCCESS`) dengan nuansa yang identik 100% dengan `MorphSavePrimaryButton`.

### 8. Halaman Aktivitas, Line Chart Tren, & Laporan (`ActivityScreen.kt`, `HistoryTab.kt`, `ActivityTrendCard.kt`, `ActivityViewModel.kt`, `ActivityUiState.kt`)
- **Header:** Tombol **Laporan** dipindah ke kanan atas header (sejajar judul `"Aktivitas"`) berupa pil kaca berlabel `"Laporan"` + ikon grafik agar jelas dan terpisah dari kontrol riwayat.
- **Pemisahan peran periode Aktivitas vs Laporan:**
  - **Aktivitas (`HISTORY`):** fokus memantau **bulan saat ini** dan **1 bulan sebelumnya** lewat pemilih 2 bulan bermorph geser (`Des 2026 | Nov 2026`).
  - **Laporan (`REPORT`):** memantau data historis bulanan dari awal pemakaian hingga **H-1 bulan saat ini** (`YearMonth.from(today).minusMonths(1)`). Pemilih periode mingguan dihapus karena Laporan khusus bulanan (header menampilkan judul `"Laporan bulanan"` + pemilih bulan/tahun). Membuka Laporan otomatis mengarah ke H-1 bulan ini dan menonaktifkan bulan berjalan/mendatang di pemilih bulan.
- **Ringkasan 5 Insight & Progress Line pada Halaman Laporan (`ReportTab.kt`, `ReportChartData.kt`):**
  - Tengah *circle chart* bersih tanpa tulisan *"Ketuk ikon/kategori untuk detail"*; hanya menampilkan label & nominal total (dan saat kategori dipilih menampilkan `% · N transaksi`).
  - Tepat di bawah *circle chart* dan indikator titik (saat tampilan utama), ditampilkan blok insight bersih tanpa border berat:
    1. **Satu kartu gabungan Hemat / Boros (berbasis sisa uang = Pemasukan − Pengeluaran vs periode sebelumnya):** menampilkan status *Hemat dari \<bulan lalu\>* / *Lebih boros dari \<bulan lalu\>* dengan nominal selisih Rupiah, pil persentase, dan keterangan *Sisa Rp... dari pemasukan Rp...* (atau *Menyisihkan X% pemasukan* jika belum ada pembanding bulan lalu).
    2. **Jumlah transaksi** (kartu `Note` kiri baris 1).
    3. **Rata-rata harian total** (kartu `Note` kanan baris 1: total periode ÷ jumlah hari dalam bulan tersebut).
    4. **Kategori hemat** (kartu `Note` kiri baris 2: kategori dengan penurunan terbesar dibanding periode sebelumnya, dapat diketuk untuk langsung membuka detail kategori).
    5. **Kategori boros** (kartu `Note` kanan baris 2: kategori dengan kenaikan terbesar dibanding periode sebelumnya, dapat diketuk untuk langsung membuka detail kategori).
  - **Rincian kategori bergaya Progress Line:** mengganti card kotak ber-border menjadi daftar garis progres (*progress line*) bersih dengan ikon kategori, nama (+ tag `Terbesar`), jumlah transaksi, nominal + `%`, dan garis progres berwarna sesuai irisan donut.
  - **Detail kategori:** menampilkan tombol pil `← Semua`, 2 kartu ringkas khusus kategori (**Rata-rata / transaksi** dan **Vs bulan lalu**), serta daftar transaksi kategori dalam kartu `Note` bersih baca-saja.
- **Line Chart Tren 2 Bulan (`ActivityTrendCard.kt`):**
  - Tampil di atas tab jenis pada halaman Aktivitas **khusus untuk Pengeluaran (`Semua`/`Keluar`) dan Pemasukan (`Masuk`)**; disembunyikan otomatis saat tab `Pindah` dipilih.
  - **Garis utuh (solid)** + area lembut + titik ujung menampilkan tren kumulatif bulan berjalan; **garis putus-putus (dashed)** menampilkan tren bulan sebelumnya.
  - Total bulan terpilih dan badge kesimpulan selisih (`"12% lebih hemat vs Nov"`) diletakkan proporsional di kiri atas kartu, legenda di kanan atas, dan sumbu tanggal (`1 · 10 · 20 · 30`) tersebar merata selebar chart.
- **Kontrol Riwayat & Pop-up Filter (`FilterHistorySheet`):**
  - Tab jenis 1 baris (`Semua · Keluar · Masuk · Pindah`) dengan transisi morph garis bawah geser, strip ringkas `Filter: ... · Hapus` saat filter aktif.
  - Pop-up Filter memakai 1 baris segmen `Jenis` (morph geser), grid 4 kolom `CategoryTileGrid` yang otomatis menyesuaikan jenis transaksi (`forExpense` / `forIncome`), serta **Jenis aset** (*Bank*, *E-Wallet*, *Tunai*) dalam kotak persegi 1:1 dengan ikon 3D (`ic_aset_bank.webp`, `ic_aset_ewallet.webp`, `ic_belum_ada_aset.webp`).

### 9. Halaman Bajet & Penghapusan Keterikatan Sumber Dana (`finishing-3`)
- **Indikator Bajet — Segmented Gauge (`HalfRing.kt`, `BudgetScreen.kt`):**
  - Mengganti lengkung solid dengan **Segmented Gauge** (25 segmen radial melengkung 180°, warna aktif dinamis sesuai status *Aman* / *Hampir habis* / *Melebihi batas*).
  - Di bawah gauge ditampilkan **3-metric glass pill strip** (`Terpakai · Sisa/Lebih · Total`) dengan aksen status yang bersih.
- **Tombol `+ Buat bajet` Pipih & Dashed (`BudgetScreen.kt`):**
  - Ikon `+` di kanan atas header dihapus; diganti tombol pipih selebar kartu bajet (`height = 44dp`, radius `16dp`, garis tepi putus-putus / *dashed* tanpa isi berat) di posisi paling atas lembar putih, tepat di atas daftar kartu bajet.
- **Tanpa `"Bajet aktif"` & `"Bajet selesai"` (`BudgetScreen.kt`, `BudgetUiState.kt`, `BudgetViewModel.kt`, `RoomBudgetRepository.kt`):**
  - Menghapus judul `"Bajet aktif"` dan seluruh konsep/baris/sheet `"Bajet selesai"`.
  - Semua bajet otomatis lanjut/reset sendiri di periode berikutnya (`repeat = true`, `finished = false` pada `refreshPeriods`).
- **Penghapusan Keterikatan Sumber Dana (`BudgetFormScreen.kt`, `BudgetFormUiState.kt`, `BudgetFormViewModel.kt`, `BudgetCard.kt`, `BudgetDetailScreen.kt`, `TransactionViewModel.kt`):**
  - Bajet tidak lagi terikat ke aset atau kantong mana pun (`sourceAssetId = null`, `sourcePocketId = null`, `LimitType.RUPIAH` saja).
  - Form bajet disederhanakan menjadi: **Nama bajet**, **Batas bajet (Rp)**, **Periode** (dengan catatan otomatis reset), dan **Mode harian**.
  - Kartu bajet & halaman detail bajet tidak menampilkan label sumber dana, diganti info `"Reset N hari lagi"` / `"Reset berikutnya"`.
  - Saat mencatat transaksi, pemilihan kategori tidak lagi otomatis mengikat sumber dana dari bajet (`BudgetChoice.source = null`).

### 10. Pop-up Pilih Sumber Dana (`FundSourcePicker.kt`, `UiModels.kt`, `Mappers.kt`)
- **Ikon Aset Sesuai Jenis & Provider (`AssetBrandBadge`):**
  - `AssetUi` menyimpan `provider` dari `AssetEntity.provider`.
  - Aset Bank & Dompet digital terdaftar (*BCA, BRI, Mandiri, BNI, BSI, GoPay, ShopeePay, DANA, OVO*) menampilkan **logo resmi** adaptif mode terang/gelap (`ic_asset_*` / `ic_asset_*_dark`).
  - Aset kustom atau Tunai otomatis memakai **ikon 3D jenis aset** (`ic_aset_bank.webp`, `ic_aset_ewallet.webp`, `ic_belum_ada_aset.webp`).
- **Desain Kartu Bersih & Selektif:**
  - Menghapus garis tepi luar berat; aset dengan banyak kantong tampil sebagai kartu grup `Note` (`22dp`) berisi pil kantong (`15dp`), sedangkan aset tanpa sub-kantong tampil langsung sebagai **1 kartu ringkas** tanpa baris `"Utama"` yang berulang.
  - Status terpilih memakai sorotan biru lembut + border `1.5dp` + lingkaran centang `✓`; saldo tidak mencukupi menampilkan keterangan `"Saldo kurang"`.

---

## Yang Perlu Dikonfirmasi Sebelum Implementasi

- Di `AssetDetailScreen`, apakah tombol merah `"Hapus aset"` di bagian bawah halaman boleh **dihapus** (karena sudah ada di dalam pop-up *Edit Aset*), atau ingin tetap ada di dua tempat?
