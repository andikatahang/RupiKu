package com.nucleus.rupiku.domain

/**
 * Mengurutkan kategori sesuai [order] (kunci kategori). Kategori yang belum ada di [order] (mis. kategori kustom baru)
 * menyusul di belakang dengan urutan bawaannya, dan [Category.lockedLast] selalu paling akhir.
 */
fun List<Category>.sortedByOrder(order: List<String>): List<Category> {
    if (order.isEmpty()) return this
    val rank = order.withIndex().associate { (index, key) -> key to index }
    val (locked, movable) = partition { it in Category.lockedLast }
    return movable.sortedBy { rank[it.key] ?: Int.MAX_VALUE } + locked
}

/** Memindahkan kartu [from] ke posisi [to]; tidak berubah jika indeks tidak sah atau menyentuh kategori terkunci. */
fun List<Category>.moved(from: Int, to: Int): List<Category> {
    val valid = from in indices && to in indices && from != to &&
        this[from] !in Category.lockedLast && this[to] !in Category.lockedLast
    if (!valid) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}
