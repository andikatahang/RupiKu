package com.nucleus.rupiku.ui.model

import com.nucleus.rupiku.domain.FundSource

const val UNALLOCATED = "Tak dialokasikan"

data class FundSourceOption(val source: FundSource, val name: String, val balance: Long)

/** Pilihan sumber dana satu aset: semua kantong, lalu Tak dialokasikan jika ada saldonya atau aset tanpa kantong. */
fun AssetUi.fundSourceOptions(): List<FundSourceOption> {
    val pocketOptions = pockets.map { FundSourceOption(FundSource(id, it.id), it.name, it.balance) }
    val showUnallocated = pockets.isEmpty() || unallocated > 0
    return if (showUnallocated) pocketOptions + FundSourceOption(FundSource(id, null), UNALLOCATED, unallocated) else pocketOptions
}

fun List<AssetUi>.optionOf(source: FundSource): FundSourceOption? {
    val asset = firstOrNull { it.id == source.assetId } ?: return null
    if (source.pocketId == null) return FundSourceOption(source, UNALLOCATED, asset.unallocated)
    return asset.pockets.firstOrNull { it.id == source.pocketId }?.let { FundSourceOption(source, it.name, it.balance) }
}

fun List<AssetUi>.available(source: FundSource): Long = optionOf(source)?.balance ?: 0L

fun List<AssetUi>.labelOf(source: FundSource): String {
    val asset = firstOrNull { it.id == source.assetId } ?: return ""
    val option = optionOf(source) ?: return ""
    return "${asset.name} · ${option.name}"
}

/** Sisa saldo yang belum masuk kantong; minus berarti kantong melebihi saldo aset (FR-004). */
fun allocationRemainder(total: Long, pockets: List<PocketDraft>): Long = total - pockets.sumOf { it.amount }
