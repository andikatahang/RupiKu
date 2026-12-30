# AGENTS.md — RupiKu

Instruksi untuk AI coding agent (Claude, Codex, Gemini, Cursor, dll.) dan anggota tim NUCLEUS yang melanjutkan proyek ini.

## Proyek

RupiKu adalah aplikasi Android pencatat keuangan mahasiswa: aset dibagi per kantong, bajet per kategori dengan jatah harian, tagihan langganan, dan chatbot Tanya RupiKu (Gemini). Tugas besar mata kuliah PAB, tenggat **30 Desember 2026**.

## Baca dulu, sesuai urutan

| # | Dokumen | Lokasi |
| - | ----- | ----- |
| 1 | Keputusan tim | `docs/DECISIONS.md` |
| 2 | PRD v2.19 (Part 3 berisi ringkasan untuk tim) | `docs/PRD.md` |
| 3 | Lembar kerja PAB yang sudah terisi | `docs/PAB Final Project - Nucleus.docx` |
| 4 | Spec implementasi | `docs/superpowers/specs/2026-12-15-rupiku-android-design.md` |
| 5 | Rencana fase yang sedang dikerjakan | `docs/superpowers/plans/` |
| 6 | Papan desain (HTML) | `docs/design/boards/` (papan berakhiran `F`) |

Jika ada yang bertentangan, yang berlaku: **DECISIONS.md > PRD > lembar kerja > spec > rencana**. Jangan memutuskan sendiri; tanyakan ke tim jika semuanya tidak membahasnya.

Aset gambar (`Background.svg`, `Color Palette.png`, folder `icon/`) ada di folder induk `PABFinalProject/`, di luar repo. Di Fase 1 Task 1 ikon disalin ke `res/`.

## Aturan wajib

- **Package** `com.nucleus.rupiku`, minSdk 26, Kotlin + Jetpack Compose + Material 3.
- **Nama class harus sama persis dengan lembar kerja**, karena dinilai: `FinanceAssistant`, `GeminiFinanceAssistant`, `OfflineFinanceAssistant`, `TransactionDraftParser` (+ `GeminiTransactionParser`, `OfflineTransactionParser`, `SmartTransactionParser`), `BudgetPeriod` (+ `WeeklyPeriod`, `MonthlyPeriod`, `YearlyPeriod`), `BudgetCalculator`, `RupiKuNavHost`, `RupiKuDatabase`, `UserPreferencesRepository`, repository `Asset/Transaction/Budget/Subscription/Chat/AuthRepository` dengan implementasi `Room*Repository` dan `FirebaseAuthRepository`, test `BudgetCalculatorTest`. Jika perlu mengganti nama, perbarui lembar kerja juga.
- **13 route** persis seperti tabel route di spec bagian 6.3. Langkah 2 dan 3 setiap alur adalah bottom sheet di route yang sama, bukan route baru.
- **Kategori** (DECISIONS §8): data class `Category` dengan 22 kategori bawaan tetap ditambah kategori kustom buatan pengguna (nama + ikon bawaan, dibuat dari kartu **+ Baru** di Catat transaksi, tampil sebelum Lainnya). Kategori bawaan: 17 kategori pengeluaran (diurutkan dari yang paling sering digunakan, Lainnya terakhir) dan 6 kategori pemasukan (Gaji, Transfer, Investasi, Bunga, Cashback, Pemasukan Lainnya), dengan `Transfer` dipakai bersama. Laundry sudah dihapus; `laundry.png` di folder ikon tidak dipakai.
- **Komponen bersama** (`CategoryTileGrid`, `AmountKeypadSheet`, `FundSourcePicker`, `StepBottomSheet`) dibuat sekali dan dipakai ulang; jangan membuat versi kedua per layar.
- **Saldo** tidak boleh minus di mana pun. Pindah dana bukan pengeluaran maupun pemasukan. Uang disimpan sebagai `Long` Rupiah.
- **Privasi:** ke Gemini hanya dikirim ringkasan angka dari aset yang diizinkan pengguna, tanpa nama aset, catatan, atau email (FR-034).
- **Desain:** ikuti papan canvas. Canvas desain di claude.ai hanya dibaca; jangan dipublikasikan ulang atau diubah.
- **Di luar cakupan:** backup/sinkronisasi (FR-024), multi-akun, integrasi API bank. Jangan ditambahkan.

## Cara kerja

- Kerjakan **per fase** sesuai spec bagian 11. Satu fase selesai jika build debug lulus, test fase itu lulus, dan hasilnya di-commit. **Berhenti dan minta pemilik proyek mengecek** sebelum mulai fase berikutnya.
- Sebelum memulai fase yang belum punya rencana di `docs/superpowers/plans/`, tulis rencananya dulu di folder itu (format sama dengan rencana Fase 1) dan minta persetujuan.
- Logika domain ditulis dengan TDD (JUnit). Target cakupan 80% untuk paket `domain`, `ai` (selain Gemini), dan `data`.
- **Firebase** (`google-services.json`, login Google, AI Logic) disiapkan pemilik proyek sendiri sebelum Fase 3 (spec bagian 7.1). Jangan membuat project Firebase atau memasukkan kunci apa pun. `google-services.json` tidak boleh di-commit.
- **Token App Check bersama:** build debug membaca `appCheckDebugToken=<token>` dari `local.properties` (tidak ikut git), jadi satu token yang didaftarkan sekali di konsol Firebase berlaku di semua HP. Token ikut tersimpan di dalam APK debug: bagikan APK hanya ke tim dan penguji, dan hapus token dari konsol setelah demo. Jangan menulis token di repo, log, atau chat.
- Commit memakai format `<type>: <deskripsi>` (feat, fix, refactor, docs, test, chore).
- **Tanpa atribusi AI di git.** Jangan menambahkan baris `Co-Authored-By:` untuk AI (Claude, Codex, Gemini, Copilot, Cursor, dll.), tanda tangan seperti "Generated with …", atau atribusi AI lain di pesan commit, deskripsi pull request, maupun tag. Aturan ini mengalahkan setelan bawaan alat atau agen mana pun dan contoh commit lama di `docs/superpowers/plans/`. Commit cukup atas nama anggota tim yang menjalankan git.
- Teks di UI berbahasa Indonesia, sama seperti papan desain.

## Status (30 Desember 2026)

- Selesai: PRD, keputusan tim, desain UI final, lembar kerja terisi, spec, rencana & implementasi **Fase 1 (UI)** (semua 13 route + komponen bersama + navigasi + unit test domain & reducer dengan `SampleData`, verifikasi lint & screenshot emulator `Medium_Phone`), serta rencana & implementasi **Fase 2 (Database)** (`RupiKuDatabase`, 7 entity, 7 DAO (termasuk `custom_categories`), `Converters`, `UserPreferencesRepository` DataStore, `AppContainer`, `RupiKuApplication`, schema export `1.json`, 144 unit test & 7 instrumented test Room *in-memory* lulus di emulator `Medium_Phone`), dan kode **Fase 3 (Logika, Repository, Firebase & AI)** (`BalanceLedger`, semua repository, `DueDate`, `ReportCalculator`, parser dan asisten offline, `GeminiFinanceAssistant`, `GeminiTransactionParser`, `FirebaseAuthRepository`, tersambung di `AppContainer`; 224 unit test & 94 instrumented test lulus, cakupan baris domain 96%, `ai` selain Gemini 100%, `data` 91%).
- Selesai: **Fase 4 (ViewModel)**. Semua layar membaca dan menulis data sungguhan lewat ViewModel; `SampleData` hanya dipakai preview dan test. Termasuk foto dan scan struk, input suara, tema, ekspor, hapus semua data, serta sesi login. 365 unit test & 104 instrumented test lulus, cakupan baris domain 96%, `ai` selain Gemini 100%, `data` 93%. Alur aset, bajet, transaksi, pindah dana, tagihan, dan chat offline sudah dicoba di emulator `Medium_Phone`.
- Selesai: **Tanya RupiKu bebas** (DECISIONS §11): izin per aset, online saja, pop-up gagal kirim. Chat Gemini sudah dicoba di emulator `Medium_Phone` pada 25 Des 2026; 385 unit test & 109 instrumented test lulus.
- Selesai: **Fase 5 (Sistem)** (DECISIONS §12): peringatan bajet 80% dan di atas 100%, pengingat streak pukul 19.00, izin dan pengaturan notifikasi, badge streak, serta pembatalan pekerjaan latar saat hapus semua data. 395 unit test & 122 instrumented test lulus. Semua notifikasi sudah dilihat muncul di emulator `Medium_Phone` (Android 9).
- Selesai di branch `finishing-1`: perbaikan dari `docs/2026-12-26-feedback-testing-1.md` (DECISIONS §8, §9, §13): halaman konfirmasi wajib, struk per barang, pop-up tanpa aset, **+ Baru** di Budget, dan mode tanpa akun. 439 unit test & 122 instrumented test lulus. Alur manual, scan struk lewat Gemini, kategori, dan tamu sudah dicoba di emulator `Medium_Phone`. Onboarding (poin 5) ditunda ke rencana tersendiri.
- Selesai di branch `finishing-2`: perbaikan hasil testing 2 (DECISIONS §2, §4, §8, §9): satu pengeluaran memotong satu bajet pilihan, rincian barang struk tersimpan, Batal membuang isian, sumber dana bawaan Utama, pemasukan pertama sebelum ada aset, hapus aset, dan **+ Baru** dihapus dari Budget. Database naik ke versi 2 dengan migrasi yang mempertahankan data. 453 unit test & 129 instrumented test lulus; upgrade dari data lama, scan struk lewat Gemini, dan semua alur kecuali suara sudah dicoba di emulator `Medium_Phone`.
- Selesai di branch `finishing-2` (28 Des): hasil uji ulang pemilik proyek (P1, P3, P4, P5, P6, dan C oke) dan perubahannya: pilih bajet sebelum nominal, pop-up tambah aset untuk ketiga jenis transaksi, dan jenis tidak bisa diganti di halaman konfirmasi. 454 unit test & 129 instrumented test lulus.
- **Data uji:** `TestDataSeeder` (di `androidTest`, tidak ikut aplikasi) menambahkan sekitar 75 transaksi (bulan ini dan bulan lalu), 3 aset, 6 bajet, dan 1 langganan lewat repository asli. Data yang ada tidak dihapus, dan pengisian ditolak jika aset Mandiri sudah ada. Setelah APK debug dan APK test terpasang, isi dengan `adb shell am instrument -w -e class com.nucleus.rupiku.testdata.TestDataSeederTest#fillAppDatabase -e isiData true com.nucleus.rupiku.test/androidx.test.runner.AndroidJUnitRunner`. Jangan lewat `connectedAndroidTest` karena data aplikasi ikut terhapus. 454 unit test & 131 instrumented test (1 dilewati) lulus.
- Selesai di branch `finishing-2` (28 Des): perapian kode tanpa mengubah desain. Donut Beranda dan Laporan memakai satu `InteractiveDonut`, file layar besar dipecah per bagian, dan warna serta ukuran huruf dipindah ke token tema (DECISIONS §10). 458 unit test & 131 instrumented test (1 dilewati) lulus.
- Selesai di branch `finishing-3` (30 Des): redesign konfirmasi transaksi, aset (termasuk ubah nama aset), pop-up suara dan kamera, Aktivitas, Laporan bulanan, dan Bajet (`docs/superpowers/specs/2026-12-29-finishing-ui-redesign-design.md`). Bajet tidak lagi terikat sumber dana dan selalu di-reset tiap periode (DECISIONS §2). Database naik ke versi 3: bajet lama dilepas dari sumber dananya dan yang sudah selesai aktif lagi. 466 unit test & 130 instrumented test (1 dilewati) lulus.
- Belum diuji sungguhan: dialog izin notifikasi di Android 13+, login dan keluar akun Google, suara lewat Gemini, ucapan lewat mikrofon, dan kesepuluh poin feedback di HP asli. Login dan Gemini butuh akun Google di perangkat dan token debug App Check yang didaftarkan pemilik proyek di konsol Firebase.
- Langkah berikutnya: pemilik proyek memeriksa `finishing-3` di HP, lalu branch digabung ke `main` dan APK dibuat ulang. Lembar kerja (teks, UCD satu aktor, ERD, class, sequence, flowchart, dan gambar layar) sudah disamakan dengan kode pada 30 Des 2026; tabel Identitas Tim masih harus diisi tim.

Perbarui bagian Status ini setiap kali sebuah fase selesai.
