package com.nucleus.rupiku.ui.sample

import androidx.compose.runtime.mutableStateListOf
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType

/** Kategori kustom buatan pengguna dan urutan kategori, disimpan di memori untuk Fase 1 (tabel Room menyusul di Fase 2). */
object SampleCategoryStore {
    val items = mutableStateListOf<Category>()
    private var nextId = 1L

    /** Urutan kunci kategori dari halaman Kategori; kosong berarti urutan bawaan. */
    val order = mutableStateListOf<String>()

    fun add(name: String, icon: Category, type: TransactionType): Category =
        Category.custom(nextId++, name, icon, type).also { items.add(it) }

    fun saveOrder(keys: List<String>) {
        order.clear()
        order.addAll(keys)
    }
}
