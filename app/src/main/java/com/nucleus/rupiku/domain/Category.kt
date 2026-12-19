package com.nucleus.rupiku.domain

import androidx.annotation.DrawableRes
import com.nucleus.rupiku.R

/**
 * Kategori tetap untuk pengeluaran (17) dan pemasukan (6) (DECISIONS §8).
 * Kategori pengeluaran diurutkan dari yang paling sering dipakai sehari-hari; Lainnya selalu terakhir.
 */
enum class Category(
    val key: String,
    val label: String,
    @param:DrawableRes val iconRes: Int,
    val forExpense: Boolean = true,
    val forIncome: Boolean = false,
) {
    // Kategori pengeluaran (17, terurut dari paling sering digunakan; TRANSFER juga dipakai pemasukan)
    MAKANAN("makanan", "Makanan", R.drawable.ic_cat_makanan),
    MINUMAN("minuman", "Minuman", R.drawable.ic_cat_minuman),
    TRANSPORTASI("transportasi", "Transportasi", R.drawable.ic_cat_transportasi),
    TRANSFER("transfer", "Transfer", R.drawable.ic_cat_transfer, forExpense = true, forIncome = true),
    BELANJA("belanja", "Belanja", R.drawable.ic_cat_belanja),
    PULSA_INTERNET("pulsa_internet", "Pulsa & Internet", R.drawable.ic_cat_pulsa_internet),
    KEBUTUHAN_PRIBADI("kebutuhan_pribadi", "Kebutuhan Pribadi", R.drawable.ic_cat_kebutuhan_pribadi),
    HIBURAN("hiburan", "Hiburan", R.drawable.ic_cat_hiburan),
    LANGGANAN("langganan", "Langganan", R.drawable.ic_cat_langganan),
    LISTRIK("listrik", "Listrik", R.drawable.ic_cat_listrik),
    AIR("air", "Air", R.drawable.ic_cat_air),
    KESEHATAN("kesehatan", "Kesehatan", R.drawable.ic_cat_kesehatan),
    PENDIDIKAN("pendidikan", "Pendidikan", R.drawable.ic_cat_pendidikan),
    SEWA("sewa", "Sewa", R.drawable.ic_cat_sewa),
    KELUARGA("keluarga", "Keluarga", R.drawable.ic_cat_keluarga),
    HADIAH("hadiah", "Hadiah", R.drawable.ic_cat_hadiah),
    LAINNYA("lainnya", "Lainnya", R.drawable.ic_cat_lainnya),

    // Kategori khusus pemasukan
    GAJI("gaji", "Gaji", R.drawable.ic_cat_gaji, forExpense = false, forIncome = true),
    INVESTASI("investasi", "Investasi", R.drawable.ic_cat_investasi, forExpense = false, forIncome = true),
    BUNGA("bunga", "Bunga", R.drawable.ic_cat_bunga, forExpense = false, forIncome = true),
    CASHBACK("cashback", "Cashback", R.drawable.ic_cat_cashback, forExpense = false, forIncome = true),
    PEMASUKAN_LAINNYA("pemasukan_lainnya", "Pemasukan Lainnya", R.drawable.ic_cat_pemasukan_lainnya, forExpense = false, forIncome = true);

    companion object {
        val expenseEntries: List<Category> = entries.filter { it.forExpense }
        val incomeEntries: List<Category> = listOf(GAJI, TRANSFER, INVESTASI, BUNGA, CASHBACK, PEMASUKAN_LAINNYA)

        fun forType(type: TransactionType): List<Category> = when (type) {
            TransactionType.EXPENSE -> expenseEntries
            TransactionType.INCOME -> incomeEntries
            TransactionType.TRANSFER -> emptyList()
        }

        fun fromKey(key: String): Category? = entries.firstOrNull { it.key == key }
    }
}
