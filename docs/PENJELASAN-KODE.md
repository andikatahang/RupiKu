# Penjelasan Kode RupiKu

Bekal ujian lisan bedah kode. Setiap file dijelaskan: tugasnya apa, bagian mana yang penting, dan kenapa dibuat begitu. Isinya mengikuti kode di branch `main` per 31 Desember 2026.

**Cara belajar yang disarankan**

1. Baca bagian 1 sampai 4 dulu. Kalau empat bagian ini sudah paham, sebagian besar file tinggal mengikuti pola yang sama.
2. Hafalkan jalan cerita di bagian 3 (dari ketuk tombol sampai masuk database). Ini pertanyaan yang paling sering muncul.
3. Buka file di Android Studio sambil membaca bagian 5 dan seterusnya.
4. Malam sebelum ujian, baca bagian 17 (hal yang rawan ditanya) dan 18 (latihan tanya jawab).

**Daftar isi**

1. [Gambaran besar](#1-gambaran-besar)
2. [Pola yang dipakai di semua layar](#2-pola-yang-dipakai-di-semua-layar)
3. [Alur lengkap: mencatat pengeluaran](#3-alur-lengkap-mencatat-pengeluaran)
4. [Istilah yang wajib bisa dijelaskan](#4-istilah-yang-wajib-bisa-dijelaskan)
5. [Pintu masuk aplikasi](#5-pintu-masuk-aplikasi)
6. [domain: aturan keuangan](#6-domain-aturan-keuangan)
7. [data: penyimpanan](#7-data-penyimpanan)
8. [ai: suara, struk, dan chatbot](#8-ai-suara-struk-dan-chatbot)
9. [notification: notifikasi](#9-notification-notifikasi)
10. [nav: perpindahan layar](#10-nav-perpindahan-layar)
11. [ui: bagian yang dipakai bersama](#11-ui-bagian-yang-dipakai-bersama)
12. [ui: layar satu per satu](#12-ui-layar-satu-per-satu)
13. [Resource dan manifest](#13-resource-dan-manifest)
14. [Konfigurasi proyek](#14-konfigurasi-proyek)
15. [Test di komputer (unit test)](#15-test-di-komputer-unit-test)
16. [Test di HP atau emulator (instrumented test)](#16-test-di-hp-atau-emulator-instrumented-test)
17. [Hal yang rawan ditanya](#17-hal-yang-rawan-ditanya)
18. [Latihan tanya jawab](#18-latihan-tanya-jawab)

---

## 1. Gambaran besar

RupiKu adalah aplikasi pencatat keuangan untuk mahasiswa. Uang dibagi per **aset** (BCA, GoPay, tunai), lalu setiap aset bisa dipecah jadi beberapa **kantong** (Utama, Tabungan). Pengguna bisa memasang **bajet** per kategori, mencatat **tagihan langganan**, dan bertanya ke chatbot **Tanya RupiKu**.

Semua data keuangan disimpan di HP. Internet hanya dipakai untuk login Google dan fitur AI (Gemini).

### Pembagian folder

Kode utama ada di `app/src/main/java/com/nucleus/rupiku/`.

| Folder | Isinya | Gampangnya |
| --- | --- | --- |
| `domain` | Aturan dan hitungan murni, tidak kenal database atau tampilan | Otak |
| `data` | Database Room, DataStore, file foto, repository | Gudang |
| `ai` | Membaca suara dan struk, menjawab chat | Asisten |
| `notification` | Notifikasi bajet dan pengingat streak | Alarm |
| `nav` | Alamat layar dan perpindahannya | Peta |
| `ui` | Tampilan dan ViewModel | Wajah |

Arah ketergantungannya: `ui` memakai `data` dan `ai`, keduanya memakai `domain`. `domain` tidak memakai folder lain, jadi hitungan seperti jatah harian bisa diuji di komputer tanpa emulator. `data` dan `ai` saling memakai di beberapa tempat, misalnya repository chat memanggil asisten AI, dan parser pintar membaca kuota dari DataStore.

### Teknologi yang dipakai

| Teknologi | Untuk apa |
| --- | --- |
| Kotlin + Jetpack Compose + Material 3 | Bahasa dan tampilan |
| ViewModel + StateFlow | Menyimpan keadaan layar |
| Navigation Compose | Pindah layar |
| Room | Database di HP |
| DataStore | Pengaturan kecil (tema, kuota, izin) |
| WorkManager | Pekerjaan latar untuk notifikasi |
| Firebase Auth + Credential Manager | Login Google |
| Firebase AI Logic | Memanggil Gemini |

---

## 2. Pola yang dipakai di semua layar

Hampir setiap layar terdiri dari file dengan akhiran yang sama. Kalau paham satu, paham semuanya.

| File | Tugas |
| --- | --- |
| `XxxUiState.kt` | Berisi tiga hal: **state** (semua data yang tampil di layar), **event** (semua hal yang bisa dilakukan pengguna), dan fungsi **`reduce`** (state lama + event = state baru) |
| `XxxViewModel.kt` | Mengambil data dari repository, menerima event, menjalankan simpan atau hapus |
| `XxxRoute.kt` | Menghubungkan ViewModel, layar, dan navigasi. Izin kamera atau notifikasi juga diurus di sini |
| `XxxScreen.kt` | Hanya menggambar tampilan dari state dan mengirim event |

Alurnya selalu satu arah:

```
Pengguna mengetuk tombol
  → Screen mengirim event
  → ViewModel memproses (reduce, atau panggil repository)
  → state baru
  → Screen menggambar ulang
```

**Kenapa dipisah begini?**

- `reduce` adalah fungsi murni: input sama, hasilnya pasti sama. Jadi mudah dites tanpa membuka aplikasi.
- Screen tidak tahu dari mana datanya, jadi bisa ditampilkan di Preview dengan data contoh.
- ViewModel tetap hidup saat layar diputar, jadi isian tidak hilang.

**Tiga kebiasaan yang muncul di semua ViewModel**

1. `private val _uiState = MutableStateFlow(...)` lalu `val uiState = _uiState.asStateFlow()`. Yang bisa diubah disembunyikan, yang dibuka ke luar hanya bisa dibaca. Ini contoh enkapsulasi.
2. `collectInto(...)` untuk mendengarkan data dari repository. Kalau gagal, layar masuk keadaan error.
3. `launchSave(...)` untuk menyimpan. Fungsi ini mengatur status LOADING, SUCCESS, atau ERROR, dan mencegah data tersimpan dua kali saat tombol diketuk dua kali.

---

## 3. Alur lengkap: mencatat pengeluaran

Contoh: beli kopi Rp25.000 dari GoPay.

1. Pengguna mengetuk tombol **+** di `BottomBar.kt`. Aplikasi pindah ke route `transaction_form`.
2. `TransactionFormRoute.kt` membuat `TransactionViewModel`, lalu menampilkan `TransactionFormScreen`.
3. Pengguna memilih kategori Minuman. Screen mengirim `CategorySelected`.
4. `reduce` di `TransactionFormUiState.kt` menentukan lembar berikutnya. Kalau kategorinya punya bajet, muncul pilihan bajet. Kalau tidak, langsung ke keypad nominal.
5. Pengguna mengisi nominal, memilih sumber dana, lalu masuk halaman **Konfirmasi transaksi**. Semua pencatatan baru, termasuk dari suara dan struk, wajib lewat halaman ini.
6. Pengguna mengetuk Simpan. `TransactionViewModel.save()` memeriksa `canSave`, mengubah state jadi `TransactionEntity`, lalu memanggil `transactions.add(...)`.
7. `RoomTransactionRepository.add()` memvalidasi isi, lalu membuka satu transaksi database:
   - `BalanceLedger.applyDeltas()` memotong saldo aset dan kantong.
   - Baris transaksi disimpan ke tabel `transactions`.
   - Kalau saldo jadi minus, `InsufficientBalanceException` dilempar dan semuanya dibatalkan.
8. Setelah berhasil, `WorkScheduler.checkBudget()` memasang pekerjaan latar untuk mengecek apakah bajet sudah 80% atau lewat 100%.
9. Room memberi tahu semua `Flow` yang membaca tabel itu. Beranda, Aktivitas, dan Bajet berubah sendiri tanpa di-refresh manual.

Kalimat pendek untuk menjawab: *"Layar kirim event ke ViewModel, ViewModel panggil repository, repository simpan ke Room dalam satu transaksi, lalu Flow mengirim data baru kembali ke layar."*

---

## 4. Istilah yang wajib bisa dijelaskan

| Istilah | Penjelasan singkat | Contoh di RupiKu |
| --- | --- | --- |
| `data class` | Class untuk menyimpan data; otomatis punya `copy`, `equals`, `toString` | `AssetUi`, `HomeUiState` |
| `enum class` | Pilihan yang jumlahnya tetap | `TransactionType` |
| `sealed interface` | Daftar tipe yang tertutup, jadi `when` bisa dicek lengkap oleh compiler | `HomeEvent`, `SignInResult` |
| `interface` | Kontrak: apa yang bisa dilakukan, tanpa menyebut caranya | `TransactionRepository` |
| `abstract class` | Class induk yang sebagian isinya harus dilengkapi anaknya | `BudgetPeriod` |
| `object` | Class yang hanya punya satu instance (singleton) | `BudgetCalculator` |
| Extension function | Menambah fungsi ke tipe yang sudah ada | `Long.toRupiah()` |
| `suspend` | Fungsi yang bisa menunggu tanpa membuat layar macet | `transactions.add()` |
| `Flow` | Aliran data yang terus mengirim nilai baru | `observeAssets()` |
| `StateFlow` | Flow yang selalu punya nilai terakhir | `uiState` |
| `combine` | Menggabungkan beberapa Flow; dihitung ulang kalau salah satunya berubah | `HomeViewModel` |
| `by lazy` | Dibuat saat pertama kali dipakai | Isi `AppContainer` |
| Composable | Fungsi yang menggambar tampilan | `HomeScreen` |
| Recomposition | Composable digambar ulang karena state berubah | Semua layar |
| State hoisting | State dipegang di atas, tampilan hanya menerima nilai dan mengirim event | `Screen(state, onEvent)` |
| Dependency injection | Objek yang dibutuhkan diberikan dari luar, bukan dibuat sendiri | Constructor ViewModel |
| Repository | Perantara antara ViewModel dan sumber data | `RoomAssetRepository` |
| Entity, DAO, Database | Tabel, kumpulan query, dan pintu masuk Room | Folder `data/db` |
| Transaksi database | Beberapa perubahan yang harus berhasil semua atau batal semua | `db.withTransaction` |
| Migrasi | Langkah mengubah struktur tabel lama tanpa menghapus data | `Migrations.kt` |

---

## 5. Pintu masuk aplikasi

**`RupiKuApplication.kt`**
Class pertama yang hidup saat aplikasi dibuka. Tugasnya membuat `AppContainer` dan memasang App Check (pengaman Firebase).

**`AppContainer.kt`**
Tempat merakit semua objek besar: database, repository, AI, notifikasi. Ini dependency injection buatan sendiri, tanpa library seperti Hilt.
- Hampir semuanya memakai `by lazy`, jadi baru dibuat saat dibutuhkan.
- `today` adalah tanggal hari ini yang diamati layar. Nilainya diperbarui saat aplikasi dibuka lagi, bukan tepat tengah malam.
- `onAppResumed()` dipanggil setiap aplikasi dibuka: pasang pengingat, simpan badge, dan majukan periode bajet yang sudah lewat.
- `appScope` dipakai untuk pekerjaan yang harus selesai walau layarnya sudah ditutup, misalnya menghapus foto struk.

**`MainActivity.kt`**
Satu-satunya Activity. Membaca pilihan tema, lalu menampilkan `RupiKuNavHost` di dalam `RupiKuTheme`. Saat `onResume`, memanggil `onAppResumed()`. Ada pintu khusus build debug untuk langsung membuka route tertentu, dipakai skrip screenshot.

**`app/src/debug/java/com/nucleus/rupiku/AppCheck.kt`**
Versi untuk build debug. Memasang App Check dengan token debug yang dibaca dari `local.properties`.

**`app/src/release/java/com/nucleus/rupiku/AppCheck.kt`**
Versi untuk build release, isinya fungsi kosong karena Play Integrity belum disiapkan. Nama filenya sama dengan versi debug, dan Gradle memilih salah satu sesuai jenis build.

---

## 6. domain: aturan keuangan

Isinya Kotlin biasa, tanpa kode database atau tampilan. Satu pengecualian kecil: `Category.kt` menyimpan id gambar ikon, jadi ia mengenal `R.drawable`.

**`domain/TransactionType.kt`**
Tiga jenis transaksi: `EXPENSE` (pengeluaran), `INCOME` (pemasukan), `TRANSFER` (pindah dana).

**`domain/InputSource.kt`**
Asal catatan: `MANUAL`, `VOICE`, atau `RECEIPT`.

**`domain/FundSource.kt`**
Penunjuk sumber dana: id aset dan id kantong. Kalau `pocketId` null, artinya uang yang belum dibagi ke kantong mana pun (Tak dialokasikan).

**`domain/Category.kt`**
Data kategori. Ada 22 kategori bawaan: 17 pengeluaran dan 6 pemasukan, dengan Transfer dipakai di keduanya (17 + 6 − 1 = 22).
- Pengguna bisa membuat kategori sendiri. Kuncinya berbentuk `custom_<id>`.
- `forType` memilih kategori sesuai jenis transaksi. `fromKey` mencari kategori dari kunci yang tersimpan di database.
- `validateCustomName` menolak nama kosong, lebih dari 20 huruf, atau yang sudah dipakai.
- Memakai `data class`, bukan `enum`, karena enum tidak bisa ditambah saat aplikasi berjalan.

**`domain/CategoryOrder.kt`**
Mengurutkan kategori sesuai pilihan pengguna. `moved` memindahkan satu kartu. Lainnya dan Pemasukan Lainnya selalu terkunci di akhir.

**`domain/CurrencyFormat.kt`**
Mengubah angka jadi teks. `25000.toRupiah()` menjadi `Rp25.000`. Ada juga `toGrouped` (tanpa Rp) dan `formatPercent` (memakai koma).

**`domain/IndoDate.kt`**
Format tanggal Indonesia, misalnya "14 Des 2026" dan "3 hari lagi". Nama bulan ditulis sendiri supaya hasilnya sama di semua HP, apa pun bahasa HP-nya.

**`domain/KeypadExpression.kt`**
Isi keypad kalkulator, disimpan sebagai teks seperti `20000+5000`.
- `press(key)` mengembalikan salinan baru; objek lamanya tidak diubah (immutable).
- `value` menghitung dari kiri ke kanan. Tanda di akhir diabaikan, dan operator dobel diganti yang terakhir.
- Maksimal 12 digit per angka.

**`domain/StreakCalculator.kt`**
Menghitung streak mencatat.
- Hari pertama belum menyala. Hari kedua berturut-turut, streak menyala dengan angka 1.
- Bolong tepat 1 hari masih ditoleransi kalau streak sudah menyala. Bolong 2 hari atau lebih, mulai ulang.
- Yang dihitung adalah tanggal **mencatat** (`recorded_at`), bukan tanggal transaksinya. Jadi streak tidak bisa diakali dengan mengisi tanggal mundur.
- `MILESTONES` berisi 3, 7, dan 30 hari untuk badge.

**`domain/ReminderTime.kt`**
Menghitung pukul 19.00 berikutnya. Sebelum jam 19 berarti hari ini, setelah itu berarti besok.

**`domain/DeviceClock.kt`**
Jam yang membaca zona waktu HP setiap kali dipakai, jadi tetap benar kalau pengguna pindah zona waktu.

### domain/budget

**`domain/budget/BudgetPeriod.kt`** (contoh inheritance utama)
`BudgetPeriod` adalah abstract class. Tiga turunannya: `WeeklyPeriod`, `MonthlyPeriod`, `YearlyPeriod`.
- Anak hanya mengisi `start` dan `end`, karena cuma itu yang berbeda.
- Induk menyediakan `remainingDays` (sisa hari, termasuk hari ini) dan `nextStart`, karena rumusnya sama.
- `BudgetPeriodType.toPeriod()` mengubah pilihan di database menjadi objek periodenya. Setelah itu kode cukup memanggil `period.end(today)` tanpa peduli jenisnya. Itulah polimorfisme.
- Turunannya memakai `object` karena tidak menyimpan data, jadi satu instance sudah cukup.

**`domain/budget/BudgetCalculator.kt`** (paling mungkin ditanya)
- `dailyAllowance` = sisa bajet dibagi sisa hari, dibulatkan ke bawah. Contoh: sisa Rp300.000 untuk 10 hari berarti Rp30.000 per hari. Kalau bajet habis, hasilnya 0.
- `usedPercent` = terpakai × 100 ÷ batas. Kalau batasnya 0, hasilnya 0 supaya tidak membagi dengan nol.
- `status`: di bawah 80% Aman, 80 sampai 100% Hampir habis, di atas 100% Melebihi batas. Tepat 100% masih Hampir habis.
- `parseValue`, `limitFromValue`, dan `LimitType.VALUE` adalah sisa fitur lama, yaitu batas bajet berupa persentase saldo.

**`domain/budget/BudgetAlert.kt`**
Mengubah pemakaian bajet jadi level peringatan: 0, 80, atau 100. Memakai `BudgetCalculator.status` supaya notifikasi dan tampilan tidak pernah berbeda.

**`domain/budget/BudgetMatcher.kt`**
Mencari bajet yang disebut di ucapan atau struk, misalnya "gojek harian". Nama utuh terpanjang menang. "go jek" tetap cocok dengan "Gojek". Kalau ada dua yang sama kuat, hasilnya null dan pengguna memilih sendiri. Pencocokan berjalan di HP.

### domain/report dan domain/subscription

**`domain/report/ReportCalculator.kt`**
Menentukan rentang tanggal laporan dan pembandingnya, lalu menjumlahkan per kategori. `summarize<K>` memakai generic, jadi bisa mengelompokkan berdasarkan kunci apa saja.

**`domain/subscription/BillingPeriod.kt`**
Periode tagihan: Bulanan atau Tahunan.

**`domain/subscription/DueDate.kt`**
Memajukan jatuh tempo satu periode. Tagihan tanggal 31 jatuh di 28 atau 29 pada Februari, lalu kembali ke 31 di bulan Maret. Itu sebabnya tanggal asli (`dueDay`) disimpan terpisah.

---

## 7. data: penyimpanan

### data/balance

**`data/balance/BalanceLedger.kt`** (penting)
Satu-satunya jalan untuk mengubah saldo karena transaksi.
- `balanceDeltas()` mengubah transaksi jadi daftar perubahan saldo. Pengeluaran: −nominal. Pemasukan: +nominal. Pindah dana: − di asal dan + di tujuan.
- `undo()` membalik tanda, dipakai saat transaksi diubah atau dihapus.
- `applyDeltas()` menerapkan perubahan di dalam satu transaksi database.
- `requireValid()` melempar `InsufficientBalanceException` kalau kantong atau uang Tak dialokasikan jadi minus. Semua perubahan otomatis batal.
- Dibuat satu pintu supaya aturan "saldo tidak boleh minus" tidak perlu ditulis berulang.

**`data/balance/InsufficientBalanceException.kt`**
Error khusus saat saldo kurang. Membawa sumber dana mana yang kurang dan berapa kekurangannya, supaya pesannya bisa jelas: "Saldo GoPay kurang Rp5.000".

### data/db: database Room

**`data/db/RupiKuDatabase.kt`**
Pintu masuk database, sekarang versi 3. Mendaftarkan 8 entity (tabel), 7 DAO, migrasi, dan converter. Barang struk tidak punya DAO sendiri karena selalu diurus bersama transaksinya.

**`data/db/Migrations.kt`**
Cara menaikkan versi database tanpa menghapus data pengguna.
- 1 ke 2: transaksi menyimpan bajetnya sendiri (`budget_id`), dan ada tabel baru untuk barang struk.
- 2 ke 3: bajet tidak lagi terikat sumber dana, dan bajet yang sudah selesai diaktifkan lagi.

**`data/db/Converters.kt`**
SQLite tidak mengenal `LocalDate`, enum, dan `BigDecimal`. File ini mengubahnya jadi teks saat disimpan dan sebaliknya saat dibaca.

#### Entity (tabel)

| File | Isi | Yang perlu diingat |
| --- | --- | --- |
| `data/db/entity/AssetEntity.kt` | Aset: nama, penyedia, jenis, saldo | Jenisnya BANK, EWALLET, atau CASH |
| `data/db/entity/PocketEntity.kt` | Kantong di dalam aset | Aset dihapus, kantongnya ikut terhapus (CASCADE) |
| `data/db/entity/TransactionEntity.kt` | Transaksi | `date` = tanggal kejadian, `recordedAt` = waktu dicatat. Bajet dihapus, `budgetId` jadi null (SET NULL) dan transaksinya tetap ada |
| `data/db/entity/TransactionItemEntity.kt` | Barang di struk: nama, jumlah, harga | Ikut terhapus bersama transaksinya |
| `data/db/entity/BudgetEntity.kt` | Bajet: nama, kategori, batas, periode | Kolom sumber dana, `repeat`, dan `finished` adalah sisa desain lama |
| `data/db/entity/SubscriptionEntity.kt` | Tagihan langganan | Menyimpan `dueDay` dan `nextDueDate` |
| `data/db/entity/ChatMessageEntity.kt` | Pesan chat | Jawaban asisten disimpan sebagai JSON |
| `data/db/entity/CustomCategoryEntity.kt` | Kategori buatan pengguna | Menyimpan kunci ikon yang dipilih |

Dua file berikut bukan tabel, tetapi hasil gabungan query:

- **`data/db/entity/AssetWithPockets.kt`**: aset beserta kantongnya (`@Relation`). `unallocated` = saldo aset dikurangi jumlah isi kantong.
- **`data/db/entity/BudgetWithUsage.kt`**: bajet beserta jumlah yang sudah terpakai.

#### DAO (kumpulan query)

Fungsi yang mengembalikan `Flow` akan mengirim data baru setiap tabelnya berubah. Fungsi `suspend` hanya berjalan sekali.

- **`data/db/dao/AssetDao.kt`**: tambah, baca, ubah saldo, dan hapus aset.
- **`data/db/dao/PocketDao.kt`**: hal yang sama untuk kantong.
- **`data/db/dao/TransactionDao.kt`**: transaksi dan barang struk. Ada query per rentang tanggal, per aset, serta `assignBudget` dan `clearBudget` untuk memasang atau melepas bajet.
- **`data/db/dao/BudgetDao.kt`**: pemakaian bajet dihitung langsung di SQL. `LEFT JOIN` dipakai supaya bajet yang belum terpakai tetap muncul, dan `COALESCE(..., 0)` mengubah null jadi 0.
- **`data/db/dao/SubscriptionDao.kt`**: tagihan, termasuk yang jatuh tempo sampai tanggal tertentu.
- **`data/db/dao/ChatMessageDao.kt`**: simpan, baca, dan hapus percakapan.
- **`data/db/dao/CustomCategoryDao.kt`**: kategori kustom.

### data/prefs: DataStore

**`data/prefs/UserPreferencesRepository.kt`**
Pengaturan kecil yang tidak perlu tabel: tema, kuota chat harian, kuota suara dan struk, badge, toggle notifikasi, urutan kategori, aset yang boleh dibaca chatbot, dan mode tanpa akun. Kuota disimpan bersama tanggalnya. Begitu tanggal berganti, hitungannya mulai dari 0.

**`data/prefs/StreakBadges.kt`**
Mengamati tanggal pencatatan lalu menyimpan badge saat streak mencapai 3, 7, atau 30 hari. Badge yang sudah didapat tidak hilang walau transaksinya dihapus.

### data/network dan data/receipt

**`data/network/NetworkMonitor.kt`**
Mengamati koneksi internet sebagai `Flow<Boolean>`. Yang dicek adalah internet yang benar-benar berfungsi, bukan sekadar tersambung ke Wi-Fi.

**`data/receipt/ReceiptStore.kt`**
Interface `ReceiptStore` dan implementasinya, `FileReceiptStore`, untuk menyimpan foto struk di folder pribadi aplikasi (`filesDir/receipts`). Database hanya menyimpan path fotonya. Sebelum membaca atau menghapus, path dicek supaya tidak bisa keluar dari folder itu.

### data/repository

Polanya: **interface** berisi kontrak, **class Room...** berisi isinya. ViewModel hanya kenal interface-nya, jadi di unit test bisa diganti versi palsu.

**`data/repository/AssetRepository.kt`**: kontrak untuk aset dan kantong.

**`data/repository/RoomAssetRepository.kt`**
Tambah aset, ganti nama, atur kantong, hapus aset. Mengatur kantong tidak mengubah saldo aset, hanya pembagiannya. Menghapus aset ikut menghapus transaksi, tagihan, dan foto struknya.

**`data/repository/TransactionRepository.kt`**: kontrak untuk transaksi.

**`data/repository/RoomTransactionRepository.kt`** (penting)
- `add`: validasi, potong saldo, simpan. Saldo dan catatan berada di satu transaksi database.
- `update`: batalkan efek transaksi lama, lalu pasang efek yang baru. Waktu pencatatan asli dipertahankan.
- `delete`: kembalikan saldo, lalu hapus.
- `validate`: nominal harus lebih dari 0, pindah dana harus ke kantong berbeda dan tanpa kategori, selain itu wajib punya kategori.
- Setelah pengeluaran tersimpan, `onExpenseSaved` memicu pengecekan bajet.

**`data/repository/BudgetRepository.kt`**: kontrak bajet dan `BudgetInput` (isian form).

**`data/repository/RoomBudgetRepository.kt`**
- `refreshPeriods` memajukan bajet yang periodenya sudah lewat. Inilah reset otomatis: tanggalnya digeser, lalu pemakaian kembali dihitung dari transaksi di periode baru.
- `adoptExpenses` memasukkan pengeluaran yang sudah ada ke bajet, tetapi hanya kalau bajet itu satu-satunya di kategorinya. Kalau ada dua, aplikasi tidak menebak.

**`data/repository/SubscriptionRepository.kt`**: kontrak tagihan.

**`data/repository/RoomSubscriptionRepository.kt`**
`pay` melakukan dua hal dalam satu transaksi database: mencatat pengeluaran dan memajukan jatuh tempo. Kalau saldo kurang, dua-duanya batal, jadi tagihan tidak mungkin lunas tanpa uangnya terpotong.

**`data/repository/ChatRepository.kt`**
Kontrak chat, batas 20 chat per hari, dan `ChatAnswer` (bentuk jawaban yang disimpan sebagai JSON).

**`data/repository/RoomChatRepository.kt`** (penting)
Urutan `ask`:
1. Cek kuota.
2. Tentukan apakah ini rencana membeli. "Mau beli sepatu 800rb" masuk ke `advise`, pertanyaan lain masuk ke `answer`.
3. `advise`: hitung simulasi di HP dulu, lalu minta Gemini menyusun penjelasannya. Kalau harganya belum disebut, aplikasi bertanya balik tanpa memanggil Gemini.
4. `answer`: kirim ringkasan angka dari aset yang diizinkan, pertanyaan yang namanya sudah disamarkan, dan maksimal 6 pesan terakhir.
5. Pertanyaan dan jawaban baru disimpan setelah jawabannya ada. Kuota berkurang hanya kalau Gemini berhasil menjawab.

**`data/repository/FinanceSummaryBuilder.kt`**
Menyusun ringkasan keuangan untuk Gemini, hanya dari aset yang diizinkan. Bajet yang memuat belanja dari aset tertutup ikut disembunyikan.

**`data/repository/AuthRepository.kt`**: kontrak login, `AuthUser`, dan `SignInResult` (hasil login sebagai sealed interface).

**`data/repository/FirebaseAuthRepository.kt`**
Login Google: Credential Manager menampilkan pilihan akun, memberi token, lalu token ditukar ke Firebase. Error diubah jadi pesan yang mudah dimengerti, misalnya "Sambungkan internet".

**`data/repository/CategoryRepository.kt`**
Kategori kustom dan urutannya. Satu-satunya repository tanpa interface, karena implementasinya memang cuma satu dan bagian yang perlu diganti saat test cukup DAO-nya.

**`data/repository/UserDataRepository.kt`**
Interface dan implementasinya (`LocalUserDataRepository`) untuk dua hal: ekspor semua data ke file JSON, dan hapus semua data (tabel, preferensi, foto, serta pekerjaan latar).

---

## 8. ai: suara, struk, dan chatbot

Dua kontrak utama: `TransactionDraftParser` (suara dan struk) dan `FinanceAssistant` (chat). Keduanya contoh interface dengan lebih dari satu implementasi.

### Suara dan struk

**`ai/TransactionDraftParser.kt`**
Interface dengan dua fungsi: `parseVoice` dan `parseReceipt`. Hasilnya `TransactionDraft`, yaitu catatan setengah jadi yang masih harus dikonfirmasi pengguna. Batas isian juga di sini, misalnya catatan maksimal 8 kata.

**`ai/GeminiTransactionParser.kt`**
Implementasi memakai Gemini.
- Gemini diminta menjawab dalam JSON dengan bentuk yang sudah ditentukan (`responseSchema`), jadi hasilnya bisa dibaca kode.
- Foto diperkecil dulu ke maksimal 1024 px supaya cepat dan hemat data.
- Hasilnya diperiksa lagi: nominal harus masuk akal, tanggal masa depan dibuang, kategori harus cocok dengan jenis transaksinya.

**`ai/OfflineTransactionParser.kt`**
Implementasi tanpa internet, memakai kata kunci dan pola teks. Untuk struk hasilnya kosong, karena foto tidak bisa dibaca tanpa AI.

**`ai/SmartTransactionParser.kt`** (penting)
Implementasi ketiga yang memilih di antara dua di atas. Coba Gemini dulu dengan batas 20 detik. Kalau gagal, terlalu lama, atau kuota 30 per hari habis, pakai yang offline. Class ini menerima dua `TransactionDraftParser` dan dirinya sendiri juga `TransactionDraftParser`, jadi ViewModel tidak perlu tahu siapa yang bekerja.

**`ai/AmountText.kt`**
Membaca nominal dari kalimat: "800rb", "1 juta 500 ribu", "Rp25.000".

**`ai/CategoryKeywords.kt`**
Menebak kategori dari kata, misalnya "kopi" menjadi Minuman. Kata umum seperti "belanja" hanya dipakai kalau tidak ada kata yang lebih jelas.

**`ai/SourceMatcher.kt`**
Mencari aset atau kantong yang disebut di teks. Kalau ragu, hasilnya null. Juga dipakai untuk menyamarkan nama aset dan email di teks.

### Tanya RupiKu

**`ai/FinanceAssistant.kt`**
Interface dengan `advise` (konsultasi sebelum membeli) dan `answer` (pertanyaan bebas). Keputusannya ada empat: aman, hati-hati, berisiko, dan saldo belum cukup.

**`ai/GeminiFinanceAssistant.kt`**
Implementasi memakai Gemini, berisi aturan prompt dan bentuk jawabannya.
- Teks pengguna dibungkus `<<< >>>` dan Gemini diberi tahu bahwa isinya data, bukan perintah. Ini pertahanan terhadap prompt injection.
- Gemini boleh lebih hati-hati dari hitungan aplikasi, tetapi tidak boleh lebih longgar. Kalau hitungan bilang berisiko, AI tidak bisa mengubahnya jadi aman.

**`ai/OfflineFinanceAssistant.kt`**
Implementasi tanpa internet yang menyusun jawaban dari aturan. **Tidak dipasang di aplikasi** karena Tanya RupiKu wajib online. Hanya dipakai di unit test.

**`ai/PurchaseParser.kt`**
Mengecek apakah kalimat berisi rencana membeli, lalu mengambil harga dan kategorinya.

**`ai/PurchaseSimulator.kt`**
Menghitung saldo setelah membeli, sisa setelah tagihan, dan dampaknya ke bajet, lalu memberi keputusan awal. Hitungannya di HP, bukan oleh AI, karena AI bisa salah berhitung.

**`ai/FinanceSummary.kt`**
Bentuk ringkasan keuangan dan cara mengubahnya jadi teks untuk prompt.

**`ai/NameMask.kt`**
Mengganti nama aset dan kantong jadi kode seperti `ASET1` sebelum dikirim, lalu mengembalikannya saat jawaban datang. Dengan begitu nama asli tidak ikut terkirim dalam chat.

---

## 9. notification: notifikasi

**`notification/Notifier.kt`**
Interface `Notifier` dan `SystemNotifier` yang benar-benar menampilkan notifikasi Android. Juga mengatur channel dan mengecek izin.

**`notification/BudgetAlertWorker.kt`**
`BudgetAlertCheck` berisi logikanya, `BudgetAlertWorker` hanya pembungkus untuk WorkManager. Logika dipisah supaya bisa dites tanpa WorkManager. Level yang sudah dikirim disimpan per periode, jadi peringatan 80% tidak muncul berkali-kali. Kalau error, dicoba ulang maksimal 3 kali.

**`notification/DailyReminderWorker.kt`**
Pengingat jaga streak. Hanya dikirim kalau sudah lewat jam 19, streak sedang menyala (atau di hari toleransi), dan pengguna belum mencatat hari ini.

**`notification/WorkScheduler.kt`**
Memasang pekerjaan ke WorkManager: cek bajet (sekali jalan) dan pengingat (harian). Kalau gagal memasang, errornya hanya dicatat, supaya transaksi yang sedang disimpan tidak ikut gagal.

**Kenapa WorkManager?** Karena pekerjaannya tetap berjalan walau aplikasi ditutup atau HP dinyalakan ulang.

---

## 10. nav: perpindahan layar

**`nav/Routes.kt`**
Daftar alamat layar. Ada 14 route: `login`, `home`, `add_asset`, `asset/{assetId}`, `transaction_form`, `activity`, `budget`, `budget_form`, `budget/{budgetId}`, `subscription`, `assistant`, `more`, `streak_detail`, `category`. Alamat ditaruh di satu tempat supaya tidak salah ketik.

**`nav/RupiKuNavHost.kt`**
Peta seluruh aplikasi. Menampilkan intro, lalu menentukan layar awal: `home` kalau sudah login atau memakai mode tanpa akun, `login` kalau belum. Kalau sesi berakhir, pengguna dikembalikan ke Login. Navigasi bawah juga dipasang di sini.

**`nav/BottomBar.kt`**
Navigasi bawah: empat tab (Beranda, Aktivitas, Budget, Lainnya) dan tombol **+**. Tab bisa diketuk atau digeser. `navigateToTab` menjaga supaya layar tidak menumpuk saat bolak-balik antar tab.

---

## 11. ui: bagian yang dipakai bersama

### ui/common, ui/model, ui/theme, ui/sample

**`ui/common/ViewModelSupport.kt`**
Alat bantu semua ViewModel.
- `appViewModel`: membuat ViewModel dan mengisinya dengan repository dari `AppContainer`.
- `collectInto`: mendengarkan Flow dan menangani kegagalan.
- `launchSave`: proses simpan. Status LOADING dipasang **sebelum** coroutine jalan, jadi ketukan kedua sudah ditolak. Loading ditahan minimal 1 detik supaya animasinya terlihat.
- `logFailure`: hanya mencatat jenis error, karena pesan error bisa berisi data pengguna.

**`ui/model/UiModels.kt`**
Data yang siap ditampilkan: `AssetUi`, `BudgetUi`, `BillUi`, `TransactionUi`, `StreakUi`, dan lainnya. Dipisah dari entity supaya perubahan tabel tidak langsung merusak tampilan.

**`ui/model/Mappers.kt`**
Mengubah entity database jadi model tampilan lewat fungsi `toUi()`. Kategori yang tidak dikenali menjadi Lainnya, jadi aplikasi tidak crash.

**`ui/model/Reports.kt`**
Menyusun laporan pengeluaran dan pemasukan dengan bantuan `ReportCalculator`.

**`ui/model/FundSources.kt`**
Daftar sumber dana yang bisa dipilih, saldonya, dan labelnya (misalnya "BCA · Tabungan").

**`ui/theme/Color.kt`**
Semua warna, lengkap dengan versi terang dan gelap, serta pilihan tema (`AppThemeMode`).

**`ui/theme/Theme.kt`**
`RupiKuTheme`, pembungkus Material 3 dengan warna dan huruf RupiKu. Efek riak bawaan Android dimatikan karena tombol punya efek tekan sendiri.

**`ui/theme/Tokens.kt`**
Ukuran standar: jarak, sudut, tinggi tombol. Area sentuh minimal 44 dp. Mengubah satu angka di sini berlaku di semua layar.

**`ui/theme/Type.kt`**
Gaya huruf Plus Jakarta Sans dalam berbagai ukuran.

**`ui/sample/SampleData.kt`**
Data contoh. Hanya dipakai Preview dan test, tidak pernah tampil di aplikasi yang berjalan.

### ui/components

Komponen yang dibuat sekali lalu dipakai di banyak layar.

| File | Tugas |
| --- | --- |
| `ui/components/AmountKeypad.kt` | Keypad kalkulator, tampilan nominal, dan lembar nominal (`AmountKeypadSheet`) |
| `ui/components/Background.kt` | Gambar latar semua layar, versi terang dan gelap |
| `ui/components/Buttons.kt` | Tombol utama, garis tepi, hapus, pil, dan ikon bulat. Enum `SaveMorphStatus` juga di sini |
| `ui/components/CategoryTileGrid.kt` | Grid kategori 4 kolom dan kartu **+ Baru** |
| `ui/components/Controls.kt` | Pilihan segmen, toggle, radio, progress bar, titik halaman, dan kotak pesan |
| `ui/components/DataLoadState.kt` | Mengatur tampilan saat memuat, gagal, atau berhasil. Saat gagal muncul tombol Coba lagi |
| `ui/components/DonutChart.kt` | Hitungan donut: besar sudut, penggabungan irisan kecil jadi Lainnya, dan irisan mana yang diketuk |
| `ui/components/InteractiveDonut.kt` | Gambar donut yang bisa diketuk, dipakai Beranda dan Laporan |
| `ui/components/FabMorphTransition.kt` | Animasi tombol **+** yang memekar jadi layar Catat transaksi |
| `ui/components/FadeUp.kt` | Animasi muncul naik berurutan pada isi daftar |
| `ui/components/Fields.kt` | Kolom teks dan kolom pilihan dengan satu gaya |
| `ui/components/FundSourcePicker.kt` | Pilihan aset dan kantong. Yang saldonya kurang tidak bisa dipilih. Logo bank juga dicocokkan di sini |
| `ui/components/HorizontalSwipe.kt` | Modifier untuk geser kiri dan kanan |
| `ui/components/Layout.kt` | Kerangka semua layar: header di atas, lembar putih di bawah, dan tombol kembali |
| `ui/components/MessageSnackbar.kt` | Pesan singkat di bawah layar |
| `ui/components/MorphSaveButton.kt` | Tombol simpan yang berubah jadi loading, lalu centang hijau atau silang merah |
| `ui/components/NewCategorySheet.kt` | Lembar membuat kategori: nama dan gambar |
| `ui/components/PressEffects.kt` | Efek membal saat tombol atau kartu ditekan |
| `ui/components/Rows.kt` | Baris daftar standar (`ListRow`) |
| `ui/components/RupiKuDatePicker.kt` | Pilih tanggal, memakai DatePicker Material 3 di dalam lembar bawah |
| `ui/components/SharedTransitions.kt` | Animasi antar layar dan panel putih yang tersambung dari layar ke layar |
| `ui/components/StepBottomSheet.kt` | Lembar pop-up dari bawah untuk seluruh aplikasi. Bisa ditarik turun, dan terkunci selama proses simpan |
| `ui/components/SummaryCard.kt` | Kartu ringkasan kecil: ikon, judul, nominal |
| `ui/components/TransactionRow.kt` | Satu baris transaksi, dipakai di Aktivitas, Detail aset, dan Detail bajet |

---

## 12. ui: layar satu per satu

### Intro dan login

**`ui/intro/AppIntroScreen.kt`**
Animasi pembuka 3 detik: tulisan RupiKu, tiga kartu, lalu slogan. Angka di kartunya hanya hiasan.

**`ui/login/LoginUiState.kt`**: state (sedang login atau tidak, pesan error), event, dan reducer.

**`ui/login/AuthViewModel.kt`**: menjalankan login Google atau masuk tanpa akun. Ketukan kedua saat login berjalan diabaikan.

**`ui/login/LoginRoute.kt`**: menyambungkan ViewModel ke layar.

**`ui/login/LoginScreen.kt`**: tombol Masuk dengan Google, Lanjut tanpa akun, serta Ketentuan Layanan dan Kebijakan Privasi.

### Beranda

**`ui/home/HomeUiState.kt`**
Semua data Beranda. Total aset, tagihan belum dibayar, dan peringatan bajet dihitung dari data lain (`get()`), bukan disimpan, supaya tidak pernah basi. `canPay` memastikan saldo cukup sebelum membayar.

**`ui/home/HomeViewModel.kt`**
Contoh `combine` yang bagus untuk dijelaskan: aset, bajet, tagihan, transaksi, dan tanggal digabung jadi satu state. Saat data baru datang, hanya bagian datanya yang diganti, jadi lembar bayar yang sedang terbuka tidak tertutup. Fungsi `pay()` membayar tagihan.

**`ui/home/HomeRoute.kt`**: navigasi dari Beranda dan permintaan izin notifikasi (sekali).

**`ui/home/HomeScreen.kt`**: susunan Beranda. Header mengecil saat layar digulir, memakai `NestedScrollConnection`.

**`ui/home/HomeBalanceHeader.kt`**: total aset, tombol mata untuk menyembunyikan saldo, dan tombol Tanya RupiKu.

**`ui/home/AllowanceCard.kt`**: kartu Jatah hari ini, satu bajet per geseran.

**`ui/home/HomeAssets.kt`**: tumpukan kartu aset yang bisa digeser. Warna kartu bergilir sesuai urutan aset.

**`ui/home/HomeBillsCard.kt`**: maksimal 3 tagihan terdekat dan lembar Bayar tagihan.

**`ui/home/HomeReportCard.kt`**: Ringkasan Keuangan bulan ini dalam tiga donut: pengeluaran, pemasukan, dan arus kas.

### Aset

**`ui/asset/AddAssetUiState.kt`**: state dua langkah: pilih penyedia (`SOURCE`), lalu isi nama dan saldo (`DETAILS`).

**`ui/asset/AddAssetViewModel.kt`**: menyimpan aset baru. Saldo awal boleh Rp0 dan tidak dihitung sebagai pemasukan.

**`ui/asset/AddAssetScreen.kt`**: petak pilihan bank, dompet digital, dan tunai, lalu keypad saldo.

**`ui/asset/AssetDetailUiState.kt`**: state detail aset, editor kantong, ubah nama (maksimal 30 huruf), dan konfirmasi hapus.

**`ui/asset/AssetViewModel.kt`**: memuat satu aset dan 5 transaksi terakhirnya, menyimpan kantong, mengganti nama, menghapus. Kalau asetnya sudah tidak ada, layar ditutup.

**`ui/asset/AssetDetailScreen.kt`**: tampilan detail aset beserta lembar Ubah aset dan Hapus aset. Sebelum menghapus, pengguna melihat apa saja yang ikut hilang.

**`ui/asset/PocketAllocationEditor.kt`**: isian pembagian kantong. Muncul peringatan kalau jumlah kantong melebihi saldo aset.

**`ui/asset/AssetRoutes.kt`**: route tambah aset dan detail aset. Kalau pengguna datang dari form transaksi, setelah menyimpan ia dikembalikan ke form itu.

### Catat transaksi (bagian terbesar)

**`ui/transaction/TransactionFormUiState.kt`** (penting)
State, event, dan reducer paling besar di aplikasi. Yang perlu dikuasai:
- `sheet`: lembar yang sedang terbuka. Karena hanya satu variabel, dua lembar tidak mungkin terbuka bersamaan.
- `isReviewing`: sedang di halaman konfirmasi.
- `isSourceSufficient`: saldo cukup atau tidak. Saat mengubah transaksi lama, nominal lamanya ikut diperhitungkan.
- `canSave`: syarat tombol Simpan aktif.
- `selectedBudget`: satu-satunya bajet yang akan terpotong.
- `expenseDraft`: pengeluaran yang ditunda saat pengguna memilih "Pindah dana dulu", lalu dikembalikan setelah pindah dana selesai.

**`ui/transaction/TransactionViewModel.kt`** (penting)
Mengurus simpan, ubah, hapus, scan struk, dan suara.
- Saat proses simpan berjalan, event lain diabaikan.
- Foto yang belum jadi milik transaksi dicatat di `pendingPhotos`, dan dihapus kalau pengguna batal.
- Scan yang gagal tidak membuang fotonya. Pengguna tetap masuk halaman konfirmasi dan mengisi manual.

**`ui/transaction/TransactionFormRoute.kt`**: izin kamera dan mikrofon, membuka kamera atau galeri, dan menjalankan perekam suara. Ditaruh di sini karena semua itu butuh Activity atau Context.

**`ui/transaction/TransactionFormScreen.kt`**: layar utama form: tab jenis transaksi, grid kategori, ikon kamera dan mikrofon.

**`ui/transaction/TransactionFormSheets.kt`**: memilih lembar yang tampil berdasarkan `state.sheet`: nominal, sumber dana, bajet, kategori, dan konfirmasi hapus.

**`ui/transaction/TransactionDetailPage.kt`**: halaman Konfirmasi dan Ubah transaksi. Tombol simpan baru aktif setelah 0,4 detik, supaya ketukan ganda pada tombol Lanjut tidak langsung menyimpan.

**`ui/transaction/TransferKeypadBody.kt`**: isian pindah dana: Dari, Ke, tombol tukar, dan keypad.

**`ui/transaction/SmartDraft.kt`**
Mengisi form dari hasil suara atau struk. Urutan sumber dana: yang disebut pengguna, lalu kantong Utama, lalu aset pertama. Kolom hasil draf dicatat di `drafted`, jadi saat scan diulang yang dikosongkan hanya isian dari AI, bukan yang diketik pengguna.

**`ui/transaction/VoiceRecorder.kt`**
Pembungkus `SpeechRecognizer` Android dengan bahasa `id-ID`. Hasilnya dikirim lewat tiga callback: teks sementara, teks akhir, dan gagal. Hanya boleh dipakai di main thread, sesuai syarat Android.

**`ui/transaction/VoiceInputSheet.kt`**: lembar Catat dengan suara beserta animasinya.

**`ui/transaction/CameraInputSheet.kt`**: lembar ambil foto atau pilih dari galeri, lalu animasi pemindaian.

**`ui/transaction/ReceiptReview.kt`**: kartu foto struk dan daftar barangnya. Barang bisa ditambah, diubah, atau dihapus. Kalau jumlah barang tidak sama dengan nominal, selisihnya ditampilkan.

### Aktivitas

**`ui/activity/ActivityUiState.kt`**
State riwayat dan laporan. `HistoryFilter.matches` menentukan transaksi lolos filter atau tidak; filter kosong berarti semua. `filterDraft` menampung pilihan sementara yang baru berlaku setelah Terapkan diketuk.

**`ui/activity/ActivityViewModel.kt`**: mengambil transaksi bulan terpilih dan bulan sebelumnya sebagai pembanding. Laporan dibuka dengan bulan lalu dan tidak bisa memilih bulan berjalan. Bulan berjalan dipantau lewat Riwayat.

**`ui/activity/ActivityRoute.kt`**: menyambungkan ViewModel, layar, dan navigasi.

**`ui/activity/ActivityScreen.kt`**: kerangka layar, pemilih bulan, dan lembar Filter.

**`ui/activity/HistoryTab.kt`**: isi tab Riwayat, transaksi dikelompokkan per tanggal di dalam `LazyColumn`.

**`ui/activity/ActivityTrendCard.kt`**: grafik garis pengeluaran atau pemasukan yang terus dijumlahkan per hari. Garis utuh bulan ini, garis putus-putus bulan lalu. Digambar sendiri dengan `Canvas`.

**`ui/activity/ReportTab.kt`**: isi Laporan: donut, rincian kategori, dan kartu hemat atau boros.

**`ui/activity/ReportChartData.kt`**: menghitung data untuk laporan: irisan donut, rata-rata harian, selisih dengan bulan lalu, dan sisa uang.

### Bajet

**`ui/budget/BudgetUiState.kt`**: daftar bajet, total terpakai, dan jumlah bajet yang perlu diperhatikan.

**`ui/budget/BudgetViewModel.kt`**: mengamati bajet dan kategori.

**`ui/budget/BudgetScreen.kt`**: gauge total, tombol Buat bajet, dan daftar kartu.

**`ui/budget/BudgetCard.kt`**: satu kartu bajet: terpakai, sisa, jatah per hari, dan hari menuju reset.

**`ui/budget/HalfRing.kt`**: gauge setengah lingkaran dari 25 bilah, digambar dengan `Canvas`.

**`ui/budget/BudgetFormUiState.kt`**: isian bajet dan `dailyPreview` (perkiraan jatah harian saat mengetik).

**`ui/budget/BudgetFormViewModel.kt`**: menyimpan bajet baru atau perubahan. Batas selalu dalam Rupiah dan tanpa sumber dana.

**`ui/budget/BudgetFormScreen.kt`**: isian nama, batas, periode, dan Mode harian.

**`ui/budget/BudgetDetailUiState.kt`**: state detail bajet dan konfirmasi hapus.

**`ui/budget/BudgetDetailViewModel.kt`**: memuat satu bajet dan transaksinya di periode berjalan.

**`ui/budget/BudgetDetailScreen.kt`**: tampilan detail bajet. Menghapus bajet tidak menghapus transaksinya.

**`ui/budget/BudgetRoutes.kt`**: route untuk daftar, form, dan detail bajet.

### Langganan

**`ui/subscription/SubscriptionUiState.kt`**: daftar tagihan dan form tambah. `form` null berarti sedang di daftar.

**`ui/subscription/SubscriptionViewModel.kt`**: memuat dan menyimpan tagihan.

**`ui/subscription/SubscriptionScreen.kt`**: daftar tagihan dan alur tambah: kategori, detail, lalu sumber dana.

**`ui/subscription/SubscriptionRoute.kt`**: menyambungkan ViewModel, layar, dan navigasi.

### Tanya RupiKu

**`ui/assistant/AssistantUiState.kt`**: pesan, kuota, status online, dan pertanyaan yang sedang dikirim.

**`ui/assistant/AssistantViewModel.kt`**: mengirim pertanyaan. Kalau gagal, pertanyaannya dikembalikan ke kolom ketik supaya tidak perlu diketik ulang.

**`ui/assistant/AssistantScreen.kt`**: gelembung chat, kartu simulasi, dan kolom ketik. Daftar otomatis bergulir ke pesan terbaru.

**`ui/assistant/AssetAccessSheet.kt`**: memilih aset yang boleh dibaca chatbot. Aset baru tertutup sampai diizinkan.

**`ui/assistant/AssistantRoute.kt`**: menyambungkan ViewModel, layar, dan navigasi.

### Kategori

**`ui/category/CategoryUiState.kt`**: urutan kategori dan pemakaian bulan ini.

**`ui/category/CategoryViewModel.kt`**: menyimpan urutan baru. Kalau kartu digeser cepat berkali-kali, yang disimpan urutan terakhir.

**`ui/category/CategoryScreen.kt`**: grid kategori yang bisa ditahan lalu digeser. Ada juga aksi pindah kiri dan kanan untuk pengguna pembaca layar.

**`ui/category/CategoryRoute.kt`**: menyambungkan ViewModel dan layar.

### Lainnya dan streak

**`ui/more/MoreUiState.kt`**: profil, toggle notifikasi, tema, dan dialog konfirmasi.

**`ui/more/MoreViewModel.kt`**: menyimpan pengaturan, ekspor, hapus semua data, dan keluar. Pekerjaan besar tidak bisa berjalan bersamaan.

**`ui/more/MoreRoutes.kt`**: izin notifikasi dan pemilih lokasi file ekspor. `moreViewModel()` di sini juga dipakai layar streak.

**`ui/more/MoreScreen.kt`**: menu, pengaturan, kartu streak, serta konfirmasi hapus data dan keluar.

**`ui/streak/StreakRoutes.kt`**: route detail streak.

**`ui/streak/StreakDetailScreen.kt`**: angka streak, 7 hari terakhir, tingkatan api, rekor, dan badge.

**`ui/streak/StreakFlameAnimation.kt`**: animasi api dengan `Canvas`. Hari 1 sampai 7 kuning, 8 sampai 30 oranye, di atas 30 ungu.

---

## 13. Resource dan manifest

**`app/src/main/AndroidManifest.xml`**
Kartu identitas aplikasi untuk Android. Izin yang diminta:

| Izin | Alasan |
| --- | --- |
| `INTERNET` | Login dan Gemini |
| `ACCESS_NETWORK_STATE` | Mengecek online atau offline |
| `CAMERA` | Memotret struk |
| `RECORD_AUDIO` | Mencatat dengan suara |
| `POST_NOTIFICATIONS` | Notifikasi di Android 13 ke atas |

Kamera dan mikrofon ditandai tidak wajib, jadi HP tanpa kamera tetap bisa memasang aplikasi. `allowBackup=false` supaya data keuangan tidak ikut tercadangkan otomatis. `FileProvider` dipakai agar aplikasi kamera boleh menulis foto ke folder RupiKu.

**Folder `app/src/main/res/`**

- `values/strings.xml`: nama aplikasi. Teks layar ditulis langsung di kode Compose.
- `values/colors.xml`: warna bawaan template. Warna sebenarnya ada di `Color.kt`.
- `values/themes.xml`: tema dasar tanpa action bar.
- `xml/file_paths.xml`: folder yang boleh dibagikan lewat FileProvider, hanya folder struk.
- `xml/backup_rules.xml` dan `xml/data_extraction_rules.xml`: aturan backup bawaan template.
- `drawable/ic_google.xml`, `drawable/ic_notification.xml`, `drawable/ic_launcher_background.xml`: ikon berbentuk vektor.
- `drawable-nodpi/`: ikon kategori (`ic_cat_*`), logo bank dan dompet digital (`ic_asset_*`, sebagian punya versi `_dark`), latar layar, dan gambar lain.
- `mipmap-*/`: ikon aplikasi.
- `font/`: lima ketebalan huruf Plus Jakarta Sans.

---

## 14. Konfigurasi proyek

- **`settings.gradle.kts`**: nama proyek, sumber library, dan daftar modul. Hanya ada satu modul, `:app`.
- **`build.gradle.kts`** (di folder utama): daftar plugin untuk seluruh proyek.
- **`app/build.gradle.kts`**: pengaturan aplikasi: minSdk 26, targetSdk 37, plugin, dan semua library. Token App Check dibaca dari `local.properties`.
- **`gradle/libs.versions.toml`**: katalog versi library, supaya nomor versi ditulis di satu tempat.
- **`gradle.properties`**: memori dan opsi Gradle.
- **`gradle/gradle-daemon-jvm.properties`**: versi Java untuk menjalankan Gradle.
- **`gradlew`**, **`gradlew.bat`**, **`gradle/wrapper/gradle-wrapper.jar`**, **`gradle/wrapper/gradle-wrapper.properties`**: Gradle Wrapper, supaya semua anggota tim memakai versi Gradle yang sama tanpa memasangnya sendiri.
- **`app/schemas/.../1.json`**, **`2.json`**, **`3.json`**: catatan struktur database tiap versi, dibuat otomatis oleh Room dan dipakai untuk menguji migrasi.
- **`app/src/main/keepRules/rules.keep`**: aturan untuk pengecil kode (R8), masih template kosong.
- **`.gitignore`** dan **`app/.gitignore`**: file yang tidak boleh masuk git, termasuk `google-services.json` dan `local.properties`.
- **`.idea/`**: pengaturan Android Studio, bukan bagian aplikasi.
- **`AGENTS.md`** dan **`CLAUDE.md`**: aturan kerja proyek untuk tim dan alat bantu coding.
- **`scripts/shot.sh`**: skrip untuk membuka layar tertentu di emulator lalu mengambil screenshot.

---

## 15. Test di komputer (unit test)

Ada di `app/src/test/`. Berjalan di komputer tanpa emulator, jadi cepat. Jumlahnya 466 test.

### Domain

| File | Yang diuji |
| --- | --- |
| `BudgetCalculatorTest.kt` | Jatah harian, persen terpakai, batas status. **Test utama di lembar kerja** |
| `BudgetPeriodTest.kt` | Awal, akhir, dan sisa hari untuk mingguan, bulanan, tahunan, termasuk tahun kabisat |
| `BudgetAlertLevelTest.kt` | Level peringatan 80 dan 100 |
| `BudgetMatcherTest.kt` | Pencarian nama bajet di ucapan |
| `ReportCalculatorTest.kt` | Pengelompokan dan rentang tanggal laporan |
| `DueDateTest.kt` | Jatuh tempo tanggal 31 dan tahun kabisat |
| `CategoryTest.kt` | Jumlah, urutan, dan validasi nama kategori |
| `CategoryOrderTest.kt` | Mengurutkan kategori |
| `CurrencyFormatTest.kt` | Format Rupiah dan persen |
| `IndoDateTest.kt` | Format tanggal |
| `KeypadExpressionTest.kt` | Hitungan keypad |
| `StreakCalculatorTest.kt` | Aturan streak dan toleransi |
| `ReminderTimeTest.kt` | Jadwal jam 19 |
| `DeviceClockTest.kt` | Perubahan zona waktu |

### AI

| File | Yang diuji |
| --- | --- |
| `AmountTextTest.kt` | Membaca "800rb", "1 juta", dan sejenisnya |
| `CategoryKeywordsTest.kt` | Tebakan kategori |
| `SourceMatcherTest.kt` | Mencari dan menyamarkan nama aset |
| `OfflineTransactionParserTest.kt` | Membaca kalimat tanpa internet |
| `SmartTransactionParserTest.kt` | Pindah ke offline saat Gemini gagal, lambat, atau kuota habis |
| `GeminiMappingTest.kt` | Mengubah JSON jadi data, termasuk JSON yang rusak. Tidak memanggil Gemini sungguhan |
| `FinanceAnswerTest.kt` | Isi prompt dan pembersihan jawaban |
| `NameMaskTest.kt` | Penyamaran nama aset |
| `OfflineFinanceAssistantTest.kt` | Jawaban berbasis aturan |
| `PurchaseParserTest.kt` | Membaca rencana membeli |
| `PurchaseSimulatorTest.kt` | Simulasi dan keputusan |

### Data

| File | Yang diuji |
| --- | --- |
| `ConvertersTest.kt` | Tanggal, enum, dan desimal bolak-balik tanpa berubah |
| `UserPreferencesRepositoryTest.kt` | Kuota harian dan pengaturan |
| `StreakBadgesTest.kt` | Penyimpanan badge |
| `FinanceSummaryBuilderTest.kt` | Aset tertutup tidak bocor ke ringkasan |
| `SignInErrorTest.kt` | Pesan error login |

### UI

Test berakhiran `ReducerTest` atau `UiStateTest` menguji perubahan state. Test berakhiran `ViewModelTest` menguji ViewModel dengan repository palsu.

| Layar | File |
| --- | --- |
| Aktivitas | `ActivityReducerTest.kt`, `ActivityViewModelTest.kt`, `ReportChartDataTest.kt` |
| Aset | `AddAssetReducerTest.kt`, `AddAssetViewModelTest.kt`, `AssetDetailReducerTest.kt`, `AssetViewModelTest.kt` |
| Tanya RupiKu | `AssistantReducerTest.kt`, `AssistantViewModelTest.kt` |
| Bajet | `BudgetUiStateTest.kt`, `BudgetViewModelTest.kt`, `BudgetFormReducerTest.kt`, `BudgetFormViewModelTest.kt`, `BudgetDetailReducerTest.kt`, `BudgetDetailViewModelTest.kt` |
| Kategori | `CategoryReducerTest.kt`, `CategoryViewModelTest.kt` |
| Beranda | `HomeUiStateTest.kt`, `HomeViewModelTest.kt` |
| Login | `LoginReducerTest.kt`, `AuthViewModelTest.kt` |
| Lainnya | `MoreReducerTest.kt`, `MoreViewModelTest.kt` |
| Langganan | `SubscriptionReducerTest.kt`, `SubscriptionViewModelTest.kt` |
| Transaksi | `TransactionFormReducerTest.kt`, `TransactionViewModelTest.kt`, `SmartDraftTest.kt` |
| Bersama | `ViewModelSupportTest.kt`, `DonutChartTest.kt`, `FundSourcesTest.kt`, `MappersTest.kt`, `ReportsTest.kt` |

File pembantu, bukan test:

- **`Fakes.kt`**: repository palsu yang menyimpan data di memori. Bisa dibuat karena ViewModel bergantung pada interface.
- **`MainDispatcherRule.kt`**: mengganti main thread Android, karena di komputer thread itu tidak ada.
- **`BudgetTestData.kt`**: data bajet contoh.

---

## 16. Test di HP atau emulator (instrumented test)

Ada di `app/src/androidTest/`. Butuh emulator karena memakai SQLite, file, dan WorkManager asli.

| File | Yang diuji |
| --- | --- |
| `RupiKuDatabaseTest.kt` | Tabel, relasi, dan query |
| `MigrationTest.kt` | Data lama tetap ada setelah versi database naik |
| `BalanceLedgerTest.kt` | Saldo berubah dengan benar dan batal kalau kurang |
| `ReceiptStoreTest.kt` | Simpan dan hapus foto struk |
| `RoomAssetRepositoryTest.kt` | Aset dan kantong |
| `RoomTransactionRepositoryTest.kt` | Tambah, ubah, hapus transaksi beserta saldonya |
| `RoomBudgetRepositoryTest.kt` | Pemakaian dan reset bajet |
| `RoomSubscriptionRepositoryTest.kt` | Bayar tagihan |
| `RoomChatRepositoryTest.kt` | Kuota, izin aset, dan simulasi chat |
| `CategoryRepositoryTest.kt` | Kategori kustom |
| `UserDataRepositoryTest.kt` | Ekspor dan hapus semua data |
| `ReceiptImageTest.kt` | Pengecilan dan rotasi foto struk |
| `BudgetAlertTest.kt` | Peringatan bajet hanya sekali per level |
| `DailyReminderTest.kt` | Kapan pengingat dikirim |
| `RunCheckTest.kt` | Coba ulang saat pekerjaan latar gagal |
| `TestDataSeeder.kt` | Bukan test: mengisi aplikasi dengan data uji lewat repository asli |
| `TestDataSeederTest.kt` | Memastikan data uji valid, sekaligus cara menjalankan pengisiannya |

---

## 17. Hal yang rawan ditanya

Bagian ini berisi hal yang mungkin terlihat janggal saat kode dibuka. Lebih baik tahu duluan.

**1. Teks "3 hari sebelum jatuh tempo" tidak sama dengan kodenya.**
Lembar kerja dan layar Langganan menyebut tagihan muncul di Beranda 3 hari sebelum jatuh tempo. Di kode, `HomeUiState.unpaidBills` memakai `isUnpaid`, yaitu **semua tagihan yang jatuh tempo bulan ini atau sudah lewat**. Fungsi 3 hari memang ada (`isDueSoon` di `UiModels.kt`), tetapi tidak dipanggil. Jawab sesuai kode, atau samakan dulu sebelum ujian.

**2. Jumlah route: 14, bukan 13.**
Kode dan lembar kerja menyebut 14. `AGENTS.md` dan dokumen spec masih menulis 13 karena belum memasukkan `streak_detail`.

**3. Layar awal tidak selalu Login.**
Lembar kerja menandai `login` sebagai start destination. Di kode, layar awalnya `home` kalau pengguna sudah login atau memilih mode tanpa akun.

**4. `OfflineFinanceAssistant` tidak dipakai di aplikasi.**
Tanya RupiKu wajib online. Class ini implementasi kedua dari `FinanceAssistant` dan hanya dipakai di unit test. Contoh interface yang semua implementasinya benar-benar berjalan adalah `TransactionDraftParser`.

**5. Ada sisa desain lama di bajet.**
Dulu bajet terikat sumber dana dan bisa berupa persentase saldo. Sisanya: kolom sumber dana, `repeat`, dan `finished` di `BudgetEntity`, serta `LimitType.VALUE` dan `parseValue`. Migrasi 2 ke 3 mengosongkan isinya, tetapi kolomnya belum dihapus. Menghapusnya butuh migrasi database lagi.

**6. Ada kode lain yang belum terpakai.**
Beberapa query (`observeActive`, `getExpenseSumByCategory`, `observeExpenseSumByCategory`, `countByDate`), `setStreak`, dan laporan mingguan (`ReportRange.WEEKLY`) ada di kode, tetapi tidak dipanggil dari layar mana pun. Pilihan mingguan memang dihapus dari tampilan saat redesign, karena laporan sekarang khusus bulanan.

**7. Suara dan struk dikirim ke Gemini apa adanya.**
Penyamaran nama (`NameMask`) hanya berlaku untuk Tanya RupiKu. Untuk input pintar, yang dikirim adalah teks ucapan dan foto struk. Jadi kalau pengguna mengucapkan "pakai GoPay", kata itu ikut terkirim. Data yang tersimpan, seperti saldo dan daftar aset, tidak ikut.

**8. Ada tiga `!!` di kode.**
Di `BalanceLedger.kt`, `RoomChatRepository.kt`, dan `SourceMatcher.kt`. Ketiganya aman karena nilainya sudah dipastikan tidak null sebelumnya, misalnya lewat `filter { it.source.pocketId != null }`.

**9. Tidak ada Retrofit.**
Aplikasi tidak punya server sendiri. Gemini dan login dipanggil lewat SDK Firebase.

**10. Tidak memakai `Scaffold`.**
Navigasi bawah melayang di atas konten dan tombol **+** berubah jadi layar baru, jadi susunannya memakai `Box`.

**11. Tanggal baru berganti saat aplikasi dibuka lagi.**
Kalau aplikasi dibiarkan terbuka melewati tengah malam, `today` baru berubah setelah aplikasi dibuka ulang. Ini penyederhanaan yang disengaja dan ditulis di komentar kode.

**12. Build release belum lengkap.**
App Check untuk release masih kosong. Untuk demo, pakai APK debug.

---

## 18. Latihan tanya jawab

**Kenapa uang memakai `Long`, bukan `Double`?**
`Double` bisa meleset saat menghitung pecahan. Rupiah tidak butuh sen, jadi bilangan bulat lebih aman.

**Di mana contoh inheritance?**
`BudgetPeriod` dengan tiga turunannya. Rumus sisa hari sama untuk semua, jadi ditaruh di induk. Yang berbeda hanya awal dan akhir periode.

**Di mana contoh polimorfisme?**
`budget.period.toPeriod().end(today)`. Pemanggilnya tidak tahu periodenya mingguan atau tahunan, tetapi hasilnya benar.

**Di mana contoh enkapsulasi?**
`_uiState` dibuat private di setiap ViewModel. Dari luar hanya bisa dibaca lewat `uiState`.

**Kenapa repository memakai interface?**
Supaya ViewModel tidak tergantung pada Room. Saat test, repository asli diganti yang palsu dari `Fakes.kt`.

**Apa bedanya Room dan DataStore di sini?**
Room untuk data yang banyak dan saling berhubungan, seperti transaksi. DataStore untuk nilai kecil yang berdiri sendiri, seperti tema.

**Bagaimana memastikan saldo tidak minus?**
Dua lapis. Di layar, tombol Simpan mati kalau saldo kurang (`canSave`). Di database, `BalanceLedger.requireValid` membatalkan semua perubahan kalau hasilnya minus.

**Apa yang terjadi kalau transaksi diubah?**
Efek yang lama dibalik dulu, lalu efek yang baru dipasang, semuanya di satu transaksi database.

**Kenapa bajet yang sudah direset tidak kehilangan riwayat?**
Pemakaian bajet tidak disimpan sebagai angka. Setiap kali dihitung dari transaksi di periode berjalan. Reset hanya menggeser tanggal periodenya, transaksinya tetap ada.

**Kalau Gemini mati, apa yang terjadi?**
Input suara pindah ke parser offline. Struk tetap terlampir, tetapi isinya diketik manual. Tanya RupiKu menampilkan pesan gagal dan pertanyaannya tidak hilang.

**Apakah AI yang menghitung uang pengguna?**
Untuk konsultasi membeli, tidak. `PurchaseSimulator` yang menghitung, Gemini hanya menyusun penjelasannya. Gemini juga tidak bisa mengubah keputusan jadi lebih longgar dari hitungan.

**Bagaimana mencegah data tersimpan dua kali?**
`launchSave` memasang status LOADING sebelum proses dimulai. Ketukan berikutnya diabaikan selama status itu aktif.

**Apa bedanya `remember` dan `rememberSaveable`?**
`remember` hilang saat layar diputar, `rememberSaveable` tetap ada. Contohnya pilihan sembunyikan saldo di Beranda.

**Kenapa memakai `LazyColumn` untuk riwayat?**
Hanya baris yang terlihat yang digambar, jadi tetap ringan walau transaksinya ratusan.

**Kenapa tidak memakai Hilt?**
Objeknya masih sedikit, jadi satu `AppContainer` sudah cukup dan lebih mudah diikuti. Kalau aplikasinya membesar, Hilt layak dipertimbangkan.

**Bagaimana kalau ditanya baris yang tidak kamu ingat?**
Lihat nama filenya dulu. Akhiran `UiState`, `ViewModel`, `Route`, atau `Screen` sudah memberi tahu tugasnya. Setelah itu jelaskan inputnya apa, diproses bagaimana, dan hasilnya dikirim ke mana.
