

**PRODUCT REQUIREMENTS DOCUMENT**

# **RupiKu**

Aplikasi Android pencatat keuangan mahasiswa: aset dibagi per kantong, bajet per kategori yang bisa dibagi per hari, dan chatbot AI untuk konsultasi pembelian.

| Version | v2.14 \- Draft |
| :---- | :---- |
| **Date** | 21 Desember 2026 |
| **Team** | Nucleus |
| **Product Owner** | \- |
| **Client / Stakeholder** | Mahasiswa berusia 18 tahun ke atas sebagai pengguna; dosen pengampu tugas besar sebagai penilai |
| **Status** | Draft |

**PART 1: PROBLEM, OBJECTIVES & SCOPE**

# **1\.  Problem Statement**

### **1.1  Background & Context**

Mahasiswa umumnya menyimpan uang di beberapa tempat sekaligus, misalnya rekening bank, dompet digital, dan uang tunai. Survei Nasional Literasi dan Inklusi Keuangan (SNLIK) 2025 dari OJK dan BPS mencatat indeks inklusi keuangan kelompok usia 18 sampai 25 tahun sebesar 89,96%, lebih tinggi daripada indeks literasinya yang 73,22%. Artinya, banyak anak muda sudah memakai layanan keuangan, tetapi belum semuanya paham cara mengelolanya. Karena uang tersebar dan pengeluaran tidak dikelompokkan, mahasiswa sulit mengetahui batas aman belanja dan bagian mana yang paling boros.

### **1.2  Problem Statement**

Mahasiswa yang menyimpan uang di beberapa rekening, dompet digital, dan tunai tidak dapat mengetahui batas aman pengeluaran per kategori dan kategori mana yang paling boros karena pengeluarannya tidak tercatat per kategori dan tidak memiliki batas, sehingga uang sering habis sebelum kiriman berikutnya masuk dan pengeluaran besar baru disadari saat melihat mutasi rekening.

### **1.3  Who is Affected**

* **Pengguna utama:** mahasiswa berusia 18 tahun ke atas yang mengelola uang sendiri di beberapa tempat, seperti rekening bank, dompet digital, dan tunai. Mereka sering kehabisan uang sebelum kiriman berikutnya dan tidak tahu kategori mana yang paling banyak menghabiskan uang.

* **Pihak tidak langsung:** orang tua atau pemberi uang bulanan, yang bisa dimintai uang tambahan sebelum jadwal kiriman karena uang habis lebih cepat.

# **2\.  Objectives**

### **2.1  Business Objectives**

| \# | Objective | Why it matters | Success indicator |
| :---: | ----- | ----- | ----- |
| **1** | Menyelesaikan semua fitur V1 yang bisa didemokan saat Expo tugas besar | Menjadi syarat penilaian sekaligus dasar sebelum aplikasi dirilis | Semua FR berprioritas Must lulus uji fungsional sebelum Expo |
| **2** | Membuktikan pembeda RupiKu, yaitu chatbot yang memberi saran pembelian sesuai kondisi keuangan pengguna | Tanpa pembeda, RupiKu hanya menjadi satu dari banyak aplikasi pencatat keuangan | Minimal 40% pengguna uji memakai chatbot setidaknya sekali seminggu |
| **3** | Menjalankan aplikasi tanpa biaya server selama masa uji coba | Tim belum punya anggaran; data disimpan di HP, sedangkan Firebase dan Gemini memakai paket gratis | Tagihan layanan Rp0 dan kuota harian Gemini tidak terlampaui selama uji coba |

### **2.2  User Objectives**

| Actor | What they need to accomplish | What stops them today |
| ----- | ----- | ----- |
| **Mahasiswa** | Tahu berapa uang yang aman dipakai untuk setiap kategori, termasuk per hari | Uang tersebar di beberapa tempat dan tidak ada batas untuk setiap kategori |
| **Mahasiswa yang ingin membeli sesuatu** | Tahu apakah sebuah pembelian aman bagi saldo dan bajetnya | Tidak ada gambaran dampak pembelian terhadap saldo kantong dan sisa bajet |
| **Mahasiswa yang ingin berhemat** | Tahu kategori mana yang paling boros pada minggu atau bulan sebelumnya | Pengeluaran tidak dikelompokkan per kategori sehingga sulit dibandingkan |

# **3\.  Success Metrics**

| Metric | Baseline (now) | Target (3 months) | How it is measured |
| ----- | :---: | :---: | ----- |
| Persentase pengguna aktif yang mencatat transaksi minimal 5 hari dalam seminggu | 0 (survei awal) | 50% | Ekspor data peserta uji coba, dengan persetujuan peserta |
| Persentase bajet yang tidak terlampaui di akhir periodenya | 0 (survei awal) | 70% | Status bajet di akhir periode pada ekspor data peserta |
| Persentase pengguna aktif yang memakai chatbot minimal sekali seminggu | 0% (fitur baru) | 40% | Riwayat chat pada ekspor data peserta |
| Pengguna yang masih aktif 30 hari setelah login pertama | 0% (aplikasi baru) | 30% | Tanggal transaksi terakhir pada ekspor data peserta |

# **4\.  Scope**

### **4.1  In Scope & Out of Scope (MVP)**

| IN Scope (MVP) | OUT of Scope (v1) |
| ----- | ----- |
| **Login dan persetujuan.** Login dengan akun Google sebagai identitas. Dengan melanjutkan, pengguna menyetujui Ketentuan Layanan (usia minimal 18 tahun) dan Kebijakan Privasi. | Backup dan sinkronisasi data ke akun Google (setelah V1 selesai) |
| **Aset dan kantong.** Aset dari Bank, Tunai, atau Dompet digital beserta saldonya, kantong opsional untuk membagi saldo (misalnya Utama dan Tabungan) dengan sisa berstatus Tak dialokasikan, dan pindah dana. | Target tabungan |
| **Pencatatan transaksi.** Pengeluaran dan pemasukan dengan nominal, kategori, kantong, tanggal, catatan, foto struk dari kamera atau galeri, serta **input pintar via suara (mikrofon) dan scan struk otomatis (kamera/galeri)** untuk mengisi draf transaksi, lengkap dengan riwayat semua transaksi. | Integrasi API bank atau dompet digital untuk membaca saldo otomatis |
| **Bajet per kategori.** Sumber dana (kantong) opsional, batas dalam Rupiah atau value dari saldo sumber dana, periode mingguan, bulanan, atau tahunan, toggle ulangi, mode harian, dan indikator half ring budget berjalan. | Sinkronisasi mutasi otomatis dari SMS/notifikasi bank |
| **Langganan, laporan, dan notifikasi.** Tagihan langganan bulanan atau tahunan dengan jatuh tempo, kartu tagihan di Beranda menjelang jatuh tempo, laporan mingguan dan bulanan per kategori, notifikasi bajet, dan pengingat mencatat. | Rekomendasi bajet otomatis dari AI |
| **Asisten AI dan badge.** Chatbot online yang menjawab pertanyaan seputar keuangan pengguna dan aplikasi RupiKu, termasuk konsultasi pembelian beserta simulasi dampaknya, serta badge streak mencatat (opsional). | Widget di layar utama HP |

### **4.2  Assumptions & Constraints**

| Type | Description |
| ----- | ----- |
| **Assumption** | Pengguna mengetahui saldo setiap aset saat menambahkannya dan mau mencatat transaksi secara rutin. |
| **Assumption** | Saldo di aplikasi hanya berubah lewat transaksi yang dicatat, sehingga selisih dengan saldo asli menjadi tanggung jawab pengguna untuk dicatat. Saldo kantong tidak pernah boleh minus. |
| **Assumption** | Pengguna memakai HP Android dan punya koneksi internet saat login dan saat memakai chatbot; fitur lain tetap berjalan tanpa internet. |
| **Assumption** | Satu pengguna memakai satu HP. Data belum ikut pindah saat pengguna ganti HP karena fitur backup belum dibuat. |
| **Constraint** | Aplikasi hanya untuk Android (Kotlin, Jetpack Compose) dengan data lokal di Room, tanpa server sendiri dan tanpa integrasi API bank atau dompet digital. |
| **Constraint** | Login memakai Firebase Authentication dengan akun Google hanya untuk identitas. Data keuangan tidak dikirim ke server. |
| **Constraint** | Chatbot memakai Gemini API versi gratis lewat Firebase AI Logic. Kuotanya terbatas dan dipakai bersama oleh semua pengguna dalam satu project, data di versi gratis dapat dipakai Google untuk mengembangkan produknya, dan ketentuannya tidak mengizinkan pemakaian untuk pengguna di bawah 18 tahun. |
| **Constraint** | Pengolahan data keuangan pribadi mengikuti UU No. 27 Tahun 2022 tentang Pelindungan Data Pribadi: ada persetujuan pengguna, data yang dikirim ke AI seminimal mungkin, dan pengguna dapat mengekspor serta menghapus datanya. |
| **Constraint** | Waktu pengerjaan mengikuti tenggat tugas besar, yaitu 30 Desember 2026\. |

**PART 2: FUNCTIONAL REQUIREMENTS & WORKFLOWS**

# **5\.  Functional Requirements**

### **5.1  FR Table: Pengguna (mahasiswa)**

| FR ID | Actor | The system shall… | Condition / Trigger | Priority | MoSCoW |
| :---: | :---: | ----- | ----- | :---: | :---: |
| **FR-001** | Pengguna | Masuk dengan akun Google dan menyimpan nama serta email sebagai identitas pengguna, atau melanjutkan tanpa akun dengan semua fitur terbuka dan data hanya di HP | Pengguna mengetuk Masuk dengan Google atau Lanjut tanpa akun di layar pertama | High | **M** |
| **FR-002** | Pengguna | Menampilkan pemberitahuan di layar login bahwa dengan melanjutkan pengguna menyetujui Ketentuan Layanan (usia minimal 18 tahun) dan Kebijakan Privasi, beserta tautan untuk membaca isi keduanya | Layar login ditampilkan | High | **M** |
| **FR-003** | Pengguna | Menyimpan aset dengan sumber (Bank, Tunai, atau Dompet digital), penyedia (misalnya BCA atau GoPay), nama, dan saldo, lalu langsung membuka halaman Detail aset baru tersebut. Kantong bersifat opsional dan ditambahkan dari halaman Detail aset; saldo yang belum dibagi ke kantong berstatus Tak dialokasikan | Pengguna menekan Simpan aset di pop-up nama dan saldo | High | **M** |
| **FR-004** | Pengguna | Menyimpan kantong beserta saldonya di dalam sebuah aset, dan menolak penyimpanan jika jumlah saldo kantong melebihi saldo aset | Pengguna menambah atau mengubah kantong pada sebuah aset | High | **M** |
| **FR-005** | Pengguna | Memindahkan dana antar kantong, termasuk antar aset (misalnya BCA Utama ke GoPay Utama), dan mencatatnya di riwayat sebagai pindah dana, bukan sebagai pengeluaran atau pemasukan | Pengguna memilih jenis Pindah dana di form transaksi lalu menekan Simpan | High | **M** |
| **FR-006** | Pengguna | Menyimpan pengeluaran (nominal, kategori, kantong, tanggal, catatan) dan mengurangi saldo kantong atau bagian Tak dialokasikan yang dipilih. Jika bajet kategori itu punya sumber dana, kantong terisi otomatis dengan sumber dana tersebut dan tetap bisa diganti; jika tidak, pengguna memilih kantong sendiri. Pengeluaran memotong paling banyak satu bajet; jika kategori itu punya beberapa bajet aktif, pengguna memilih salah satu; pada pencatatan manual pilihan bajet muncul sebelum nominal | Pengguna menekan Simpan di form pengeluaran | High | **M** |
| **FR-007** | Pengguna | Menyimpan pemasukan bertahap (pilih kategori dari 6 kategori pemasukan, nominal, keterangan opsional, tanggal, dan kantong tujuan) lalu menambah saldo kantong atau bagian Tak dialokasikan yang dipilih pengguna. Tanpa aset, mencatat jenis transaksi apa pun meminta pengguna menambah aset dulu | Pengguna menekan Simpan di form pemasukan | High | **M** |
| **FR-008** | Pengguna | Menolak penyimpanan dan menawarkan dua pilihan: memakai kantong lain atau memindahkan dana dulu | Nominal pengeluaran melebihi saldo kantong yang dipilih | High | **M** |
| **FR-009** | Pengguna | Melampirkan foto struk ke transaksi dari kamera atau galeri, serta memindai foto/gambar struk tersebut untuk mengisi otomatis draf transaksi (nominal, barang beserta jumlah dan harga satuannya, kategori, catatan, tanggal) yang wajib dikonfirmasi di halaman konfirmasi sebelum disimpan | Pengguna mengetuk ikon Kamera di header halaman Catat transaksi atau tombol Foto struk di pop-up nominal | Med | **M** |
| **FR-010** | Pengguna | Memperbarui saldo kantong, pemakaian bajet, dan laporan sesuai perubahan, atau menolak perubahan dan menampilkan pesan penjelasan jika perubahan itu membuat saldo kantong mana pun minus | Pengguna mengubah atau menghapus transaksi atau pindah dana | High | **M** |
| **FR-011** | Pengguna | Menampilkan riwayat semua transaksi dan pindah dana per tanggal dengan pilihan bulan dan tahun (dropdown) serta filter jenis, kategori, dan kantong | Pengguna membuka layar Aktivitas | High | **M** |
| **FR-012** | Pengguna | Menyediakan kategori tetap: 17 kategori pengeluaran (diurutkan dari paling sering digunakan: Makanan, Minuman, Transportasi, Transfer, Belanja, Pulsa & Internet, Kebutuhan Pribadi, Hiburan, Langganan, Listrik, Air, Kesehatan, Pendidikan, Sewa, Keluarga, Hadiah, Lainnya) dan 6 kategori pemasukan (Gaji, Transfer, Investasi, Bunga, Cashback, Pemasukan Lainnya) yang tidak bisa diubah atau dihapus, serta kategori kustom yang dibuat pengguna dari kartu **+ Baru** di Catat transaksi (nama + gambar dari ikon kategori bawaan) | Pengguna memilih kategori saat mencatat pengeluaran, mencatat pemasukan, membuat bajet, atau menambah langganan | Med | **M** |
| **FR-013** | Pengguna | Menyimpan bajet dengan nama tersendiri (mis. "Makan harian", "Makan enak"), kategori, sumber dana (kantong, opsional), batas (Rupiah, atau value jika sumber dana dipilih), periode (mingguan, bulanan, atau tahunan), status ulangi, dan status mode harian. Satu kategori boleh memiliki beberapa bajet aktif | Pengguna menekan Simpan di form Tambah bajet | High | **M** |
| **FR-014** | Pengguna | Menghitung batas bajet dari value dikali saldo kantong sumber dana, lalu menampilkan hasilnya dalam Rupiah sebelum disimpan. Pilihan value hanya aktif jika sumber dana dipilih | Pengguna mengisi batas dalam bentuk value | High | **M** |
| **FR-015** | Pengguna | Menyimpan langganan beserta nama, total tagihan, periode tagihan (bulanan atau tahunan), jatuh tempo, kategori, dan sumber dana pembayarannya. Diisi bertahap: pilih kategori, pop-up nama, total (keypad kalkulator), periode, dan jatuh tempo, lalu pop-up sumber dana | Pengguna menekan Simpan langganan | Med | **M** |
| **FR-016** | Pengguna | Mencatat pengeluaran dengan kategori langganan itu dari sumber dana pembayarannya, lalu memajukan jatuh tempo berikutnya satu bulan atau satu tahun sesuai periodenya | Pengguna menekan Bayar pada sebuah tagihan | Med | **M** |
| **FR-017** | Pengguna | Menjawab pertanyaan bebas seputar keuangan pengguna dan aplikasi RupiKu, serta menolak topik lain dengan ramah. Khusus rencana pembelian, menjawab dengan format keputusan, alasan dengan angka, dan alternatif, berdasarkan simulasi yang dihitung aplikasi dari saldo kantong, sisa bajet kategori, jatah harian, dan langganan yang belum dibayar | Pengguna mengirim pertanyaan ke chatbot | High | **M** |
| **FR-018** | Pengguna | Menolak pesan baru dan memberi tahu bahwa kuota chat hari itu sudah habis | Jumlah chat pengguna hari itu sudah mencapai 20 | Med | **M** |
| **FR-019** | Pengguna | Menampilkan laporan mingguan atau bulanan dalam dua circle chart interaktif (`Pengeluaran` per kategori dan `Pemasukan` per aset tujuan): total, persentase, kategori/sumber terbesar, perbandingan periode sebelumnya, serta daftar detail transaksi saat salah satu irisan/ikon di chart diketuk | Pengguna mengetuk ikon Laporan di panel putih Aktivitas dan memilih Pengeluaran/Pemasukan serta mingguan atau bulanan | High | **M** |
| **FR-020** | Pengguna | Menyimpan pilihan notifikasi yang ingin diterima pengguna | Pengguna mengubah pengaturan notifikasi di menu Lainnya | Low | **M** |
| **FR-021** | Pengguna | Mengekspor atau menghapus semua data milik pengguna, termasuk riwayat chat | Pengguna memilih Ekspor data atau Hapus semua data | Med | **M** |
| **FR-022** | Pengguna | Keluar dari akun Google setelah mengonfirmasi pop-up bottom sheet keluar dan kembali ke layar login, dengan data di HP tetap tersimpan | Pengguna memilih Keluar di menu Lainnya lalu menekan Ya, keluar pada pop-up konfirmasi | Low | **M** |
| **FR-023** | Pengguna | Menampilkan apresiasi streak mencatat saat ini (ikon api, jumlah hari, dan pesan apresiasi, tanpa progress bar) di bawah profil akun pada header halaman Lainnya; hanya tampil saat streak menyala (mulai dari angka `1` pada hari ke-2 mencatat berturut-turut) | Pengguna membuka layar Lainnya ketika streak sedang menyala | Low | **C** |
| **FR-024** | Pengguna | Mencadangkan dan menyinkronkan database ke Firebase per akun Google pengguna (bukan Google Drive) | Ditunda sampai V1 selesai | Low | **W** |
| **FR-038** | Pengguna | Mencatat transaksi melalui suara (mikrofon) dengan ucapan Bahasa Indonesia yang otomatis diterjemahkan menjadi draf transaksi (jenis, kategori, nominal, catatan, sumber dana) untuk dicek dan diubah di halaman konfirmasi sebelum disimpan | Pengguna mengetuk ikon Mikrofon di header kanan halaman Catat transaksi | Med | **S** |

### **5.2  FR Table: Sistem (proses otomatis dan Asisten AI)**

| FR ID | Actor | The system shall… | Condition / Trigger | Priority | MoSCoW |
| :---: | :---: | ----- | ----- | :---: | :---: |
| **FR-025** | Sistem | Menghitung jatah harian bajet yang mode hariannya aktif, yaitu sisa bajet dibagi sisa hari periode termasuk hari ini | Setiap pergantian hari dan setiap kali transaksi kategori itu tersimpan | High | **M** |
| **FR-026** | Sistem | Menghitung pemakaian bajet: total pengeluaran kategori dalam periode, persentase terhadap batas, dan sisa | Transaksi tersimpan, diubah, atau dihapus | High | **M** |
| **FR-027** | Sistem | Menghitung total budget berjalan (terpakai, sisa, dan total) dari semua bajet aktif untuk indikator half ring | Layar Budget dibuka atau pemakaian bajet berubah | High | **M** |
| **FR-028** | Sistem | Menentukan status bajet: Aman jika pemakaian di bawah 80%, Hampir habis mulai 80%, dan Melebihi batas jika di atas 100% | Pemakaian bajet berubah | High | **M** |
| **FR-029** | Sistem | Memulai periode baru dengan pemakaian Rp0, dan menghitung ulang batas dari saldo kantong sumber dana jika bajet memakai value | Periode bajet berakhir dan toggle ulangi aktif | High | **M** |
| **FR-030** | Sistem | Menandai bajet sebagai selesai dan memindahkannya ke daftar bajet selesai | Periode bajet berakhir dan toggle ulangi nonaktif | Med | **M** |
| **FR-031** | Sistem | Menampilkan maksimal 3 tagihan belum dibayar yang paling mendekati tanggal penagihan (termasuk lewat jatuh tempo) beserta aksi Bayar dan tombol Lihat detail (+N lainnya) ke halaman Langganan di panel putih terpadu Beranda (selalu terbuka, menampilkan "Tidak ada tagihan dalam waktu dekat" jika kosong), tanpa proses latar belakang | Beranda dibuka | Med | **M** |
| **FR-032** | Sistem | Mengirim notifikasi bajet hampir habis dan bajet terlampaui | Pemakaian bajet mencapai 80% dan melewati 100% | High | **M** |
| **FR-033** | Sistem | Mengirim pengingat jaga streak menjelang pergantian tanggal (pukul 19.00) agar streak yang sedang menyala tidak padam | Pukul 19.00 jika streak sedang menyala (atau di hari toleransi) dan hari itu belum ada transaksi tercatat (`recorded_at`) | Med | **M** |
| **FR-034** | Sistem | Mengirim hanya ringkasan angka dari aset yang diizinkan pengguna ke layanan AI, tanpa nama aset, catatan pribadi, atau email pengguna. Pengguna memilih aset itu saat pertama membuka chatbot dan bisa mengubahnya kapan saja | Setiap kali chatbot memanggil Gemini | High | **M** |
| **FR-035** | Sistem | Menonaktifkan pengiriman pesan dan memberi tahu bahwa Tanya RupiKu butuh internet; jika panggilan Gemini gagal, mengembalikan pertanyaan ke kolom ketik tanpa mengurangi kuota | Tidak ada internet atau panggilan Gemini gagal | Med | **S** |
| **FR-036** | Sistem | Menghitung streak mencatat dari timestamp pencatatan sistem (`recorded_at`, bukan tanggal kejadian `date`): mulai menyala dengan angka `1` pada hari ke-2 berturut-turut, memberi toleransi 1 hari jika terlewat 1 hari penuh (mencatat pada hari toleransi otomatis melanjutkan streak), dan mereset ke 0 jika terlewat 2 hari penuh atau lebih | Setiap kali transaksi disimpan dan setiap pergantian hari | Low | **C** |
| **FR-037** | Sistem | Memberikan badge konsistensi mencatat | Streak mencapai 3, 7, dan 30 hari | Low | **C** |
| **FR-039** | Sistem | Mengekstrak draf transaksi terstruktur (jenis, nama produk, barang di struk, kategori, nominal, catatan, tanggal, petunjuk kantong), dengan data yang tidak terbaca dikosongkan, dari transkrip suara atau foto struk lewat Gemini (Firebase AI Logic) dengan fallback parser offline (untuk suara) dan isi manual dengan struk terlampir (untuk foto) saat tidak ada internet atau kuota harian habis | Pengguna selesai berbicara di Mode Voice atau memilih/memotret gambar di Mode Kamera/Galeri | Med | **S** |

| MoSCoW reference |
| :---- |
| **M** Must Have: the product does not ship without this. |
| **S** Should Have: significant value, expected in the next sprint or release. |
| **C** Could Have: nice to have; only included when higher-priority items are done. |
| **W** Won't Have (this time): deferred. Write it here so it cannot silently re-enter scope. |

# **6\.  User Workflows**

## **6.1  Workflow: Login dan menambah aset pertama**

| Actor | Pengguna baru (mahasiswa) |
| :---- | :---- |
| **Goal** | Masuk ke aplikasi dan mencatat aset pertamanya beserta pembagian kantong |
| **FRs covered** | FR-001, FR-002, FR-003, FR-004 |

### **Ideal Path**

| \# | Step description |
| :---: | ----- |
| **1** | Pengguna membuka RupiKu untuk pertama kali dan mengetuk Masuk dengan Google; sistem menampilkan pilihan akun Google. |
| **2** | Sebelum mengetuk, pengguna dapat membuka Ketentuan Layanan dan Kebijakan Privasi dari tautan di bawah tombol; teks di layar menjelaskan bahwa dengan melanjutkan pengguna menyetujui keduanya. |
| **3** | Pengguna memilih akun; sistem membuka Beranda yang masih kosong dengan tombol Tambah aset. |
| **4** | Pengguna mengetuk Tambah aset dan memilih BCA di kartu Bank. Pilihan yang tersedia: Bank (BCA, BRI, Mandiri, BNI, BSI, Lainnya), Dompet digital (GoPay, ShopeePay, DANA, OVO, Lainnya), atau Tunai. |
| **5** | Sistem membuka pop-up nama dan saldo. Pengguna mengisi nama BCA dan saldo Rp5.000.000 dengan keypad kalkulator, lalu menekan Simpan aset; sistem langsung menyimpan aset dengan seluruh saldo berstatus Tak dialokasikan dan membuka halaman Detail aset BCA. |
| **5a** | Di halaman Detail aset BCA, pengguna dapat mengetuk **Tambah kantong** (opsional) untuk menambah kantong Utama Rp500.000; sistem memeriksa bahwa jumlah kantong tidak melebihi saldo aset dan menampilkan sisa Rp4.500.000 sebagai Tak dialokasikan. |
| **6** | Saat kembali ke Beranda, total aset serta kartu aset baru (dengan maksimal 2 kantong terlihat di kartu depan dan bisa diputar dengan gestur Snap) langsung tampil. |

### **Decision Points**

| Decision Point | YES / Success path | NO / Error path |
| ----- | ----- | ----- |
| **Login Google berhasil?** | Sistem membuka Beranda | Sistem menampilkan pesan gagal login dan tombol Coba lagi |
| **Jumlah kantong tidak melebihi saldo aset?** | Kantong tersimpan dan sisanya menjadi Tak dialokasikan | Tombol Simpan nonaktif dengan pesan bahwa saldo kantong tidak bisa melebihi saldo total |

### **Edge Cases**

| Edge Case | What the system must do |
| ----- | ----- |
| **Tidak ada internet saat login pertama** | Sistem meminta pengguna menyambungkan internet, karena login Google membutuhkan koneksi. |
| **Pengguna tidak setuju dengan ketentuan atau kebijakan privasi** | Pengguna tidak melanjutkan login, sehingga aplikasi tidak bisa dipakai. |
| **Pengguna menambah aset kedua, misalnya GoPay Rp300.000** | Total aset di Beranda menjadi jumlah semua aset, yaitu Rp5.300.000. |

## **6.2  Workflow: Membuat bajet kategori**

| Actor | Pengguna (mahasiswa) |
| :---- | :---- |
| **Goal** | Menetapkan batas pengeluaran untuk satu kategori dan mengetahui jatah hariannya |
| **FRs covered** | FR-013, FR-014, FR-025, FR-026, FR-027, FR-028 |

### **Ideal Path**

| \# | Step description |
| :---: | ----- |
| **1** | Pengguna membuka tab Budget dan mengetuk tombol tambah; sistem menampilkan pop-up daftar semua kategori (kategori yang sudah punya bajet aktif tetap bisa dipilih lagi). |
| **2** | Pengguna memilih kategori Makanan; sistem membuka pop-up isian bajet. Pengguna mengisi nama bajet (mis. "Makan harian") dan memilih sumber dana BCA Utama (opsional) dari daftar kantong per aset; sistem menampilkan saldo kantong Rp2.000.000. |
| **3** | Pengguna mengisi batas dalam bentuk value 0,25; sistem menampilkan hasilnya, yaitu Rp500.000. |
| **4** | Pengguna memilih periode Bulanan, mengaktifkan Ulangi dan Mode harian, lalu menekan Simpan. |
| **5** | Sistem menampilkan kartu "Makan harian" (kategori Makanan) dengan pemakaian Rp0 dari Rp500.000, periode 01/12 sampai 31/12, dan jatah Rp27.777 per hari (dibuat 14 Desember, sisa 18 hari). |
| **6** | Sistem memperbarui half ring budget berjalan dengan total bajet yang baru. |

### **Decision Points**

| Decision Point | YES / Success path | NO / Error path |
| ----- | ----- | ----- |
| **Sumber dana dipilih?** | Batas bisa diisi dalam Rupiah atau value | Batas hanya bisa diisi dalam Rupiah dan pilihan value nonaktif |
| **Nama bajet terisi dan batas lebih dari Rp0?** | Tombol Simpan aktif | Tombol Simpan tetap nonaktif |

### **Edge Cases**

| Edge Case | What the system must do |
| ----- | ----- |
| **Kategori sudah punya bajet aktif** | Pengguna tetap bisa menambahkan bajet baru di kategori yang sama dengan nama tersendiri (mis. "Makan harian" dan "Makan enak" pada kategori Makanan). |
| **Bajet dibuat di tengah periode** | Periode tetap mengikuti kalender (misalnya 1 sampai 31 Desember), dan jatah harian dihitung dari sisa hari. |
| **Mode harian nonaktif** | Kartu hanya menampilkan pemakaian dan sisa bajet tanpa jatah per hari. |
| **Saldo kantong sumber dana berubah setelah bajet dibuat** | Batas bajet periode berjalan tidak berubah. Value dihitung ulang saat periode berikutnya dimulai. |
| **Pengeluaran kategori ini dibayar dari kantong lain** | Pengeluaran tetap dihitung ke pemakaian bajet, karena bajet menghitung semua pengeluaran kategori itu dari kantong mana pun. |

## **6.3  Workflow: Mencatat pengeluaran**

| Actor | Pengguna (mahasiswa) |
| :---- | :---- |
| **Goal** | Mencatat pengeluaran dengan cepat dan langsung melihat dampaknya pada saldo dan bajet |
| **FRs covered** | FR-006, FR-008, FR-009, FR-005, FR-026, FR-025, FR-032, FR-038, FR-039 |

### **Ideal Path**

| \# | Step description |
| :---: | ----- |
| **1** | Pengguna mengetuk tombol tambah (`+`) bulat di kanan bawah bottom navigation; halaman penuh `Catat transaksi` terbuka dengan animasi morph Radial Bloom, menampilkan tab Pengeluaran, Pemasukan, Pindah dana, serta pintasan ikon **Mikrofon** (suara) dan **Kamera** (foto/galeri struk) di header kanan. |
| **2** | Untuk jalur manual, pengguna memilih kategori Makanan dari daftar semua kategori; sistem membuka pop-up nominal. (Alternatif cepat: ketuk **Mikrofon** untuk mendikte transaksi atau **Kamera** untuk memotret/memilih struk, lalu tinjau draf hasil pembacaan untuk langsung Simpan atau Ubah detail.) |
| **3** | Pengguna mengisi nominal Rp25.000 dengan keypad kalkulator (bisa + dan −), memilih tanggal, menulis catatan dengan keyboard bawaan, dan bila perlu melampirkan foto struk, lalu menekan Selesai. |
| **4** | Sistem membuka pop-up sumber dana dengan BCA Utama terpilih otomatis karena itu sumber dana bajet Makanan; pengguna menekan Simpan dan sistem mengurangi saldo BCA Utama sebesar Rp25.000. |
| **5** | Sistem memperbarui pemakaian bajet Makanan dan menghitung ulang jatah hariannya. |
| **6** | Jika pemakaian bajet mencapai 80% atau melewati 100%, sistem mengirim notifikasi. |

### **Decision Points**

| Decision Point | YES / Success path | NO / Error path |
| ----- | ----- | ----- |
| **Saldo kantong cukup?** | Pengeluaran tersimpan | Sistem menawarkan kantong lain atau pindah dana, misalnya dari kantong Tabungan ke Utama |
| **Pemakaian bajet masih di bawah 80%?** | Status bajet tetap Aman | Status berubah menjadi Hampir habis atau Melebihi batas, dan notifikasi dikirim |

### **Edge Cases**

| Edge Case | What the system must do |
| ----- | ----- |
| **Kategori belum punya bajet atau bajetnya tanpa sumber dana** | Pengguna memilih kantong sendiri. Jika belum punya bajet, pengeluaran tetap tersimpan dan masuk laporan tanpa memengaruhi half ring. |
| **Pengguna mengganti kantong yang terisi otomatis** | Pengeluaran memakai kantong pilihan pengguna dan tetap dihitung ke bajet kategori itu. |
| **Transaksi diubah atau dihapus** | Saldo kantong, pemakaian bajet, dan laporan dihitung ulang. Jika perubahan membuat saldo kantong minus, sistem menolaknya dan menjelaskan alasannya. |
| **Pengguna membatalkan pengambilan foto** | Pop-up nominal atau mode kamera tetap aman dan transaksi tetap bisa dicatat secara manual tanpa foto. |
| **Tidak ada internet saat pakai Mode Voice atau Kamera/Galeri** | Mode Voice memakai parser offline (regex nominal & kata kunci kategori); Mode Kamera/Galeri tetap melampirkan foto struk dan mengarahkan pengguna mengisi nominal/kategori secara manual dengan pemberitahuan. |
| **Izin mikrofon atau kamera ditolak** | Sistem menampilkan penjelasan singkat mengapa izin dibutuhkan dan tetap mengizinkan pencatatan manual (serta pilih gambar dari galeri tanpa izin kamera). |

## **6.4  Workflow: Konsultasi pembelian dengan Asisten AI**

| Actor | Pengguna (mahasiswa) |
| :---- | :---- |
| **Goal** | Mengetahui apakah sebuah pembelian aman berdasarkan kondisi keuangan saat ini |
| **FRs covered** | FR-017, FR-018, FR-034, FR-035 |

### **Ideal Path**

| \# | Step description |
| :---: | ----- |
| **1** | Pengguna membuka Asisten, memilih aset yang boleh dibaca (hanya saat pertama), dan mengetik "Aku pengen beli sepatu 800rb, oke ga?". |
| **2** | Sistem memeriksa kuota chat hari itu dan ketersediaan internet. |
| **3** | Sistem menghitung simulasi pembelian dari saldo, sisa bajet kategori terkait, jatah harian, dan langganan yang belum dibayar pada aset yang diizinkan. |
| **4** | Sistem mengirim pertanyaan beserta ringkasan angka, tanpa nama aset atau catatan pribadi, ke Gemini. |
| **5** | Sistem menampilkan jawaban berisi keputusan, alasan dengan angka, dan alternatif. |
| **6** | Sistem menambah hitungan chat hari itu dan menampilkan sisa kuota. |

### **Decision Points**

| Decision Point | YES / Success path | NO / Error path |
| ----- | ----- | ----- |
| **Kuota chat hari ini masih ada?** | Pertanyaan diproses | Sistem menolak pesan dan memberi tahu bahwa kuota habis sampai besok |
| **Internet tersedia dan Gemini merespons?** | Jawaban dari Gemini ditampilkan | Sistem memberi tahu bahwa chatbot butuh internet atau belum bisa menjawab; pertanyaan tetap ada di kolom ketik dan kuota tidak berkurang |

### **Edge Cases**

| Edge Case | What the system must do |
| ----- | ----- |
| **Pertanyaan bukan rencana pembelian** | Chatbot menjawab langsung dari ringkasan keuangan atau pengetahuan tentang RupiKu, tanpa simulasi. |
| **Pertanyaan di luar keuangan pengguna dan RupiKu** | Chatbot menolak dengan ramah dan menawarkan bantuan soal keuangan atau RupiKu. |
| **Aset yang ditanyakan tidak diizinkan** | Chatbot memberi tahu bahwa aset itu belum boleh dibaca dan cara mengizinkannya. |
| **Harga barang tidak disebutkan** | Chatbot menanyakan perkiraan harga sebelum menghitung simulasi. |
| **Kategori barang belum punya bajet** | Simulasi hanya memakai saldo kantong dan langganan yang belum dibayar. |
| **Pengguna tetap ingin membeli** | Sistem tidak melarang; pengguna bisa langsung mencatat pembelian, lalu saldo dan bajet dihitung ulang seperti biasa. |

**PART 3: DESAIN, TEKNIS & PANDUAN TIM**

Bagian ini untuk anggota tim yang melanjutkan pekerjaan. Isinya ringkasan; detail ada di dokumen yang dirujuk di 10.1.

# **7\.  Layar dan Navigasi**

### **7.1  Daftar route**

Aplikasi punya 13 route, sama dengan tabel route di lembar kerja PAB. Langkah 2 dan 3 setiap alur bertahap adalah bottom sheet di dalam route yang sama, bukan route baru.

| Route | Layar | Isi |
| ----- | ----- | ----- |
| `login` (start) | Login | Didahului `AppIntroScreen` (wrapper 3 detik di NavHost, bukan route ke-14). Masuk dengan Google dengan pemberitahuan persetujuan Ketentuan Layanan dan Kebijakan Privasi (pop-up bottom sheet). Jika sudah pernah login, dari Intro langsung ke `home` |
| `home` | Beranda | Collapsing header (saat scroll ke bawah: panel putih naik, kartu jatah harian menyusut & memudar, Total aset mengecil ke bar atas sebelah avatar), kartu kaca Jatah hari ini ringkas (1 bajet per slide + dot-pill morph + badge jumlah peringatan + Lihat bajet), tombol Tanya RupiKu, serta panel putih `LazyColumn` dengan stagger 50ms berisi 3 section berurutan: **Aset** (deck rapat 44dp + panah `‹ ›` & dot-pill morph), **Tagihan** (maksimal 3 tagihan terdekat + aksi Bayar + tombol `Lihat detail` ke Langganan), dan **Ringkasan Keuangan** (circle chart interaktif Pengeluaran/Pemasukan/Arus kas + dot-pill morph & panah `‹ ›`, nominal default tersembunyi, `Lihat detail` ke Laporan) |
| `add_asset` | Tambah aset | 2 langkah: pilih sumber, pop-up nama & saldo, lalu langsung membuka `asset/{newAssetId}` |
| `asset/{assetId}` | Detail aset | Kantong, Tak dialokasikan, transaksi aset, Pindah dana, Tambah/Atur kantong |
| `transaction_form?transactionId={transactionId}` | Catat atau ubah transaksi | Halaman penuh (`HeaderSheetLayout`, bukan modal) agar pop-up nominal/sumber dana/suara/kamera tidak bertumpuk: tab Pengeluaran, Pemasukan, Pindah dana (baris Dari ⇄ Ke + keypad langsung), serta pintasan ikon Mic & Kamera di header kanan |
| `activity?tab={tab}` | Aktivitas | Riwayat dengan dropdown Tahun/Bulan, quick filter ikon, ikon Laporan & Filter di panel putih; tampilan Laporan (mingguan/bulanan, tanpa streak) |
| `budget` | Budget | Half ring total bajet, kartu bajet aktif (bernama, mini progress ring), daftar bajet selesai |
| `budget_form?budgetId={budgetId}` | Bajet baru atau ubah | Halaman penuh isian bajet (nama bajet, sumber dana, batas Rupiah/Value, periode, Ulangi, Mode harian) setelah kategori dipilih dari pop-up di layar Budget |
| `budget/{budgetId}` | Detail bajet | Pemakaian, periode, transaksi kategori itu, hapus bajet (konfirmasi bottom sheet) |
| `subscription` | Langganan | Daftar langganan dan alur tambah 3 langkah (pilih kategori halaman penuh dengan transisi shared white panel) |
| `assistant` | Tanya RupiKu | Chat gelembung RupiKu Blue (input teks + tombol kirim), kartu simulasi, sisa kuota |
| `more` | Lainnya | Profil + **Glass Streak Strip** apresiasi (tanpa progress bar, muncul saat streak menyala mulai hari ke-2 dengan angka `1`), Langganan, Kategori, pengaturan notifikasi (pengingat jaga streak 19.00), Ekspor data, Hapus semua data (bottom sheet), Keluar (konfirmasi bottom sheet) |
| `category` | Kategori | Grid gabungan semua kategori (bawaan dan kustom) dengan nominal bulan ini; tahan lalu geser kartu untuk mengatur urutan Pilih kategori, Lainnya terkunci di akhir |

Navigasi bawah memakai gaya **Split Pill +**: kapsul putih kiri berisi 4 tab (`Beranda`, `Aktivitas`, `Budget`, `Lainnya`) dengan indikator geser kontinu (bisa di-drag) + tombol `+` bulat hitam terpisah di kanan bawah (membuka `transaction_form` dengan transisi Radial Bloom).

### **7.2  Alur bertahap**

Semua alur tambah memakai pola yang sama supaya komponennya cukup dibuat sekali:

| Alur | Langkah 1 | Langkah 2 | Langkah 3 |
| ----- | ----- | ----- | ----- |
| Pengeluaran | Pilih kategori | Pop-up nominal (keypad kalkulator), tanggal, catatan, foto struk | Pop-up sumber dana, lalu Simpan |
| Pemasukan | Pop-up nominal | Pop-up kantong tujuan | \- |
| Pindah dana | Halaman penuh: baris Dari ⇄ Ke (tukar cepat) + nominal & keypad langsung, lalu Pindahkan | \- | \- |
| Aset | Pilih sumber (kartu Bank, Dompet digital, Tunai) | Pop-up nama dan saldo; aset tersimpan lalu langsung membuka Detail aset (`Tambah kantong` di halaman itu) | \- |
| Bajet | Pop-up pilih kategori di layar Budget (multi-bajet per kategori) | Halaman penuh `budget_form`: nama bajet, sumber dana (pop-up opsional), batas Rupiah atau Value, periode, Ulangi, Mode harian | \- |
| Langganan | Halaman penuh: pilih kategori | Pop-up nama, total (keypad kalkulator), periode, jatuh tempo | Pop-up sumber dana, lalu Simpan langganan |

# **8\.  Desain UI**

UI dinyatakan final pada 15 Desember 2026.

* **Sumber desain:** canvas desain RupiKu di claude.ai (privat, minta pemiliknya untuk membagikan). Salinan papannya ada di `docs/design/boards/`. Papan yang dipakai adalah papan berakhiran F; pemetaan layar ke papan ada di spec implementasi bagian 6.4.
* **Latar:** `Background.svg` (hitam #181818 dengan cahaya biru di bagian atas). Judul di area atas yang terang memakai teks gelap.
* **Warna utama:** #FFFFFF, kuning #F9C23C, biru muda #0177E6, biru tua #19183B, hitam #181818 (lihat `Color Palette.png`).
* **Token:** spasi kelipatan 4, radius 8/12/16/24/32 + pill, tinggi kontrol 52, ikon 16/20/24, skala teks 12–36. Daftar lengkap di papan Spesifikasi dan spec bagian 6.1.
* **Ikon kategori:** PNG 3D di folder `icon/` (satu per kategori, plus maskot login dan chatbot). `laundry.png` tidak dipakai karena kategori Laundry sudah dihapus.
* **Komponen bersama:**

| Komponen | Dipakai di |
| ----- | ----- |
| `CategoryTileGrid` (kartu persegi 4 kolom, ikon 3D 36, kartu **+ Baru** opsional) | Pilih kategori transaksi, bajet, langganan; filter riwayat |
| `AmountKeypadSheet` (nominal + keypad kalkulator) | Pengeluaran, pemasukan, saldo aset, total langganan |
| `FundSourcePicker` (kantong dikelompokkan per aset, termasuk Tak dialokasikan) | Sumber dana pengeluaran, bajet, langganan; kantong tujuan pemasukan |
| `StepBottomSheet` (pop-up dari bawah seragam, solid Ease-In/Ease-Out, tombol X merah cancel) | Seluruh pop-up aplikasi (langkah 2 & 3, filter, bayar tagihan, pilih tanggal, suara/kamera, konfirmasi Logout, Hapus semua data, Hapus bajet, dan info legal) |

# **9\.  Teknis**

| Hal | Keputusan |
| ----- | ----- |
| Platform | Android, Kotlin, Jetpack Compose, Material 3, minSdk 26 |
| Package | `com.nucleus.rupiku` |
| Arsitektur | MVVM, UiState + StateFlow, Repository pattern, alur data satu arah, DI manual (`AppContainer`) |
| Data | Room untuk aset, kantong, transaksi, bajet, langganan, dan riwayat chat; DataStore (`UserPreferencesRepository`) untuk kuota chat, streak, dan pengaturan notifikasi |
| Kategori | Enum di kode (17 kategori pengeluaran + 6 kategori pemasukan tetap, dengan Transfer dipakai bersama), bukan tabel |
| Uang dan tanggal | `Long` Rupiah tanpa desimal; `LocalDate` disimpan sebagai teks `yyyy-MM-dd` |
| Login | Firebase Authentication dengan Google lewat Credential Manager |
| AI | Gemini lewat Firebase AI Logic dengan `responseSchema` JSON untuk chatbot Tanya RupiKu dan ekstraksi draf transaksi (suara & multimodal scan struk). Tidak memakai Retrofit karena tidak ada server sendiri |
| Latar belakang | WorkManager hanya untuk notifikasi bajet dan pengingat jaga streak pukul 19.00. Status tagihan dihitung saat layar dibuka |
| Permission | INTERNET, CAMERA, RECORD_AUDIO, POST_NOTIFICATIONS. Pilih dari galeri memakai Photo Picker tanpa izin tambahan |

Syarat OOP dari lembar kerja PAB yang harus ada di kode:

* Interface `FinanceAssistant` dengan implementasi `GeminiFinanceAssistant` dan `OfflineFinanceAssistant`.
* Abstract class `BudgetPeriod` dengan subclass `WeeklyPeriod`, `MonthlyPeriod`, dan `YearlyPeriod`.
* Repository interface (`AssetRepository`, `TransactionRepository`, `BudgetRepository`, `SubscriptionRepository`, `AuthRepository`) dengan implementasi `Room*Repository` dan `FirebaseAuthRepository`.
* Unit test minimal `BudgetCalculatorTest`.

# **10\.  Panduan Tim**

### **10.1  Dokumen proyek**

Semua path relatif terhadap root repo `RupiKu/`. Instruksi untuk AI agent dan anggota baru ada di `AGENTS.md`. Jika ada yang bertentangan, urutan yang berlaku: `DECISIONS.md` > PRD ini > lembar kerja PAB > spec implementasi.

| Dokumen | Lokasi | Isi |
| ----- | ----- | ----- |
| Keputusan tim | `docs/DECISIONS.md` | Keputusan yang menggantikan aturan lama di PRD, beserta alasannya |
| PRD | `docs/PRD.md` | Dokumen ini |
| Lembar kerja PAB | `docs/PAB Final Project - Nucleus.docx` | Lembar kerja yang sudah terisi: OOP, daftar periksa, use case, wireframe, flowchart, class diagram, ERD, route, permission |
| Spec implementasi | `docs/superpowers/specs/2026-12-15-rupiku-android-design.md` | Struktur kode, tabel Room, aturan saldo, token, langkah setup Firebase, fase, dan pengujian |
| Rencana Fase 1 | `docs/superpowers/plans/2026-12-15-fase-1-ui.md` | Task demi task untuk membangun semua layar dengan data contoh |
| Papan desain | `docs/design/boards/` | Salinan papan canvas (HTML) |
| Aset gambar | `../Background.svg`, `../Color Palette.png`, `../icon/` (di luar repo) | Latar, palet warna, ikon kategori, dan maskot |

### **10.2  Status per 15 Desember 2026**

| Bagian | Status |
| ----- | ----- |
| PRD dan keputusan tim | Selesai (v2.8) |
| Desain UI | Final |
| Lembar kerja PAB | Terisi. Nama, NIM, peran anggota, dan tautan repository masih perlu diisi |
| Kode aplikasi | Belum dimulai. `RupiKu/` masih template Compose dengan package `com.example.rupiku`; package diganti ke `com.nucleus.rupiku` di Task 1 rencana Fase 1 |
| Firebase | Belum disiapkan. Wajib siap sebelum Fase 3 (langkahnya di spec bagian 7.1) |

### **10.3  Urutan pengerjaan**

Kode dibangun per lapisan, dimulai dari UI. Setiap fase selesai jika build debug dan test fase itu lulus.

| Fase | Isi |
| :---: | ----- |
| 1 | UI: tema, token, 4 komponen bersama, NavHost 13 route, semua layar dengan data contoh, domain dasar (`Category`, `BudgetPeriod`, `BudgetCalculator`) |
| 2 | Database: entity, DAO, `RupiKuDatabase`, `UserPreferencesRepository` |
| 3 | Logika dan repository: aturan saldo, semua repository, login Firebase, Tanya RupiKu |
| 4 | ViewModel: layar disambungkan ke data asli, kamera, ekspor dan hapus data |
| 5 | Sistem: notifikasi, worker, streak dan badge, animasi |

Tenggat pengumpulan: 30 Desember 2026.

# **Revision History**

| Version | Date | Author | Changes |
| :---: | ----- | ----- | ----- |
| v0.1 | 13 Des 2026 | Team | Draf awal PRD hasil brainstorming (format bebas) |
| v1.0 | 14 Des 2026 | Team | Disusun ulang mengikuti template PRD |
| v1.1 | 14 Des 2026 | Team | Fitur patungan dan utang-piutang dihapus; In Scope mengikuti worksheet PAB |
| v2.0 | 14 Des 2026 | Team | Konsep diubah: login Google, aset dan kantong, bajet per kategori dengan mode harian, langganan, serta laporan mingguan dan bulanan. Uang bulanan, Cadangan, tipe kategori, dan target tabungan dihapus |
| v2.1 | 14 Des 2026 | Team | Sumber dana bajet opsional dan mengisi kantong otomatis; value hanya dengan sumber dana; nominal aset dihitung dari kantong; pindah dana boleh antar aset; ubah atau hapus yang membuat saldo minus ditolak; status langganan memakai bulan pembayaran terakhir; Laporan menjadi tab di Aktivitas; kategori bawaan Langganan dan Lainnya |
| v2.2 | 14 Des 2026 | Team | Langganan menjadi tagihan: total, periode bulanan atau tahunan, jatuh tempo, kategori, dan sumber dana; kartu tagihan di Beranda pada H-3; detail tagihan di bagian atas Aktivitas |
| v2.3 | 14 Des 2026 | Team | Kantong opsional: aset menyimpan saldonya sendiri, jumlah kantong tidak boleh melebihi saldo aset, dan sisanya berstatus Tak dialokasikan |
| v2.4 | 15 Des 2026 | Team | Kategori pengeluaran menjadi 16 kategori tetap yang tidak bisa ditambah, diubah, atau dihapus |
| v2.5 | 15 Des 2026 | Team | Mencatat transaksi bertahap: pilih kategori, pop-up nominal dengan keypad kalkulator, lalu pop-up sumber dana |
| v2.6 | 15 Des 2026 | Team | Menambah bajet bertahap: pilih kategori, lalu pop-up isian sumber dana, batas, periode, Ulangi, dan Mode harian |
| v2.7 | 15 Des 2026 | Team | Tambah aset dan langganan bertahap (FR-003, FR-015, alur 6.1). Bagian baru Part 3: route dan alur bertahap, desain UI final, keputusan teknis, daftar dokumen, status, dan urutan fase untuk anggota tim |
| v2.8 | 15 Des 2026 | Team | Login satu langkah: dua checkbox persetujuan diganti pemberitahuan "Dengan melanjutkan…" dengan tautan Ketentuan Layanan dan Kebijakan Privasi (FR-002, alur 6.1, route login) |
| v2.9 | 16 Des 2026 | Team | Multi-bajet bernama per kategori (FR-013, alur 6.2); tagihan belum dibayar & aksi Bayar dipindah ke Beranda lewat switcher `Aset | Tagihan` (FR-031); tambah aset 2 langkah langsung ke Detail aset baru untuk Tambah kantong (FR-003, alur 6.1); Aktivitas dilengkapi dropdown Tahun/Bulan, ikon Laporan & Filter di panel putih, serta badge streak ringkas di kanan atas Laporan (FR-011, FR-019, FR-023); modal sheet 80% untuk semua panel pilih kategori |
| v2.10 | 17 Des 2026 | Team | Tambah pintasan catat transaksi via suara (Mikrofon) dan foto/galeri struk (Kamera) di header pop-up Catat transaksi sebelah kiri tombol X merah cancel (FR-009, FR-038, FR-039, alur 6.3); tambah izin `RECORD_AUDIO`; pindahkan scan struk otomatis ke In Scope |
| v2.11 | 17 Des 2026 | Team | Pindahkan Streak ke header **Lainnya** sebagai Glass Streak Strip (`MoreViewModel`, FR-023); tambah pop-up konfirmasi Logout (FR-022); seragamkan seluruh dialog/pop-up menjadi bottom sheet solid Ease-In/Ease-Out (`StepBottomSheet`); dokumentasikan alur `AppIntroScreen` berbasis sesi, navigasi Split Pill + dengan Radial Bloom, serta kontrak async tombol simpan morph loading → ceklis hijau untuk Fase 4 |
| v2.12 | 19 Des 2026 | Team | Tambah kategori tetap **Transfer** (17 kategori pengeluaran, terurut dari paling sering digunakan dengan Lainnya terakhir) serta 6 kategori tetap **Pemasukan** (Gaji, Transfer, Investasi, Bunga, Cashback, Pemasukan Lainnya) dengan alur catat pemasukan bertahap yang sama seperti pengeluaran (FR-007, FR-012, DECISIONS §8–§9) |
| v2.13 | 21 Des 2026 | Team | Kategori kustom: pengguna menambah kategori dari kartu **+ Baru** di Catat transaksi (nama ≤ 20 karakter + gambar dari ikon kategori bawaan), tampil sebelum Lainnya di semua pilihan kategori (FR-012); ikon 3D di grid kategori diperbesar dari 28 ke 36 |
| v2.14 | 21 Des 2026 | Team | Halaman Kategori menjadi grid gabungan pengeluaran & pemasukan yang bisa diatur urutannya dengan tahan-geser; urutan dipakai di semua Pilih kategori (FR-012) |
| v2.15 | 22 Des 2026 | Team | Backup (FR-024, setelah V1) memakai Firebase per akun Google, bukan Google Drive; backup otomatis Android dimatikan |
| v2.16 | 22 Des 2026 | Team | Tanya RupiKu menjawab pertanyaan bebas seputar keuangan pengguna dan RupiKu, hanya aktif saat online, dan hanya membaca aset yang diizinkan pengguna (FR-017, FR-034, FR-035) |
| v2.17 | 26 Des 2026 | Team | Halaman konfirmasi wajib untuk semua cara mencatat (FR-009, FR-038, FR-039); mode tanpa akun (FR-001); **+ Baru** juga di Bajet baru (FR-012) |
| v2.18 | 26 Des 2026 | Team | Satu pengeluaran memotong satu bajet pilihan (FR-006); barang struk bisa dirinci dan disimpan (FR-009); pemasukan pertama sebelum ada aset (FR-007); hapus aset beserta catatannya; **+ Baru** dihapus dari Bajet baru (FR-012) |
| v2.19 | 28 Des 2026 | Team | Pilih bajet sebelum nominal untuk kategori yang punya bajet (FR-006); tanpa aset, semua jenis transaksi meminta tambah aset dulu (FR-007); jenis transaksi tidak bisa diganti di halaman konfirmasi dan Ubah transaksi |

