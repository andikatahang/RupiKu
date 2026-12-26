package com.nucleus.rupiku.domain

import androidx.annotation.DrawableRes
import com.nucleus.rupiku.R

/** Alasan nama kategori kustom ditolak. */
enum class CustomCategoryNameError { EMPTY, TOO_LONG, TAKEN }

/**
 * Kategori transaksi (DECISIONS §8): 17 bawaan pengeluaran dan 6 bawaan pemasukan, ditambah kategori
 * kustom buatan pengguna yang meminjam salah satu ikon bawaan. Kategori pengeluaran bawaan diurutkan dari
 * yang paling sering dipakai; Lainnya / Pemasukan Lainnya selalu terakhir.
 */
data class Category(
    val key: String,
    val label: String,
    @param:DrawableRes val iconRes: Int,
    val forExpense: Boolean = true,
    val forIncome: Boolean = false,
    val isCustom: Boolean = false,
) {
    companion object {
        const val MAX_CUSTOM_NAME = 20
        private const val CUSTOM_PREFIX = "custom_"

        // Kategori pengeluaran (17, terurut dari paling sering digunakan; TRANSFER juga dipakai pemasukan)
        val MAKANAN = Category("makanan", "Makanan", R.drawable.ic_cat_makanan)
        val MINUMAN = Category("minuman", "Minuman", R.drawable.ic_cat_minuman)
        val TRANSPORTASI = Category("transportasi", "Transportasi", R.drawable.ic_cat_transportasi)
        val TRANSFER = Category("transfer", "Transfer", R.drawable.ic_cat_transfer, forExpense = true, forIncome = true)
        val BELANJA = Category("belanja", "Belanja", R.drawable.ic_cat_belanja)
        val PULSA_INTERNET = Category("pulsa_internet", "Pulsa & Internet", R.drawable.ic_cat_pulsa_internet)
        val KEBUTUHAN_PRIBADI = Category("kebutuhan_pribadi", "Kebutuhan Pribadi", R.drawable.ic_cat_kebutuhan_pribadi)
        val HIBURAN = Category("hiburan", "Hiburan", R.drawable.ic_cat_hiburan)
        val LANGGANAN = Category("langganan", "Langganan", R.drawable.ic_cat_langganan)
        val LISTRIK = Category("listrik", "Listrik", R.drawable.ic_cat_listrik)
        val AIR = Category("air", "Air", R.drawable.ic_cat_air)
        val KESEHATAN = Category("kesehatan", "Kesehatan", R.drawable.ic_cat_kesehatan)
        val PENDIDIKAN = Category("pendidikan", "Pendidikan", R.drawable.ic_cat_pendidikan)
        val SEWA = Category("sewa", "Sewa", R.drawable.ic_cat_sewa)
        val KELUARGA = Category("keluarga", "Keluarga", R.drawable.ic_cat_keluarga)
        val HADIAH = Category("hadiah", "Hadiah", R.drawable.ic_cat_hadiah)
        val LAINNYA = Category("lainnya", "Lainnya", R.drawable.ic_cat_lainnya)

        // Kategori khusus pemasukan
        val GAJI = Category("gaji", "Gaji", R.drawable.ic_cat_gaji, forExpense = false, forIncome = true)
        val INVESTASI = Category("investasi", "Investasi", R.drawable.ic_cat_investasi, forExpense = false, forIncome = true)
        val BUNGA = Category("bunga", "Bunga", R.drawable.ic_cat_bunga, forExpense = false, forIncome = true)
        val CASHBACK = Category("cashback", "Cashback", R.drawable.ic_cat_cashback, forExpense = false, forIncome = true)
        val PEMASUKAN_LAINNYA = Category(
            "pemasukan_lainnya", "Pemasukan Lainnya", R.drawable.ic_cat_pemasukan_lainnya, forExpense = false, forIncome = true,
        )

        /** Semua 22 kategori bawaan. */
        val entries: List<Category> = listOf(
            MAKANAN, MINUMAN, TRANSPORTASI, TRANSFER, BELANJA, PULSA_INTERNET, KEBUTUHAN_PRIBADI, HIBURAN, LANGGANAN,
            LISTRIK, AIR, KESEHATAN, PENDIDIKAN, SEWA, KELUARGA, HADIAH, LAINNYA,
            GAJI, INVESTASI, BUNGA, CASHBACK, PEMASUKAN_LAINNYA,
        )
        val expenseEntries: List<Category> = entries.filter { it.forExpense }
        val incomeEntries: List<Category> = listOf(GAJI, TRANSFER, INVESTASI, BUNGA, CASHBACK, PEMASUKAN_LAINNYA)

        /** Pilihan gambar kategori kustom: ikon ke-22 kategori bawaan. */
        val iconChoices: List<Category> get() = entries

        /** Selalu di posisi terakhir dan tidak bisa digeser di halaman Kategori. */
        val lockedLast: List<Category> = listOf(LAINNYA, PEMASUKAN_LAINNYA)

        /**
         * Urutan bawaan grid gabungan di halaman Kategori: pengeluaran, pemasukan khusus, kategori kustom,
         * lalu Lainnya dan Pemasukan Lainnya. Transfer hanya muncul sekali.
         */
        fun orderable(custom: List<Category>): List<Category> =
            (entries - lockedLast.toSet()) + custom + lockedLast

        /**
         * Kategori bawaan untuk [type] dengan kategori kustom jenis itu disisipkan sebelum kategori terakhir (Lainnya),
         * lalu diurutkan sesuai [order] (kunci kategori dari halaman Kategori) jika ada.
         */
        fun forType(
            type: TransactionType,
            custom: List<Category> = emptyList(),
            order: List<String> = emptyList(),
        ): List<Category> {
            val base = when (type) {
                TransactionType.EXPENSE -> expenseEntries
                TransactionType.INCOME -> incomeEntries
                TransactionType.TRANSFER -> return emptyList()
            }
            val extra = custom.filter { if (type == TransactionType.EXPENSE) it.forExpense else it.forIncome }
            return (base.dropLast(1) + extra + base.last()).sortedByOrder(order)
        }

        /** Semua kategori yang namanya sudah terpakai, apa pun jenisnya. */
        fun all(custom: List<Category>): List<Category> = entries + custom

        fun fromKey(key: String, custom: List<Category> = emptyList()): Category? =
            (entries + custom).firstOrNull { it.key == key }

        fun custom(id: Long, label: String, icon: Category, type: TransactionType): Category = Category(
            key = "$CUSTOM_PREFIX$id",
            label = label.trim(),
            iconRes = icon.iconRes,
            forExpense = type == TransactionType.EXPENSE,
            forIncome = type == TransactionType.INCOME,
            isCustom = true,
        )

        /** Null jika [name] boleh dipakai; nama dibandingkan tanpa spasi tepi dan tanpa membedakan huruf besar. */
        fun validateCustomName(name: String, existing: List<Category>): CustomCategoryNameError? {
            val trimmed = name.trim()
            return when {
                trimmed.isEmpty() -> CustomCategoryNameError.EMPTY
                trimmed.length > MAX_CUSTOM_NAME -> CustomCategoryNameError.TOO_LONG
                existing.any { it.label.equals(trimmed, ignoreCase = true) } -> CustomCategoryNameError.TAKEN
                else -> null
            }
        }
    }
}
