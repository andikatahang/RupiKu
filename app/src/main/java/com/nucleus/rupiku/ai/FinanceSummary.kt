package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import java.time.LocalDate

/** Semua nama di sini berupa kode dari [NameMask] atau label kategori bawaan. */
data class PocketSummary(val name: String, val balance: Long)

data class AssetSummary(val name: String, val balance: Long, val unallocated: Long, val pockets: List<PocketSummary>)

data class MonthSummary(
    val label: String,
    val income: List<Pair<String, Long>>,
    val expense: List<Pair<String, Long>>,
)

data class BudgetSummary(
    val category: String,
    val period: String,
    val snapshot: BudgetSnapshot,
    val endDate: LocalDate,
)

data class BillSummary(val category: String, val amount: Long, val dueDate: LocalDate)

/** Hanya memuat aset yang diizinkan pengguna; sisanya cukup dihitung jumlahnya. */
data class FinanceSummary(
    val today: LocalDate,
    val assets: List<AssetSummary>,
    val closedAssets: Int,
    val spentToday: Long,
    /** Bulan ini, lalu bulan lalu. */
    val months: List<MonthSummary>,
    val budgets: List<BudgetSummary>,
    val closedBudgets: Int,
    val unpaidBills: List<BillSummary>,
)

internal fun FinanceSummary.toPromptText(): String = buildList {
    add("Hari ini: ${IndoDate.withDay(today)} ${today.year}")
    if (closedAssets > 0) add("Aset yang tidak diizinkan dibaca: $closedAssets")
    if (assets.isEmpty()) {
        add("Tidak ada data keuangan yang boleh dibaca.")
        return@buildList
    }
    add("Total saldo: ${assets.sumOf { it.balance }.toRupiah()}")
    assets.forEach { asset ->
        val pockets = asset.pockets.joinToString("") { ", ${it.name} ${it.balance.toRupiah()}" }
        add("${asset.name}: ${asset.balance.toRupiah()} (tak dialokasikan ${asset.unallocated.toRupiah()}$pockets)")
    }
    add("Pengeluaran hari ini: ${spentToday.toRupiah()}")
    months.forEach { month ->
        add("Pemasukan ${month.label}: ${month.income.totals()}")
        add("Pengeluaran ${month.label}: ${month.expense.totals()}")
    }
    budgets.forEach { add(it.toPromptText()) }
    if (budgets.isEmpty()) add("Tidak ada bajet aktif yang bisa dibaca.")
    if (closedBudgets > 0) add("Bajet yang tidak ditampilkan karena memakai aset tanpa izin: $closedBudgets")
    unpaidBills.forEach {
        add("Tagihan belum dibayar: ${it.category} ${it.amount.toRupiah()}, jatuh tempo ${IndoDate.full(it.dueDate)}")
    }
    if (unpaidBills.isEmpty()) add("Tidak ada tagihan belum dibayar bulan ini.")
}.joinToString("\n")

private fun BudgetSummary.toPromptText(): String = with(snapshot) {
    val left = limit - used
    val state = if (left < 0) {
        "melebihi batas ${(-left).toRupiah()}"
    } else {
        "sisa ${left.toRupiah()}, terpakai ${formatPercent(BudgetCalculator.usedPercent(used, limit))}, " +
            "jatah harian ${BudgetCalculator.dailyAllowance(left, remainingDays).toRupiah()}"
    }
    "Bajet $category (${period.lowercase()}, sampai ${IndoDate.full(endDate)}): " +
        "batas ${limit.toRupiah()}, terpakai ${used.toRupiah()}, $state"
}

private fun List<Pair<String, Long>>.totals(): String {
    if (isEmpty()) return "belum ada"
    return "total ${sumOf { it.second }.toRupiah()} (${joinToString { "${it.first} ${it.second.toRupiah()}" }})"
}
