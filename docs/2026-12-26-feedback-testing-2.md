# FEEDBACK & TESTING PART 2

Diuji pemilik proyek di HP asli (Samsung A32, Android 11) tanpa kabel, dengan token App Check bersama.

**Lulus:** A1, A2, B3, B5, B6, B7, C1–C3, D1–D4, E1–E3.

**Lulus dengan catatan:**

- **B1:** kategori yang dipilih di halaman pengeluaran tidak bisa diubah di halaman konfirmasi.
- **B2:** setiap barang di struk ingin dirinci: nama produk, jumlah, dan harga.
- **B4:** keterangan dari suara kadang tidak to the point saat offline.
- **C:** hapus kategori kustom di halaman bajet. Kategori kustom hanya dibuat saat mencatat transaksi, karena setiap bajet sudah punya nama sendiri.

**Perbaikan:**

- **P1:** isian transaksi yang dibatalkan (X) muncul lagi saat memilih kategori lain.
- **P2:** suara atau foto tanpa sumber dana memakai dana Utama.
- **P3:** tombol batal yang membuang isian dan mencegah pop-up isian lama muncul kembali.
- **P4 (KRITIS):** dua bajet di kategori yang sama (Gocar dan Gojek) sama-sama terpotong oleh satu transaksi. Halaman konfirmasi harus menawarkan pilihan bajet, dan suara mengenali bajet dari nama dan kategorinya.
- **P5:** tombol hapus aset di Detail aset dengan peringatan; transaksi yang memakai aset itu ikut terhapus.
- **P6:** pemasukan awal tidak tercatat saat menambah aset pertama. Tanpa aset, pengguna hanya bisa mencatat pemasukan, menambah aset (default Rp0) dari langkah sumber dana, lalu kembali melanjutkan pemasukan. Aset dari Beranda tanpa nominal juga Rp0.
