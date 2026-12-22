package com.nucleus.rupiku.ui.category

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.moved
import com.nucleus.rupiku.ui.components.DataLoadStatus

/**
 * Grid gabungan halaman Kategori: semua kategori pengeluaran dan pemasukan dalam satu urutan yang bisa digeser.
 * [usage] = total transaksi bulan ini per kunci kategori.
 */
data class CategoryUiState(
    val items: List<Category>,
    val usage: Map<String, Long> = emptyMap(),
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
    val message: String? = null,
) {
    fun isLocked(category: Category): Boolean = category in Category.lockedLast
    fun amountOf(category: Category): Long = usage[category.key] ?: 0L
}

sealed interface CategoryEvent {
    data class Moved(val from: Int, val to: Int) : CategoryEvent
    data object Reset : CategoryEvent
    data object RetryClicked : CategoryEvent
    data object MessageShown : CategoryEvent
}

fun CategoryUiState.reduce(event: CategoryEvent): CategoryUiState = when (event) {
    is CategoryEvent.Moved -> copy(items = items.moved(event.from, event.to))
    CategoryEvent.Reset -> copy(items = Category.orderable(items.filter { it.isCustom }))
    CategoryEvent.MessageShown -> copy(message = null)
    CategoryEvent.RetryClicked -> this
}
