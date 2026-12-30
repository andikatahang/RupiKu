# Desain Implementasi Android RupiKu

Tanggal: 15 Desember 2026 · Tim Nucleus

## 1. Konteks

RupiKu sudah punya PRD v2.6, keputusan tim (`DECISIONS.md`), lembar kerja PAB (13 route, ERD, class diagram, daftar OOP), dan desain UI final di canvas. Dokumen ini menjelaskan cara semua itu dibangun menjadi aplikasi Android (Kotlin, Jetpack Compose) di folder `RupiKu/`, yang saat ini masih template Compose kosong.

Urutan acuan jika bertentangan: `DECISIONS.md` > PRD v2.6 > lembar kerja > dokumen ini. Desain layar diambil dari papan "F" di canvas (`project/*F.dc.html`); token dari papan Spesifikasi. Canvas hanya dibaca, tidak dipublikasikan ulang.

Target: semua FR Must, FR-035 (Should), dan FR-023/036/037 (Could) selesai sebelum 30 Desember 2026. FR-024 (backup) tidak dikerjakan.

## 2. Keputusan teknis

| Hal | Keputusan |
| ----- | ----- |
| Package | `com.nucleus.rupiku` (namespace dan applicationId) |
| minSdk | 26, supaya `java.time` dipakai tanpa desugaring |
| Arsitektur | MVVM + StateFlow + Repository, alur data satu arah |
| DI | Manual: `AppContainer` dibuat di `RupiKuApplication`, ViewModel memakai `viewModelFactory` |
| Saldo | Disimpan di kolom `balance` aset dan kantong, diubah di dalam `@Transaction` Room |
| Uang | `Long` Rupiah tanpa desimal; format `Rp5.000.000` lewat extension `Long.toRupiah()` |
| Tanggal | `LocalDate`, disimpan sebagai teks `yyyy-MM-dd` lewat TypeConverter |
| Font | Plus Jakarta Sans, file variable font (OFL) dibundel di `res/font` |
| Ikon | `Icons.Rounded` (material-icons-extended); ikon kategori memakai PNG 3D dari `../icon/kategori/*.png` dan ikon aktivitas (`tagihan`, `pindah_dana`, `streak`) dari `../icon/aktivitas/*.png` (diubah ke WebP 192 px), bukan Material Symbols di papan |
| Gambar struk | Coil |
| Ekspor data | JSON dengan `org.json` bawaan Android, ditulis lewat `CreateDocument` |

Library yang ditambah: Room + KSP, Navigation Compose, lifecycle-viewmodel-compose, DataStore Preferences, WorkManager, Firebase BoM (auth, ai), Credential Manager + googleid, Coil, material-icons-extended. Versi dipilih saat implementasi: rilis stabil terbaru yang cocok dengan AGP 9.5.3 dan Kotlin 2.2.10. AGP 9 sudah membawa Kotlin bawaan, jadi tidak ada plugin `kotlin-android`. Setiap library ditambahkan pada fase yang pertama kali membutuhkannya.

## 3. Struktur kode

```
com.nucleus.rupiku/
├── RupiKuApplication.kt, MainActivity.kt, AppContainer.kt
├── nav/RupiKuNavHost.kt                  13 route + bottom navigation
├── data/
│   ├── db/RupiKuDatabase.kt, Converters.kt
│   ├── db/entity/  AssetEntity, PocketEntity, TransactionEntity, BudgetEntity, SubscriptionEntity, ChatMessageEntity
│   ├── db/dao/     AssetDao, PocketDao, TransactionDao, BudgetDao, SubscriptionDao, ChatMessageDao
│   ├── repository/ AssetRepository, TransactionRepository, BudgetRepository, SubscriptionRepository, ChatRepository, AuthRepository (interface)
│   │               RoomAssetRepository, RoomTransactionRepository, RoomBudgetRepository, RoomSubscriptionRepository, RoomChatRepository, FirebaseAuthRepository
│   ├── balance/    BalanceLedger.kt, InsufficientBalanceException.kt
│   └── prefs/UserPreferencesRepository.kt
├── domain/
│   ├── Category.kt                        enum kategori pengeluaran (17) & pemasukan (6) + fromKey
│   ├── budget/BudgetPeriod.kt             abstract + WeeklyPeriod, MonthlyPeriod, YearlyPeriod
│   ├── budget/BudgetCalculator.kt
│   ├── subscription/DueDate.kt            majukan jatuh tempo
│   ├── report/ReportCalculator.kt, StreakCalculator.kt
│   └── CurrencyFormat.kt
├── ai/FinanceAssistant.kt, GeminiFinanceAssistant.kt, OfflineFinanceAssistant.kt, PurchaseParser.kt, PurchaseSimulator.kt
│      TransactionDraftParser.kt, GeminiTransactionParser.kt, OfflineTransactionParser.kt
├── notification/BudgetAlertWorker.kt, DailyReminderWorker.kt, WorkScheduler.kt, Notifier.kt
└── ui/
    ├── theme/      RupiKuTheme, RupiKuTokens, Type, Color
    ├── components/ CategoryTileGrid, AmountKeypadSheet, FundSourcePicker, StepBottomSheet, RupiKuBackground, …
    ├── sample/SampleData.kt               data contoh untuk Fase 1 dan @Preview
    └── login/, home/, asset/, transaction/, activity/, budget/, subscription/, assistant/, more/, category/
        (masing-masing Screen + UiState, lalu ViewModel di Fase 4)
```

Nama class di lembar kerja dipakai persis. ViewModel tambahan untuk layar yang belum tercantum di lembar kerja: `AssetViewModel`, `AddAssetViewModel`, `BudgetFormViewModel`, `BudgetDetailViewModel`, `ActivityViewModel`, `MoreViewModel`, `CategoryViewModel`. Setiap ViewModel menyimpan `private val _uiState: MutableStateFlow` dan mengekspos `val uiState: StateFlow`.

**Kontrak layar.** Setiap layar dibuat stateless: `XxxScreen(state: XxxUiState, onEvent: (XxxEvent) -> Unit)`, dengan `XxxEvent` berupa sealed interface. Di Fase 1 state berasal dari `SampleData`; di Fase 4 state berasal dari ViewModel tanpa mengubah layar. Inilah yang membuat UI bisa dikerjakan paling awal.

## 4. Data

### 4.1 Tabel Room

Mengikuti ERD lembar kerja, dengan kolom dan tabel tambahan (ditandai **baru**). ERD di lembar kerja perlu diperbarui untuk semuanya.

| Tabel | Kolom |
| ----- | ----- |
| `assets` | id, name, provider (BCA, GoPay, …, Lainnya), source (BANK/EWALLET/CASH), balance |
| `pockets` | id, asset_id (FK, cascade), name, balance |
| `transactions` | id, type (EXPENSE/INCOME/TRANSFER), amount, date, **recorded_at** (epoch millis saat sistem menyimpan), note, category (kunci kategori, null hanya untuk pindah dana), asset_id, pocket_id?, to_asset_id?, to_pocket_id?, receipt_uri?, **input_source** (MANUAL/VOICE/RECEIPT), **budget_id**? (FK `budgets`, set null) |
| **`transaction_items`** (**baru**, versi 2) | id, transaction_id (FK, cascade), name, quantity, unit_price |
| `budgets` | id, **name**, category, source_asset_id?, source_pocket_id?, limit_type (RUPIAH/VALUE), limit_value, **limit_amount**, period (WEEKLY/MONTHLY/YEARLY), repeat, daily_mode, finished, start_date, end_date |
| `subscriptions` | id, name, amount, period (MONTHLY/YEARLY), **due_day**, next_due_date, category, asset_id, pocket_id? |
| `chat_messages` | id, role (USER/ASSISTANT), text, created_at |
| **`custom_categories`** (**baru**) | id, name, icon_key (kunci kategori bawaan pemilik ikon), type (EXPENSE/INCOME), created_at |

- Database versi 2 (26 Des 2026) menambah `transactions.budget_id` dan tabel `transaction_items` lewat `MIGRATION_1_2`; data lama dipertahankan. Pengeluaran lama hanya diberi bajet jika kategorinya punya tepat satu bajet.
- `recorded_at` (di `transactions`): epoch millis waktu sistem saat pengguna menekan Simpan (terpisah dari `date` yang bisa diubah lewat date picker). `StreakCalculator` menghitung streak **hanya dari tanggal lokal `recorded_at`**: hari ke-1 belum menyala (`0`), hari ke-2 berturut-turut mulai menyala dengan angka **`1`**, tersedia **toleransi 1 hari** (jika terlewat 1 hari penuh, mencatat pada hari berikutnya otomatis melanjutkan streak), dan baru reset ke `0` jika terlewat ≥ 2 hari penuh.
- `input_source` (di `transactions`): mencatat asal pencatatan transaksi (`MANUAL`, `VOICE`, atau `RECEIPT`, nilai bawaan `MANUAL`) untuk analitik penggunaan, riwayat ekspor (FR-021), dan debugging alur input pintar. `receipt_uri` terisi otomatis saat transaksi dicatat lewat mode Kamera/Galeri.
- `custom_categories`: kategori kustom (DECISIONS §8). Kolom `category` di `transactions`, `budgets`, dan `subscriptions` menyimpan `custom_<id>` untuk kategori kustom; `icon_key` disimpan sebagai kunci (bukan id drawable) agar tetap valid antar-build.
- `name` (di `budgets`): nama tersendiri untuk setiap bajet (mis. *"Makan harian"*, *"Makan enak"*), sehingga satu kategori boleh memiliki beberapa bajet aktif.
- `limit_amount`: batas dalam Rupiah yang dibekukan untuk periode berjalan. Untuk RUPIAH sama dengan `limit_value`; untuk VALUE dihitung dari `limit_value × saldo sumber dana` saat periode dimulai (PRD 6.2: saldo berubah tidak mengubah batas periode berjalan).
- `due_day`: tanggal jatuh tempo asli (1–31). Dibutuhkan supaya tagihan tanggal 31 kembali ke tanggal 31 setelah melewati Februari, bukan tertahan di tanggal 28.
- Aset hanya bisa dihapus jika tidak punya transaksi. Menghapus kantong mengembalikan saldonya ke Tak dialokasikan, dan transaksinya dipindah ke `pocket_id = null`.
- **Kontrak DAO tambahan hasil pembaruan alur UI:**
  - `AssetDao.insert(...)` / `AssetRepository.addAsset(...)` mengembalikan `Long` (`newAssetId`) agar `AddAsset` bisa langsung menavigasi ke `asset/{newAssetId}` setelah simpan nominal.
  - `TransactionDao` menyediakan query per rentang bulan (`date BETWEEN startOfMonth AND endOfMonth`) dan daftar tahun tersedia (`SELECT DISTINCT substr(date, 1, 4) FROM transactions`) untuk dropdown Tahun/Bulan di layar Aktivitas.

### 4.2 Sumber dana

Sumber dana adalah pasangan `assetId` + `pocketId?`. `pocketId = null` berarti bagian **Tak dialokasikan** aset itu, dengan nilai `asset.balance − Σ pocket.balance`.

### 4.3 Aturan saldo (`BalanceLedger`)

Semua perubahan saldo melewati satu fungsi `applyDeltas(deltas)` di dalam `@Transaction`:

| Aksi | Efek |
| ----- | ----- |
| Pengeluaran | aset −n, kantong −n (jika ada) |
| Pemasukan | aset +n, kantong +n (jika ada) |
| Pindah dana | sumber −n, tujuan +n; jika satu aset, saldo aset tetap |
| Ubah transaksi | balik efek lama, terapkan efek baru |
| Hapus transaksi | balik efek lama |
| Bayar tagihan | sama dengan pengeluaran |
| Atur kantong | ubah saldo kantong saja; aset tetap |

Setelah delta diterapkan, ledger memeriksa setiap aset yang tersentuh: semua kantong ≥ 0 dan Tak dialokasikan ≥ 0. Jika ada yang gagal, ledger melempar `InsufficientBalanceException(sumber, kekurangan)` sehingga seluruh transaksi Room dibatalkan. ViewModel menangkapnya dan menampilkan pesan (FR-008, FR-010). Di form pengeluaran, kantong yang saldonya kurang sudah dinonaktifkan di `FundSourcePicker`, dan tersedia tombol **Pindah dana dulu**.

### 4.4 DataStore (`UserPreferencesRepository`)

Kuota chat (`tanggal` + `jumlah`, batas 20/hari), kuota input pintar suara/struk (`smart_input_date` + `smart_input_count`, batas 30/hari agar kuota gratis Gemini Spark tetap aman), notifikasi bajet aktif, pengingat aktif, badge yang sudah didapat, serta level peringatan terakhir per **`budget.id` + `start_date`** (bukan per kategori, supaya notifikasi 80% dan 100% tiap bajet aktif pada kategori yang sama tidak saling menimpa dan tidak dikirim berulang). Urutan kategori dari halaman Kategori disimpan sebagai `category_order` (daftar kunci kategori dipisah koma; kosong = urutan bawaan).

## 5. Logika domain

- **Category**: `data class` (DECISIONS §8) — 22 kategori bawaan sebagai konstanta companion (`Category.MAKANAN`, …): 17 pengeluaran (`expenseEntries`, diurutkan dari paling sering digunakan, Lainnya terakhir) dan 6 pemasukan (`incomeEntries`: Gaji, Transfer, Investasi, Bunga, Cashback, Pemasukan Lainnya), dengan `key`, label, dan drawable `ic_cat_<key>`. `laundry.png` tidak dipakai. Kategori kustom dibuat dengan `Category.custom(id, label, icon, type)` (kunci `custom_<id>`, ikon dipinjam dari kategori bawaan), divalidasi `validateCustomName` (wajib, ≤ 20 karakter, unik per jenis), dan disisipkan sebelum kategori terakhir oleh `forType(type, custom, order)`. Urutan pengguna (daftar kunci dari halaman Kategori) diterapkan dengan `sortedByOrder(order)`; `orderable(custom)` memberi urutan bawaan grid gabungan, `moved(from, to)` memindah kartu, dan `lockedLast` (Lainnya, Pemasukan Lainnya) selalu terakhir.
- **BudgetPeriod** (abstract): `start(today)`, `end(today)`, `next(start)`, `remainingDays(today, end)` termasuk hari ini. Weekly = Senin–Minggu, Monthly = tanggal 1–akhir bulan, Yearly = 1 Jan–31 Des. Bajet yang dibuat di tengah periode tetap memakai periode kalender.
- **BudgetCalculator**:
  - `limitFromValue(value, saldo)` = `floor(value × saldo)`; value harus 0 < value ≤ 1.
  - `usage` = total pengeluaran kategori dalam periode dari kantong mana pun.
  - `dailyAllowance(sisa, sisaHari)` = `floor(sisa / sisaHari)`, minimal 0.
  - `status(persen)`: < 80% Aman, 80–100% Hampir habis, > 100% Melebihi batas.
  - Total half ring = jumlah terpakai, sisa, dan batas dari semua bajet aktif.
- **Pergantian periode** dicek setiap Beranda atau Budget dibuka (`BudgetRepository.refreshPeriods(today)`): jika `today > end_date`, bajet dengan Ulangi pindah ke periode yang memuat hari ini dan `limit_amount` dihitung ulang jika VALUE (FR-029); tanpa Ulangi ditandai `finished` (FR-030).
- **Beberapa bajet aktif per kategori**: satu kategori boleh memiliki lebih dari satu bajet aktif, masing-masing dibedakan dengan `name` tersendiri (mis. *"Makan harian"*, *"Makan enak"* pada kategori Makanan). Setiap bajet menghitung pengeluaran kategori itu pada rentang periodenya; saat mencatat pengeluaran, auto-fill sumber dana memakai bajet aktif pertama di kategori itu yang memiliki sumber dana (tetap bisa diganti).
- **DueDate.advance(date, period, dueDay)**: maju 1 bulan atau 1 tahun, tanggal = `min(dueDay, panjang bulan)`.
- **Beranda terpadu (Aset → Tagihan → Ringkasan Keuangan)**: Beranda memakai collapsing header (kartu Jatah hari ini ringkas 1 slide + dot-pill morph + badge peringatan menyusut halus & Total aset mengecil di bar atas saat scroll) dan panel putih `LazyColumn` ber-stagger 50ms yang menampilkan 3 section berurutan tanpa switcher `Aset | Tagihan`: (1) **Aset** (deck kartu rapat 44dp + dot-pill morph & panah `‹ ›`), (2) **Tagihan** (maksimal 3 tagihan belum dibayar terdekat `next_due_date ≤ akhir bulan ini`, aksi Bayar, dan tombol `Lihat detail` untuk melihat sisanya di halaman Langganan; menampilkan `"Tidak ada tagihan dalam waktu dekat"` jika kosong), dan (3) **Ringkasan Keuangan** (circle chart Pengeluaran, Pemasukan, dan Arus kas bulan berjalan + tautan `Lihat detail` ke Laporan). Akibatnya di Fase 4 `HomeViewModel` bergantung pada `SubscriptionRepository`, `BalanceLedger`, dan `ReportCalculator` (untuk ringkasan bulanan & total pemasukan), sedangkan `ActivityViewModel` tidak lagi memuat tagihan.
- **ReportCalculator**: total per kategori, persentase, kategori terbesar, dan selisih dengan periode sebelumnya (minggu Senin–Minggu atau bulan kalender), mengikuti `selectedPeriod: YearMonth` yang dipilih di dropdown Tahun/Bulan pada Aktivitas.
- **StreakCalculator**: hari berturut-turut yang punya minimal satu transaksi menurut `recorded_at`; angka 1 menyala di hari ke-2, dengan toleransi 1 hari terlewat (lihat §4.1). Badge 3, 7, dan 30 hari tersimpan permanen setelah didapat; pada UI Laporan, streak ditampilkan ringkas (ikon 3D + angka hari) di kanan atas header.

## 6. UI

### 6.1 Token (`RupiKuTokens`)

- Radius: 8 (segmented item, checkbox), 12 (tombol, field, sel kategori), 16 (baris pilihan, catatan), 24 (kartu, dialog, navigasi), 32 (lembar putih dan bottom sheet, sudut atas), pill, lingkaran.
- Spasi: 4, 8, 12, 16, 20 (margin layar), 24, 32.
- Ukuran: kontrol 52; tombol ikon 44 (header, tanpa latar putih untuk back & aksi atas) / 36 (tutup sheet); ikon daftar 40 / 48; avatar 48; toggle 48×28; checkbox 24; progress 8; navigasi bawah 72 melayang 16 dari sisi dan 12 dari bawah, FAB 56.
- Interaksi UI: ripple effect dinonaktifkan global di `RupiKuTheme`; `SegmentedControl` memakai indikator geser spring; daftar data memakai efek scroll `FadeUp`; deck kartu aset di Beranda memakai gestur Snap siklik (tinggi seragam `172dp`, maks 2 kantong tampil di kartu); hide/un-hide total saldo memakai efek Morph kontinu.
- Tipografi Plus Jakarta Sans: 36/28/24/20/18 Bold, 16 SemiBold, 15, 14, 13, 12.
- Warna: #181818 (latar, tombol, teks), #FFFFFF (lembar), #66665F (sekunder), #ECECE8 (garis), #F4F4F2 (catatan), #EFEFEC (segmented), #F9C23C, #0177E6, #19183B, status #1B6B40 / #9A5B00 / #B3261E.
- Latar: `Background.svg` diubah menjadi vector drawable dengan blur (`Modifier.blur`, API 31+; di bawahnya memakai gradient radial tanpa blur).

### 6.2 Komponen bersama (DECISIONS §10)

| Komponen | Kontrak |
| ----- | ----- |
| `CategoryTileGrid(categories, selected, marked, onSelect, onAddNew)` | `LazyVerticalGrid` 4 kolom, ikon 36, label 12, jarak 10; kartu **+ Baru** di akhir jika `onAddNew` diisi |
| `AmountKeypadSheet(expression, onExpressionChange, functionKey, onDone)` | Keypad 0–9, 000, +, −, hapus, satu tombol fungsi (tanggal atau C). Ekspresi dievaluasi oleh `KeypadExpression` (murni, teruji), hasil harus > 0 |
| `FundSourcePicker(assets, selected, minAmount, onSelect)` | Kantong dikelompokkan per aset, termasuk Tak dialokasikan; kantong dengan saldo < minAmount dinonaktifkan |
| `StepBottomSheet(title, onClose, titleLeading, titleActions, primaryLabel, primaryEnabled, primaryMorphOnClick, dismissOnPrimary, onPrimary, secondary, content)` | Pop-up modal dari bawah seragam (maks 80% tinggi layar, panel putih solid 100% dengan transisi Ease-In `360ms` masuk & Ease-Out `320ms` keluar, tombol tutup X merah cancel `#B3261E` di `#FCEDEC`, `LocalSheetDismiss` untuk aksi tutup di dalam konten, footer sticky). Dipakai juga untuk `RupiKuDatePicker`, `LogoutConfirmSheet`, `DeleteAllSheet`, hapus bajet, dan info legal |
| `PrimaryButton(..., morphOnClick = true, morphStatus)` | Tombol Full Pill untuk semua aksi simpan akhir (`SaveMorphStatus`): morph ke lingkaran loading → ceklis hijau (`#1B6B40`, terkunci saat layar/sheet menutup) jika berhasil, atau lingkaran merah (`#B3261E`) + ikon `×` tergambar + getar horizontal lalu morph balik ke tombol awal jika gagal (`ERROR`). Di Fase 4 dikendalikan langsung oleh `SaveMorphStatus` dari ViewModel |
| `DataLoadContainer` & `SkeletonErrorMorph` | Kontainer status muat data (`DataLoadStatus`: `LOADING`, `ERROR`, `CONTENT`): menampilkan Skeleton Shimmer saat memuat, melakukan transisi **morph kontinu** ke kartu error (lingkaran abu meluncur ke tengah menjadi ikon `!` merah bergetar + tombol `Coba lagi`) bila gagal/timeout, dan morph balik ke skeleton saat retry |
| `RupiKuTextField` & `SelectField` (`RupiKuFieldDefaults`) | Satu acuan gaya input di seluruh aplikasi: Full Pill (`CircleShape`), latar putih, border idle `#D6D6D2` (`1.2dp`), fokus `#181818` (`1.6dp`), error `#B3261E` dengan tint `#FCEDEC` |

### 6.3 Route

Sama dengan tabel route lembar kerja (tetap tepat **13 route**): `login` (start), `home`, `add_asset`, `asset/{assetId}`, `transaction_form?transactionId=`, `activity?tab=`, `budget`, `budget_form?budgetId=`, `budget/{budgetId}`, `subscription`, `assistant`, `more`, `category`. Sebelum `NavHost`, wrapper `AppIntroScreen` (3 detik, `Background - Light.png` untuk light mode; `Background - Dark.png` disiapkan untuk dark mode) mengecek status sesi login (`SampleSessionStore` di Fase 1 → `FirebaseAuth` + DataStore di Fase 3/4): jika belum login bertransisi shared-element ke `login`, jika sudah login langsung masuk ke `home`. Navigasi bawah memakai **Split Pill +**: kapsul putih kiri berisi 4 tab (`Beranda`, `Aktivitas`, `Budget`, `Lainnya`) dengan indikator geser kontinu (drag-hover) + tombol `+` bulat hitam terpisah di kanan bawah (membuka `transaction_form` dengan transisi morph Radial Bloom + Sheet Rise). Kembali ke tab `home` memakai `popBackStack(Routes.HOME, inclusive = false, saveState = true)` agar tidak bentrok dengan `launchSingleTop`/`restoreState`. Semua 13 route memakai `composable(...)` penuh (`HeaderSheetLayout`) agar tidak pernah ada pop-up menimpa pop-up: di layar `budget`, tombol `+` membuka pop-up pilih kategori (`StepBottomSheet`) lalu menavigasi ke halaman penuh `budget_form` (dengan kategori terpilih); di `transaction_form` dan `subscription`, pilih kategori tampil di halaman penuh sehingga langkah lanjutan (keypad nominal, pilih kantong, mode suara/kamera) terbuka sebagai satu pop-up tunggal di atas halaman. Detail bajet (`budget/{budgetId}`) dan ubah transaksi (`transaction_form?transactionId=...`) memakai transisi Soft Scale Zoom.

### 6.4 Layar ↔ papan canvas

| Layar | Papan |
| ----- | ----- |
| Login | LoginF (persetujuan lewat pemberitahuan "Dengan melanjutkan…" dan dialog Ketentuan Layanan/Kebijakan Privasi; LoginF2 dan LoginF2Tolak tidak dipakai lagi) |
| Beranda | BerandaFigma, BerandaKosongF |
| Tambah aset | TambahAsetF, AsetInputF (`AsetKantongF` tidak dipakai; tambah kantong dilakukan di DetailAsetF) |
| Detail aset | DetailAsetF, AturKantongF |
| Catat transaksi | FormTransaksiF, NominalF, SumberDanaF, SaldoKurangF, FormPemasukanF, KantongTujuanF, FormPindahDanaF, UbahTransaksiF |
| Aktivitas | RiwayatF, FilterRiwayatF, LaporanF, BayarTagihanF |
| Budget | BudgetF, FormBajetF, BajetInputF, BajetSumberF, DetailBajetF, BajetSelesaiF |
| Langganan | LanggananF, FormLanggananF, LanggananNominalF, LanggananSumberF |
| Tanya RupiKu | AsistenF, AsistenKuotaF, AsistenOfflineF |
| Lainnya | LainnyaF, NotifikasiF, HapusDataF |
| Kategori | KategoriF |
| Navigasi | NavF |

## 7. Firebase dan AI

### 7.1 Menyiapkan Firebase (dikerjakan pengguna sebelum Fase 3)

1. Buka console.firebase.google.com, buat project **RupiKu** (Google Analytics boleh dimatikan).
2. Tambah app Android dengan package `com.nucleus.rupiku`. Isi SHA-1 debug dari perintah:
   `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android`
3. Unduh `google-services.json` dan taruh di `RupiKu/app/`. File ini masuk `.gitignore`.
4. Authentication → Get started → Sign-in method → aktifkan **Google** dan isi email dukungan.
5. AI Logic → Get started → pilih **Gemini Developer API** (paket gratis Spark).

### 7.2 Login (FR-001, FR-002, FR-022)

`FirebaseAuthRepository` memakai Credential Manager (`GetGoogleIdOption` dengan `default_web_client_id`) lalu `signInWithCredential`. Nama dan email diambil dari `FirebaseUser` dan status sesi disimpan agar `AppIntroScreen` langsung mengarahkan ke `home` pada kunjungan berikutnya. Tanpa internet, layar login menampilkan pesan untuk menyambungkan internet. Di layar `more`, mengetuk **Keluar** membuka pop-up bottom sheet konfirmasi (`LogoutConfirmSheet`); setelah pengguna mengetuk **Ya, keluar** (`MoreEvent.LogoutConfirmed`), sistem memanggil `signOut()`, `clearCredentialState()`, dan mereset status sesi login sambil mempertahankan data lokal di HP.

### 7.3 Tanya RupiKu (FR-017, FR-018, FR-034, FR-035)

Composer `Tanya RupiKu` memakai input teks `RupiKuFieldDefaults` dengan tombol kirim di dalamnya (tanpa ikon kamera/mikrofon; input suara & scan struk berada di halaman `Catat transaksi`).

1. Tanpa internet (`observeOnline`), tombol kirim mati. Kuota hari ini (< 20) habis berarti pesan ditolak.
2. Aset yang boleh dibaca dipilih di `AssetAccessSheet` (dibuka dari Tanya RupiKu atau Lainnya) dan disimpan di `UserPreferencesRepository`. Aset lain tidak ikut dihitung maupun dikirim (DECISIONS §11).
3. `PurchaseParser.isPurchase` membedakan rencana membeli dari pertanyaan lain.
   - **Rencana membeli:** `PurchaseParser` mengambil harga ("800rb", "1,2jt", "Rp800.000") dan kategori lewat kata kunci (sepatu → Belanja). Tanpa harga, chatbot menanyakan harga dan tidak memakai kuota. `PurchaseSimulator` menghitung saldo, bajet kategori terkait, jatah harian, dan tagihan bulan ini, lalu `GeminiFinanceAssistant.advise` menjawab dengan `responseSchema` `{decision, reasons[], alternatives[]}`.
   - **Pertanyaan lain:** `buildFinanceSummary` menyusun ringkasan angka (saldo, total per kategori bulan ini dan bulan lalu, bajet, tagihan), lalu `GeminiFinanceAssistant.answer` menjawab dengan `{answer}` beserta tiga tanya jawab terakhir. Topik di luar keuangan pengguna dan RupiKu ditolak.
4. `NameMask` mengganti nama aset, kantong, dan kategori kustom dengan kode sebelum dikirim dan mengembalikannya di HP. Catatan dan email tidak dikirim. Nama model menjadi satu konstanta (`GEMINI_MODEL`): `gemini-3.5-flash-lite`, dipilih 23 Des 2026 karena model Flash yang lebih baru sering melewati batas 20 detik di paket gratis.
5. Jika Gemini gagal atau lewat 20 detik, pop-up "Pesan gagal terkirim" muncul, pertanyaan kembali ke kolom ketik, dan tidak ada yang disimpan. `OfflineFinanceAssistant` tidak lagi dipakai aplikasi.
6. Jika berhasil, pesan dan jawaban disimpan di `chat_messages`; kuota bertambah satu.

### 7.4 Input Pintar Transaksi: Suara & Scan Struk (FR-009, FR-038, FR-039)

Header kanan halaman `Catat transaksi` (saat mode tambah baru) menampilkan tombol kaca buram **Kamera** (`Icons.Rounded.PhotoCamera`) dan **Mikrofon** (`Icons.Rounded.Mic`). Kedua mode berjalan sebagai satu pop-up `StepBottomSheet` di atas halaman `transaction_form` tanpa menambah route baru (`TxSheet.VOICE` dan `TxSheet.CAMERA`):

1. **Kontrak OOP (`ai/TransactionDraftParser.kt`):**
   - `data class TransactionDraft(val type: TransactionType, val category: Category?, val amount: Long?, val note: String, val date: LocalDate?, val sourceHint: String?, val receiptUri: String?, val inputSource: InputSource)`
   - `interface TransactionDraftParser`: `suspend fun parseVoice(transcript: String, today: LocalDate): TransactionDraft` dan `suspend fun parseReceipt(imageBytes: ByteArray, today: LocalDate): TransactionDraft`.
2. **Mode Voice (`TxSheet.VOICE`):**
   - Meminta izin `RECORD_AUDIO` saat pertama dipakai, lalu memakai Android `SpeechRecognizer` (`RecognizerIntent.EXTRA_LANGUAGE = "id-ID"`, `EXTRA_PARTIAL_RESULTS = true`) untuk transkripsi real-time tanpa mengunggah audio mentah.
   - Saat selesai bicara, teks transkrip dikirim ke `GeminiTransactionParser` (Firebase AI Logic, `responseSchema` JSON `{type, categoryKey, amount, note, date, sourceHint}`). Jika offline, gagal, atau kuota harian `smart_input_count` (30/hari) habis, otomatis jatuh ke `OfflineTransactionParser` (regex nominal seperti `"28 ribu"` / `"1,5jt"`, kata kunci kategori, dan pencocokan nama aset/kantong secara lokal).
   - Hasil dibuka di halaman konfirmasi (DECISIONS §9); saldo tetap divalidasi `BalanceLedger`.
3. **Mode Kamera / Galeri (`TxSheet.CAMERA`):**
   - Menyediakan dua aksi: **Ambil foto struk** (`TakePicture` ke `filesDir/receipts`, meminta izin `CAMERA`) dan **Pilih gambar dari galeri** (`PickVisualMedia`, tanpa izin tambahan, disalin ke `filesDir/receipts`).
   - Foto dikompresi di memori (sisi terpanjang maks 1024 px, JPEG kualitas 80%) lalu dikirim ke `GeminiTransactionParser.parseReceipt(...)` (multimodal `generateContent` dengan `responseSchema` yang sama) untuk mengekstrak total belanja, nama merchant/catatan, kategori, dan tanggal.
   - Jika offline, gagal, atau kuota habis, foto struk **tetap dilampirkan** (`receipt_uri`) dan form membuka input manual dengan pesan pemberitahuan bahwa pembacaan otomatis membutuhkan internet.
   - Hasil scan dibuka di halaman konfirmasi (DECISIONS §9) bersama foto struk, nominal per barang, dan sumber dana otomatis dari bajet kategori terkait (jika ada).
4. **Privasi (UU PDP):** hanya teks transkrip atau gambar struk yang sedang dipindai yang dikirim ke Gemini (tanpa email, saldo, atau daftar aset lengkap; pencocokan `sourceHint` ke `FundSource` dilakukan lokal di perangkat). Gambar struk hanya disimpan lokal di `filesDir/receipts` dan ikut terhapus saat `Hapus semua data`.

## 8. Notifikasi dan pekerjaan latar

- Izin `POST_NOTIFICATIONS` diminta sekali saat Beranda pertama kali dibuka, dan lagi saat pengguna menyalakan toggle notifikasi yang masih ditolak HP (Android 13+). Lihat DECISIONS §12.
- `BudgetAlertWorker`: `OneTimeWorkRequest` setelah pengeluaran tersimpan, berisi kunci kategori. Worker menghitung pemakaian untuk **setiap bajet aktif** pada kategori tersebut, membandingkannya dengan level terakhir yang sudah dikirim di DataStore (berkunci `budget.id + start_date`), lalu mengirim notifikasi 80% atau 100% menyebut `budget.name` hanya sekali per periode (FR-032).
- `DailyReminderWorker`: `PeriodicWorkRequest` 24 jam dengan jeda awal sampai pukul **19.00** (menjelang pergantian tanggal); mengirim pengingat jaga streak jika `StreakCalculator` menandakan `needsReminderToday == true` (streak sedang menyala atau di hari toleransi 1 hari, dan hari itu belum ada transaksi dengan `recorded_at` hari ini) (FR-033, FR-036).
- Kedua worker hanya mengirim jika toggle-nya di Lainnya aktif (FR-020).

## 9. Foto struk, ekspor, dan hapus data

- Foto struk & suara: `TakePicture` ke file di `filesDir/receipts` lewat FileProvider, atau `PickVisualMedia` yang hasilnya disalin ke folder yang sama. Izin `CAMERA` diminta saat tombol kamera diketuk; izin `RECORD_AUDIO` diminta saat ikon mikrofon diketuk di header halaman Catat transaksi. Batal memotret/merekam tidak menutup halaman form transaksi.
- Ekspor (FR-021): semua tabel dan preferensi ditulis ke satu file JSON yang lokasinya dipilih pengguna. Foto struk tidak ikut, hanya path-nya.
- Hapus semua data (FR-021): setelah konfirmasi, semua tabel, DataStore, dan folder struk dihapus, pekerjaan WorkManager dibatalkan, lalu pengguna keluar ke layar login.
- Backup otomatis Android dimatikan (`allowBackup="false"`); pencadangan (FR-024) nanti lewat Firebase per akun Google, setelah V1.

## 10. Penanganan error

- Saldo tidak cukup: pesan dari `InsufficientBalanceException`, dengan pilihan kantong lain atau Pindah dana dulu.
- Kantong melebihi saldo aset: tombol Simpan nonaktif dengan pesan (PRD 6.1).
- Batas bajet ≤ 0 atau value di luar 0–1: tombol Simpan nonaktif dan kolom ditandai.
- Login gagal: pesan dan tombol Coba lagi.
- Gemini gagal: pertanyaan kembali ke kolom ketik dengan pop-up Coba lagi (FR-035), tidak ada error mentah yang ditampilkan.
- Semua operasi repository di `Dispatchers.IO`; error ditangkap di ViewModel dan diubah menjadi pesan di UiState (snackbar).

## 11. Fase (per lapisan, dimulai dari UI)

Setiap fase selesai jika build debug lulus, test fase itu lulus, dan hasilnya di-commit. Pengguna mengecek hasilnya sebelum fase berikutnya dimulai.

| Fase | Lapisan | Isi | Cara dicek |
| :---: | ----- | ----- | ----- |
| 1 | **UI** | Ganti package, minSdk 26, tema dan token, latar, ikon kategori, 4 komponen bersama, NavHost 13 route + navigasi bawah, dan semua layar dari papan canvas (termasuk bottom sheet setiap langkah) memakai `SampleData`. Tombol berpindah layar, tetapi belum menyimpan apa pun. Domain yang dibutuhkan UI ikut dibuat di sini: `Category`, `CurrencyFormat`, `IndoDate`, `KeypadExpression`, `BudgetPeriod`, `BudgetCalculator` | Unit test domain dan reducer layar; jalankan di emulator, bandingkan screenshot setiap layar dengan papan canvas |
| 2 | **Database** | Entity, DAO (dengan Flow), Converters, `RupiKuDatabase`, `UserPreferencesRepository` (DataStore), `AppContainer`, `RupiKuApplication` | Instrumented test DAO dengan Room in-memory |
| 3 | **Logika dan Repository** | Domain lainnya (DueDate, ReportCalculator, StreakCalculator), `BalanceLedger`, semua repository Room, `FirebaseAuthRepository`, AI (PurchaseParser, PurchaseSimulator, Offline dan Gemini untuk Tanya RupiKu & `TransactionDraftParser` suara/struk) | Unit test JUnit (TDD) + instrumented test ledger dan repository |
| 4 | **ViewModel** | Semua ViewModel dengan UiState + StateFlow; layar disambungkan ke ViewModel dan `SampleData` hanya tersisa untuk `@Preview`. Termasuk login Google sungguhan & sesi `AppIntroScreen`, konfirmasi Logout, **`MoreViewModel` mengonsumsi streak** (`UserPreferencesRepository`/`StreakCalculator`, bukan `ActivityViewModel`), menghubungkan `PrimaryButton(morphOnClick)` ke `SaveUiState` async Room, kamera/galeri + scan struk, input suara (`SpeechRecognizer`), ekspor dan hapus data | Alur PRD 6.1–6.4 dijalankan ujung ke ujung di emulator |
| 5 | **Sistem** | Notifikasi, `BudgetAlertWorker`, `DailyReminderWorker`, pengaturan notifikasi, streak dan badge, perapian animasi | Picu worker lewat test WorkManager dan cek notifikasi di emulator |

Firebase (bagian 7.1) perlu siap sebelum Fase 3, karena `FirebaseAuthRepository` dan `GeminiFinanceAssistant` dibuat di sana.

## 12. Pengujian

- **Unit test (JUnit, TDD)**: `BudgetCalculator`, `BudgetPeriod` (termasuk pergantian bulan dan tahun), `KeypadExpression`, `DueDate` (29–31 dan Februari kabisat), `PurchaseParser`, `PurchaseSimulator`, `OfflineFinanceAssistant`, `OfflineTransactionParser`, `ReportCalculator`, `StreakCalculator`.
- **Instrumented test (Room in-memory, emulator)**: DAO, `BalanceLedger`, dan repository: simpan, ubah, hapus, pindah dana antar aset, penolakan saldo minus, rollback, hapus kantong.
- **Pemeriksaan UI**: emulator `Medium_Phone`, screenshot dibandingkan dengan papan canvas.
- Target cakupan 80% berlaku untuk paket `domain`, `ai` (selain Gemini), dan `data`. Layar Compose diperiksa secara visual.
