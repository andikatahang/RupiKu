package com.nucleus.rupiku.domain

enum class TransactionType(val label: String) {
    EXPENSE("Pengeluaran"),
    INCOME("Pemasukan"),
    TRANSFER("Pindah dana"),
}
