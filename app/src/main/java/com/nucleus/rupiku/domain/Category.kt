package com.nucleus.rupiku.domain

import androidx.annotation.DrawableRes
import com.nucleus.rupiku.R

/** 16 kategori pengeluaran tetap (DECISIONS §8). Urutan enum = urutan tampil; Lainnya selalu terakhir. */
enum class Category(val key: String, val label: String, @param:DrawableRes val iconRes: Int) {
    MAKANAN("makanan", "Makanan", R.drawable.ic_cat_makanan),
    MINUMAN("minuman", "Minuman", R.drawable.ic_cat_minuman),
    TRANSPORTASI("transportasi", "Transportasi", R.drawable.ic_cat_transportasi),
    BELANJA("belanja", "Belanja", R.drawable.ic_cat_belanja),
    HIBURAN("hiburan", "Hiburan", R.drawable.ic_cat_hiburan),
    KESEHATAN("kesehatan", "Kesehatan", R.drawable.ic_cat_kesehatan),
    LISTRIK("listrik", "Listrik", R.drawable.ic_cat_listrik),
    AIR("air", "Air", R.drawable.ic_cat_air),
    PULSA_INTERNET("pulsa_internet", "Pulsa & Internet", R.drawable.ic_cat_pulsa_internet),
    SEWA("sewa", "Sewa", R.drawable.ic_cat_sewa),
    KEBUTUHAN_PRIBADI("kebutuhan_pribadi", "Kebutuhan Pribadi", R.drawable.ic_cat_kebutuhan_pribadi),
    LANGGANAN("langganan", "Langganan", R.drawable.ic_cat_langganan),
    PENDIDIKAN("pendidikan", "Pendidikan", R.drawable.ic_cat_pendidikan),
    KELUARGA("keluarga", "Keluarga", R.drawable.ic_cat_keluarga),
    HADIAH("hadiah", "Hadiah", R.drawable.ic_cat_hadiah),
    LAINNYA("lainnya", "Lainnya", R.drawable.ic_cat_lainnya);

    companion object {
        fun fromKey(key: String): Category? = entries.firstOrNull { it.key == key }
    }
}
