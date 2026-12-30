# Keputusan Desain RupiKu

Keputusan tim Nucleus. Poin 2–5, 8, dan 9 sudah masuk ke PRD v2.8. Poin 1 (penempatan layar), 6 (penyimpanan), 7 (package), dan 10 (komponen bersama) dirangkum di Part 3 PRD v2.8; rinciannya tetap di sini. Jika bertentangan dengan PRD, dokumen ini yang berlaku.

Tanggal: 14 Desember 2026

## 1. Route dan layar

Daftar route PAB tidak diubah. Layar yang belum punya route ditempatkan sebagai berikut:

| Fitur | Ditempatkan di |
| ----- | ----- |
| App Intro & pengecekan sesi awal | Wrapper `AppIntroScreen` (3 detik) di `RupiKuNavHost`, bukan route ke-14 (daftar tetap 13 route). Mengecek status sesi login (`SampleSessionStore` di Fase 1 → `FirebaseAuth` + `UserPreferencesRepository` DataStore di Fase 3/4): jika sudah login atau memakai mode tanpa akun (§13) langsung ke `home`, selain itu ke `login` |
| Laporan mingguan/bulanan (FR-019) | Tampilan Laporan di `activity?tab={tab}`, dibuka dari ikon Laporan di panel putih Aktivitas atau tautan `Lihat detail` Beranda (tanpa badge streak). Memiliki dua circle chart interaktif (`Pengeluaran` per kategori & `Pemasukan` per aset tujuan) yang dipisahkan subhalaman via geser horizontal & indikator dot-pill morph + panah `‹ ›`; keterangan tren diposisikan di tengah (hijau = naik, merah = turun). Mengetuk irisan/ikon di donut menampilkan detail transaksi **baca-saja (read-only)** dari riwayat Aktivitas — tidak membuka halaman Ubah transaksi (`ReportCalculator` & `ActivityViewModel` di Fase 3/4 ikut menghitung ringkasan pemasukan per aset) |
| Streak mencatat (FR-023, FR-036) | Header halaman `more` (**Glass Streak Strip** apresiasi di bawah profil akun, **tanpa progress bar**). Dihitung dari timestamp pencatatan sebenarnya (`transactions.recorded_at`, bukan `date`): mulai menyala di **hari ke-2 berturut-turut** dengan angka mulai dari **`1`**, hanya tampil ketika menyala (`days >= 1`), memiliki **toleransi 1 hari** (jika terlewat 1 hari penuh, mencatat di hari berikutnya otomatis melanjutkan streak), dan memicu notifikasi pengingat pukul **19.00** saat streak menyala agar tidak padam. Di Fase 4, **`MoreViewModel`** (bukan `ActivityViewModel`) mengobservasi streak |
| Persetujuan Ketentuan Layanan (usia 18+) dan Kebijakan Privasi (FR-002) | Pemberitahuan "Dengan melanjutkan…" di `login` dengan dua tautan pop-up bottom sheet (`StepBottomSheet`); tanpa checkbox dan tanpa langkah kedua (diputuskan 15 Des 2026) |
| Pindah dana (FR-005) | Jenis ketiga di `transaction_form`, setelah Pengeluaran dan Pemasukan |
| Pengaturan notifikasi (FR-020) & konfirmasi Keluar (FR-022) | `more`; tombol **Keluar** membuka pop-up konfirmasi bottom sheet (`LogoutConfirmSheet`) terlebih dahulu sebelum memanggil `signOut()` (`MoreEvent.LogoutConfirmed`) |

## 2. Bajet dan sumber dana

- **Bajet tidak terikat sumber dana** (diputuskan 30 Des 2026, menggantikan sumber dana opsional dan batas Value). Batasnya selalu Rupiah, dan pengeluaran dari aset atau kantong mana pun boleh memakainya.
- **Bajet selalu berulang** (diputuskan 30 Des 2026). Pemakaiannya di-reset setiap periode baru sesuai pilihan pengguna: Mingguan, Bulanan, atau Tahunan. Tidak ada bajet yang selesai; bajet hanya hilang jika pengguna menghapusnya.
  - Data lama disesuaikan oleh migrasi database 2 ke 3: sumber dana dilepas, batas Value dibekukan menjadi Rupiah sebesar batas periode berjalan, dan bajet yang sudah selesai aktif lagi.
- **Beberapa bajet aktif per kategori:** satu kategori boleh memiliki lebih dari satu bajet aktif. Setiap bajet wajib memiliki **nama tersendiri** (contoh: *"Makan harian"*, *"Makan enak"* pada kategori Makanan) agar mudah dibedakan di daftar bajet, detail bajet, dan kartu Jatah hari ini di Beranda.
- Pengguna memilih sumber dana setiap kali mencatat pengeluaran. Pemasukan selalu meminta kantong tujuan.
- **Satu pengeluaran memotong paling banyak satu bajet** (diputuskan 26 Des 2026, menggantikan aturan bahwa semua bajet sekategori ikut terpotong). Bajetnya dipilih sebelum nominal saat mencatat manual (§9), bisa diganti di halaman konfirmasi, dan disimpan di transaksi.
  - Untuk suara dan struk: jika hanya satu bajet aktif di kategori itu, bajet itu terpilih otomatis. Dua atau lebih: pengguna wajib memilih salah satu atau **Tanpa bajet** sebelum menyimpan.
  - Suara dan struk mencocokkan nama bajet yang disebut (mis. "Gocar"). Pencocokan berjalan di HP; nama bajet tidak dikirim ke Gemini.
  - Transaksi lama di kategori dengan beberapa bajet tidak bisa ditebak, jadi bajetnya "-" sampai diisi pengguna. Bajet baru mengambil pengeluaran kategorinya yang belum berbajet hanya jika ia satu-satunya bajet aktif di sana.
- Pemakaian bajet menghitung pengeluaran yang memakai bajet itu dalam periodenya, dari kantong mana pun. Notifikasi bajet (80%/100%) dilacak per **`budget.id` + `start_date`** dengan menyebut nama bajetnya.

## 3. Ubah atau hapus transaksi

Ubah atau hapus transaksi (termasuk pindah dana) yang membuat saldo kantong mana pun menjadi minus akan ditolak, dan sistem menampilkan pesan yang menjelaskan alasannya.

## 4. Aset, kantong opsional, dan pindah dana

Menggantikan aturan sebelumnya bahwa nominal aset dihitung dari kantong.

- Aset menyimpan saldonya sendiri. Kantong bersifat **opsional**, jadi aset boleh tidak punya kantong sama sekali.
- Jumlah saldo semua kantong tidak boleh melebihi saldo aset. Sisanya berstatus **Tak dialokasikan**. Contoh: BCA Rp5.000.000 dengan kantong Utama Rp500.000, maka Rp4.500.000 Tak dialokasikan.
- Pengeluaran, pemasukan, dan pindah dana memakai sebuah kantong atau bagian Tak dialokasikan dari sebuah aset. Keduanya tidak boleh minus.
- Atur kantong mengubah pembagian di dalam satu aset tanpa mencatat transaksi. Menghapus kantong mengembalikan saldonya ke Tak dialokasikan.
- **Ubah aset** (diputuskan 22 Des 2026): ikon pensil di Detail aset membuka pop-up untuk mengubah saldo total aset, mengubah kantong, dan menghapus aset. Hapus aset selalu meminta konfirmasi.
- **Hapus aset** (diputuskan 26 Des 2026): tombol di bagian bawah Detail aset. Peringatannya menyebut jumlah transaksi dan tagihan yang ikut terhapus, dan tindakannya permanen.
  - Ikut terhapus: kantong, semua transaksi aset itu beserta foto struk dan barangnya, pindah dana dari atau ke aset itu, dan tagihan langganannya. Saldo aset lain tidak berubah.
  - Bajet tidak ikut terhapus. Izin Tanya RupiKu untuk aset itu ikut dicabut.
- **Saldo awal bukan pemasukan** (diputuskan 26 Des 2026). Saldo aset baru boleh dikosongkan, artinya Rp0.
- Pindah dana boleh antar aset, misalnya dari BCA Utama ke GoPay Utama. Pindah dana tetap tidak dihitung sebagai pengeluaran atau pemasukan.

## 5. Langganan sebagai tagihan

Menggantikan aturan `paidMonth` sebelumnya.

- Input langganan: nama, total tagihan, periode tagihan (Bulanan atau Tahunan), jatuh tempo, kategori, dan sumber dana pembayaran (kantong). Nama dipakai sebagai headline tagihan.
- Status disimpan sebagai `nextDueDate` (format `yyyy-MM-dd`). Membayar tagihan mencatat pengeluaran dengan kategori langganan itu dari sumber dananya, lalu memajukan `nextDueDate` satu bulan atau satu tahun. Jatuh tempo tanggal 29–31 bergeser ke tanggal terakhir pada bulan yang lebih pendek.
- **Beranda** memakai collapsing header (saat panel putih di-scroll ke bawah: kartu Jatah hari ini menyusut & memudar, Total aset mengecil rapi di sebelah avatar) dengan kartu kaca Jatah hari ini ringkas (1 bajet harian per slide + dot-pill morph + badge ringkas jumlah peringatan) serta panel putih `LazyColumn` ber-stagger 50ms yang menyatukan 3 section vertikal tanpa tab switcher: (1) **Aset** (deck kartu rapat 44dp dengan transisi geser/panah berurutan yang selalu memindahkan kartu depan ke paling belakang, dilengkapi indikator dot-pill morph & panah `‹ ›`), (2) **Tagihan** (maksimal **3 tagihan terdekat** jatuh tempo bulan ini atau lewat jatuh tempo beserta aksi Bayar dan tombol `Lihat detail (+N lainnya)` ke halaman Langganan; selalu terbuka dan menampilkan `"Tidak ada tagihan dalam waktu dekat"` jika kosong), dan (3) **Ringkasan Keuangan** (circle chart Pengeluaran, Pemasukan, dan Arus kas dengan navigasi geser/dot-pill morph + panah `‹ ›`, nominal default tersembunyi, persentase saat irisan ditekan, serta tautan `Lihat detail` ke Laporan). Aktivitas tidak lagi menampilkan kartu tagihan.
- Implikasi ViewModel: `HomeViewModel` memuat tagihan dari `SubscriptionRepository` dan menjalankan pembayaran tagihan lewat `BalanceLedger`; `ActivityViewModel` tidak lagi bergantung pada `SubscriptionRepository`.
- Daftar semua langganan dan form tambah langganan tetap di `subscription`, yang dibuka dari Beranda (`Kelola langganan`) atau Lainnya.
- Status dihitung saat layar dibuka, jadi tidak perlu worker. WorkManager hanya dipakai untuk notifikasi bajet (FR-032) dan pengingat mencatat (FR-033).

## 6. Penyimpanan per repository

| Data | Tempat |
| ----- | ----- |
| Kategori (FR-012) | 22 kategori bawaan di kode ditambah kategori kustom pengguna (§8); transaksi, bajet, dan langganan menyimpan kunci kategorinya (`custom_<id>` untuk kategori kustom) |
| Kuota chat harian (FR-018) | `UserPreferencesRepository` (DataStore) |
| Kuota input pintar harian (suara/scan struk, FR-038/FR-039) | `UserPreferencesRepository` (DataStore) |
| Streak mencatat (FR-036) | `UserPreferencesRepository` (DataStore) — dibaca `MoreViewModel` untuk Glass Streak Strip di `more` |
| Status sesi login / pernah masuk | `FirebaseAuth.currentUser` (Firebase menyimpan sesinya sendiri di HP, tanpa salinan di DataStore) — dibaca saat startup untuk routing `AppIntroScreen` → `home` vs `login` |
| Aset yang boleh dibaca Tanya RupiKu (FR-034, §11) | `UserPreferencesRepository` (DataStore), kunci `chat_asset_ids` |
| Riwayat chat | Room, tabel `CHAT_MESSAGES` di ERD, lewat repository chat, supaya ikut diekspor (FR-021) |
| Backup (FR-024, setelah V1) | Belum dinyalakan. Nanti database dicadangkan ke Firebase per akun Google pengguna, bukan ke Google Drive; backup otomatis Android dimatikan (diputuskan 22 Des 2026) |

## 7. Package

Nama package: `com.nucleus.rupiku`.

## 8. Kategori bawaan dan kategori kustom

Kategori bawaan **tetap** dan tidak bisa diubah atau dihapus pengguna:

- **Pengeluaran (17)**, diurutkan dari yang paling sering dipakai sehari-hari dengan **Lainnya** selalu terakhir:
  Makanan, Minuman, Transportasi, Transfer, Belanja, Pulsa & Internet, Kebutuhan Pribadi, Hiburan, Langganan, Listrik, Air, Kesehatan, Pendidikan, Sewa, Keluarga, Hadiah, Lainnya.
- **Pemasukan (6)**:
  Gaji, Transfer, Investasi, Bunga, Cashback, Pemasukan Lainnya.

- Kategori **Transfer** dipakai bersama untuk mencatat pengeluaran maupun pemasukan yang dilakukan lewat transfer (berbeda dengan jenis **Pindah dana** yang hanya memindahkan saldo antar kantong milik sendiri).
- **Kategori kustom** (diputuskan 21 Des 2026): pengguna bisa menambah kategori sendiri dari kartu **+ Baru** di grid `Catat transaksi` (tab Pengeluaran maupun Pemasukan). Alurnya: ketuk **+ Baru** → pop-up **Kategori baru** (`StepBottomSheet`) berisi nama kategori lalu pilih gambar → **Lanjut** langsung membuka pop-up nominal seperti biasa, dengan kategori baru sudah terpilih.
  - Nama wajib diisi, maksimal 20 karakter, dan tidak boleh sama dengan kategori lain, bawaan maupun kustom, dari jenis mana pun (tanpa membedakan huruf besar/kecil, spasi tepi diabaikan).
  - Gambar dipilih dari ikon ke-22 kategori bawaan (folder `icon/kategori`); tidak ada unggah gambar.
  - Kategori kustom hanya berlaku untuk jenis tempat ia dibuat (pengeluaran atau pemasukan) dan tampil **sebelum** Lainnya / Pemasukan Lainnya di semua pilihan kategori jenis itu: Catat transaksi, bajet, langganan, filter riwayat, dan halaman Kategori.
  - Kartu **+ Baru** hanya ada di Catat transaksi, termasuk halaman konfirmasinya. Di **Bajet baru** sudah dihapus (26 Des 2026), karena setiap bajet punya nama sendiri.
  - Kategori kustom belum bisa diubah atau dihapus.
  - Penyimpanan: Fase 1 di memori (`SampleCategoryStore`); mulai Fase 2 di tabel Room `custom_categories` (spec §4.1).
- Route `category` (Lainnya › Kategori) berisi **satu grid gabungan** semua kategori pengeluaran dan pemasukan (bawaan dan kustom, Transfer sekali saja) dengan nominal bulan ini di setiap kartu, tanpa tombol tambah, ubah, atau hapus (diputuskan 21 Des 2026):
  - Pengguna **menahan lalu menggeser** kartu untuk mengatur urutan. Urutan langsung tersimpan (tanpa tombol Simpan) dan dipakai oleh semua pilihan kategori: Catat transaksi (pengeluaran dan pemasukan memakai urutan yang sama), bajet, langganan, dan filter riwayat.
  - **Lainnya** dan **Pemasukan Lainnya** terkunci di posisi terakhir dan tidak bisa digeser. Kategori kustom baru muncul setelah kategori yang sudah diurutkan, sebelum Lainnya.
  - Tombol **Kembalikan urutan awal** mengembalikan urutan bawaan setiap grid.
  - Pembaca layar mendapat aksi "Pindah ke kiri/kanan" sebagai pengganti geser.
  - Penyimpanan: Fase 1 di memori (`SampleCategoryStore.order`); mulai Fase 2 di DataStore (`UserPreferencesRepository`, kunci `category_order`).
- Pilihan kategori ditampilkan sebagai kartu persegi dalam grid **4 kolom** (ikon 3D 36), dengan Lainnya / Pemasukan Lainnya di posisi terakhir dan kartu **+ Baru** (garis putus-putus) setelahnya di `Catat transaksi`. Grid bisa di-scroll bersama halamannya.

## 9. Alur catat pengeluaran dan pemasukan

- **Halaman konfirmasi wajib** (diputuskan 26 Des 2026, menggantikan kartu Review Draft): catat manual, foto struk, dan suara, untuk pengeluaran, pemasukan, maupun pindah dana, selalu menampilkan halaman **Konfirmasi transaksi** sebelum disimpan. Halaman ini memakai tampilan Ubah transaksi di route `transaction_form` yang sama, jadi route tetap 13. Tampilannya boleh diganti nanti.
  - Isinya: nominal, nama produk, kategori, bajet ("-" jika tidak ada), sumber dana, tanggal, dan catatan opsional. Transaksi dengan struk juga menampilkan foto dan daftar barangnya.
  - Data yang tidak terbaca dikosongkan untuk diisi pengguna, kecuali tanggal yang memakai hari ini. Jika foto atau suara diulang, isian dari draf lama dibuang, sedangkan yang diubah pengguna tetap ada.
  - Satu struk menjadi satu transaksi. Nama, jumlah, dan harga satuan setiap barang bisa diubah, ditambah, atau dihapus, lalu ikut tersimpan. Nominal transaksi tidak ikut berubah; selisihnya hanya diberitahukan.
  - Suara atau struk yang tidak menyebut sumber dana memakai kantong **Utama**, lalu aset pertama. Pindah dana tetap dipilih pengguna.
  - **Batal** di halaman konfirmasi dan **X** di pop-up membuang semua isian, termasuk foto yang belum tersimpan.
  - Nama produk disimpan di kolom catatan, digabung dengan keterangan ("Kopi susu · Untuk rapat").
  - Jenis transaksi ditentukan di awal (tab, atau hasil baca suara/struk) dan tidak bisa diganti di halaman konfirmasi maupun Ubah transaksi (28 Des 2026). Jika salah, batalkan atau hapus lalu catat ulang.
  - Kategori dikenali tanpa perlu ada bajet. Bajet tidak wajib.
- **Belum punya aset** (diputuskan 28 Des 2026, menggantikan aturan 26 Des bahwa hanya pemasukan yang tersedia): ketiga jenis, kamera, dan mikrofon tetap tampil, tetapi memulai pencatatan apa pun membuka pop-up **Belum ada aset** dengan tombol **Tambah aset** (saldo bawaan Rp0). Setelah aset disimpan, pengguna kembali ke Catat transaksi dan memulai pencatatannya lagi.
- Pengeluaran dicatat bertahap: (1) pilih kategori dari daftar semua 17 kategori pengeluaran (terurut dari yang paling sering digunakan) ditambah kategori kustom, atau buat kategori baru lewat **+ Baru** (§8), (2) pop-up nominal, tanggal, dan keterangan (opsional), (3) pop-up pilih sumber dana, lalu halaman konfirmasi. Jika kategori itu punya bajet aktif, satu atau lebih, pop-up **Pilih bajet** (termasuk **Tanpa bajet**) muncul sebelum nominal (28 Des 2026).
- Layar `transaction_form` disajikan sebagai **halaman penuh** (`HeaderSheetLayout`) — bukan modal sheet — agar langkah berikutnya (pop-up keypad nominal, pilih sumber dana, mode suara, dan mode kamera/galeri) tampil sebagai satu pop-up tunggal tanpa menumpuk pop-up di atas pop-up.
- Di header kanan halaman `Catat transaksi` (mode tambah baru, bukan ubah), tersedia ikon **Mikrofon** (catat via suara) dan **Kamera** (foto struk / pilih gambar dari galeri). Tombol tutup **X** pada `StepBottomSheet` berwarna **merah cancel** (`Error` `#B3261E` di lingkaran `ErrorTint` `#FCEDEC`) agar jelas dibedakan dari tombol aksi lainnya.
  - **Mode Voice (Suara):** memakai Android `SpeechRecognizer` (`id-ID`, izin `RECORD_AUDIO`) untuk transkripsi langsung, lalu `TransactionDraftParser` (Gemini `responseSchema` JSON dengan fallback offline `OfflineTransactionParser`) mengisi draf transaksi (jenis, kategori, nominal, catatan, tanggal, dan rekomendasi kantong). Draf dibuka di halaman konfirmasi.
  - **Mode Kamera / Galeri (Scan Struk):** menawarkan dua aksi cepat — **Ambil foto struk** (`TakePicture`, izin `CAMERA`) dan **Pilih gambar dari galeri** (`PickVisualMedia` tanpa izin tambahan). Foto disimpan lokal di `filesDir/receipts` (`receipt_uri` otomatis terlampir), lalu dipindai oleh `GeminiTransactionParser` (multimodal) untuk mengisi draf nominal, kategori, catatan/merchant, dan tanggal. Jika offline atau AI gagal, foto tetap terlampir dan pengguna dapat mengisi manual.
  - Tabel `transactions` menyimpan kolom `input_source` (`MANUAL` / `VOICE` / `RECEIPT`, default `MANUAL`) untuk mencatat sumber input, serta **`recorded_at`** (`Long` epoch millis saat sistem menyimpan transaksi, terpisah dari `date`) sebagai sumber kebenaran perhitungan streak mencatat (`StreakCalculator`).
- Nominal diisi dengan keypad kalkulator di dalam aplikasi (angka, 000, +, −, hapus). Catatan memakai keyboard Android bawaan. Tombol kamera di pop-up nominal juga tetap tersedia untuk melampirkan/mengganti foto struk (FR-009).
- Pop-up sumber dana tidak lagi memilih otomatis dari bajet (30 Des 2026, mengubah FR-006). Kantong yang saldonya tidak cukup tidak bisa dipilih, dan tersedia tombol Pindah dana dulu (FR-008).
- Pemasukan mengikuti alur bertahap yang sama seperti pengeluaran (FR-007): (1) pilih kategori dari 6 kategori pemasukan (Gaji, Transfer, Investasi, Bunga, Cashback, Pemasukan Lainnya), (2) pop-up nominal, tanggal, dan keterangan (opsional), (3) pop-up pilih kantong tujuan, lalu halaman konfirmasi.
- Pindah dana memakai tampilan ringkas satu halaman: baris **Dari ⇄ Ke** dengan tombol tukar cepat, kotak nominal, catatan, keypad kalkulator langsung, dan tombol **Lanjut** ke halaman konfirmasi, tempat tombol **Pindahkan** berada.
- Menambah aset memakai 2 langkah: (1) pilih sumber dari parent card Bank (BCA, BRI, Mandiri, BNI, BSI, Lainnya), Dompet digital (GoPay, ShopeePay, DANA, OVO, Lainnya), atau Tunai (kartu tunggal tanpa child card); tinggi parent card mengikuti jumlah baris child card; (2) pop-up nama aset dan saldo dengan keypad kalkulator. Saat Simpan aset ditekan, aset langsung tersimpan (seluruh saldo berstatus Tak dialokasikan) dan aplikasi langsung membuka halaman Detail aset baru (`asset/{newAssetId}`) untuk opsi **Tambah kantong** (bukan pop-up yang bisa dilewati).
- Menambah bajet memakai 2 tahap tanpa pop-up bertumpuk: (1) ketuk **+ Buat bajet** di layar Budget membuka **pop-up** pilih kategori (`StepBottomSheet`), lalu (2) setelah kategori dipilih, langsung berpindah ke **halaman penuh** `budget_form` (`HeaderSheetLayout`) berisi **nama bajet** (wajib diisi agar setiap bajet punya nama tersendiri), batas Rupiah, periode, dan Mode harian.
- Menambah langganan mengikuti pola yang sama seperti `Catat transaksi` (tanpa pop-up bertumpuk): (1) halaman penuh **Langganan baru** (`HeaderSheetLayout`) untuk pilih kategori, (2) pop-up nama tagihan, total tagihan dengan keypad kalkulator, periode, dan jatuh tempo, (3) pop-up sumber dana pembayaran, lalu Simpan langganan.
- Semua route (`transaction_form`, `budget_form`, dll.) memakai `composable(...)` penuh sehingga tidak pernah ada modal sheet menimpa modal sheet lain.

## 10. Komponen bersama untuk implementasi

Alur tambah transaksi, pemasukan, aset, bajet, dan langganan memakai komponen yang sama supaya bisa dibuat sekali di Compose lalu dipakai ulang:

| Komponen | Dipakai di |
| ----- | ----- |
| `CategoryTileGrid`: kartu persegi 4 kolom (ikon 3D 36, label 12, jarak 10), dengan status terpilih, tanda centang opsional, dan kartu **+ Baru** opsional (`onAddNew`) | Pilih kategori transaksi, bajet, langganan; filter riwayat (jenis, kategori, kantong) |
| `AmountKeypadSheet`: kotak nominal + keypad kalkulator (angka, 000, +, −, hapus, satu tombol fungsi: tanggal atau C) | Nominal pengeluaran dan pemasukan, saldo aset, total tagihan langganan |
| `FundSourcePicker`: kantong dikelompokkan per aset, pilihan per kantong termasuk Tak dialokasikan, kantong yang saldonya kurang dinonaktifkan | Sumber dana pengeluaran, kantong tujuan pemasukan, sumber dana langganan |
| `StepBottomSheet`: pop-up modal dari bawah seragam (maks 80% layar, transisi solid Ease-In 360ms masuk / Ease-Out 320ms keluar tanpa fade, header tombol X merah cancel & footer aksi sticky) | **Seluruh** pop-up aplikasi: pilih kategori bajet, filter riwayat, bayar tagihan, pilih tanggal (`RupiKuDatePicker`), mode suara/kamera transaksi, konfirmasi Keluar (`LogoutConfirmSheet`), Hapus semua data, Hapus bajet, info legal, serta langkah 2 dan 3 di atas |
| `PrimaryButton(morphOnClick = true, morphStatus)` (`SaveMorphStatus`): tombol Full Pill dengan animasi morph lingkaran loading → ceklis hijau (`#1B6B40`, terkunci saat tutup) atau lingkaran merah (`#B3261E`) + ikon `×` + getar horizontal lalu morph kembali ke tombol awal bila gagal | Semua tombol aksi simpan akhir (`Simpan pengeluaran/pemasukan`, `Pindahkan`, `Simpan perubahan`, `Simpan bajet`, `Simpan aset`, `Simpan` kantong, `Simpan langganan`, `Bayar`). **Implikasi Fase 4:** hubungkan `SaveMorphStatus` (`IDLE`/`LOADING`/`SUCCESS`/`ERROR`) ke ViewModel agar menunggu operasi tulis Room selesai, mencegah double-submit, dan menampilkan `×` merah + pesan error bila gagal |
| `DataLoadContainer` & `SkeletonErrorMorph` (`DataLoadStatus`): 3 baris Skeleton Shimmer yang bertransisi **morph kontinu** menjadi kartu status gagal (baris atas/bawah menyatu ke tengah, lingkaran abu meluncur jadi ikon `!` merah bergetar + tombol `Coba lagi`) dan morph balik saat retry | Semua layar daftar data saat dihubungkan ke `StateFlow` Room/Repository & operasi async di Fase 4 (`Beranda`, `Aktivitas`, `Budget`, `Langganan`, `Detail Aset`, `Detail Bajet`) |
| `InteractiveDonut` + `DonutChart.kt` (`DonutSlice`, `DonutPalette`, `DonutGeometry`, `groupSmallSlices`): donut interaktif maksimal 5 irisan, irisan kecil digabung menjadi Lainnya | Ringkasan Keuangan di Beranda, Laporan |
| `Modifier.horizontalSwipe`: geser kiri/kanan untuk pindah halaman kartu | Jatah harian, Ringkasan Keuangan, Laporan |

Warna dan ukuran huruf diambil dari `RupiKuColors`, `RupiKuText`, dan `RupiKuTokens`; jangan menulis kode warna atau ukuran huruf langsung di layar. Pengecualian: palet tingkat api streak di `StreakFlameAnimation.kt`.

## 11. Tanya RupiKu

Diputuskan 22 Des 2026; menggantikan aturan chat yang hanya menjawab rencana pembelian.

- **Chat AI bebas dengan topik terbatas.** Gemini menjawab pertanyaan apa pun seputar keuangan pengguna dan aplikasi RupiKu. Topik lain ditolak dengan ramah.
- **Online saja.** Tanpa internet, tombol kirim mati dan muncul pemberitahuan. Tidak ada jawaban cadangan offline; jika Gemini gagal, muncul pop-up singkat **Pesan gagal terkirim** dengan tombol **Coba lagi**, pertanyaan kembali ke kolom ketik, dan kuota tidak berkurang (25 Des 2026).
- **Izin per aset.** Pengguna memilih aset yang boleh dibaca lewat pop-up yang muncul saat pertama membuka Tanya RupiKu, dan bisa mengubahnya lewat ikon perisai di header atau baris **Izin aset Tanya RupiKu** di Lainnya. Pop-up menampilkan jumlah saldo yang dibagikan, toggle **Izinkan semua aset**, dan toggle per aset dengan ikon jenisnya; aset tertutup bertanda "tidak dibaca" (25 Des 2026). Awalnya tidak ada yang terpilih, dan aset baru tertutup sampai dipilih.
  - Izin berlaku untuk **seluruh isi aset**: semua kantong dan bagian Tak dialokasikan ikut dihitung (ditegaskan 30 Des 2026). Simulasi pembelian memakai total semua aset yang diizinkan, kecuali pertanyaannya menyebut aset atau kantong tertentu.
- **Aset tanpa izin** tidak ikut dikirim maupun dihitung: saldo, kantong, transaksi, dan tagihannya. Bajet yang pemakaiannya memuat belanja dari aset itu tidak ditampilkan angkanya. Setelah izin diubah, percakapan lama tidak ikut dikirim lagi.
- **Menanyakan aset tanpa izin** dijawab di dalam chat dengan tombol **Atur izin aset**, bukan pop-up (25 Des 2026).
- **Nama disamarkan.** Nama aset, kantong, dan kategori kustom dikirim sebagai kode (`ASET1`), lalu diganti kembali menjadi nama asli di HP.
- **Rencana pembelian** ("pengen beli sepatu 800rb") tetap memakai simulasi RupiKu. Jika harganya belum disebut, chatbot menanyakannya tanpa mengurangi kuota.

## 12. Notifikasi dan badge

Diputuskan 25 Des 2026 bersama rencana Fase 5.

- **Izin notifikasi** (Android 13+) diminta sekali saat Beranda pertama kali dibuka. Selama HP menolak notifikasi, ketiga toggle di Lainnya tampil mati tanpa mengubah pilihan yang tersimpan. Menyalakan toggle meminta izin lagi; jika tetap ditolak, muncul pesan "Nyalakan notifikasi RupiKu di Pengaturan HP dulu."
- **Peringatan bajet** diperiksa setiap kali pengeluaran tersimpan, termasuk saat membayar tagihan. Tiap level (80% dan di atas 100%) dikirim sekali per bajet per periode.
- **Pengingat streak pukul 19.00**, bukan 20.00 seperti di papan desain. Jadwalnya disetel ulang setiap kali aplikasi dibuka dan setelah pengingat dijalankan, supaya tetap tepat setelah jam atau zona waktu berubah.
- **Badge streak** 3, 7, dan 30 hari tampil satu baris di Detail streak dan tetap dimiliki walau streak putus atau transaksinya dihapus. Badge tersimpan begitu transaksi dicatat. Tidak ada notifikasi badge.
- **Mengetuk notifikasi** membuka aplikasi seperti biasa, tidak ke layar tertentu.

## 13. Mode tanpa akun

Diputuskan 26 Des 2026; mengubah aturan bahwa pengguna harus masuk dengan akun Google.

- Layar login punya tombol **Lanjut tanpa akun**. Semua fitur terbuka, termasuk Tanya RupiKu, scan struk, dan suara. Data hanya tersimpan di HP.
- Tamu tampil sebagai **Tamu** di Lainnya dan bisa **Masuk dengan Google** dari sana. Data yang sudah dicatat tetap ada setelah masuk.
- Pilihan ini disimpan di `UserPreferencesRepository` (DataStore), kunci `guest_mode`. Keluar akun dan Hapus semua data kembali ke Login.
- Sinkronisasi dan backup tidak tersedia bagi siapa pun, dengan atau tanpa akun (FR-024 tetap di luar cakupan).
