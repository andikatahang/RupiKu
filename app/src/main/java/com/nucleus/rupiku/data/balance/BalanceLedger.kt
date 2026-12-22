package com.nucleus.rupiku.data.balance

import androidx.room.withTransaction
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType

data class BalanceDelta(val source: FundSource, val amount: Long)

fun TransactionEntity.balanceDeltas(): List<BalanceDelta> {
    val from = FundSource(assetId, pocketId)
    return when (type) {
        TransactionType.EXPENSE -> listOf(BalanceDelta(from, -amount))
        TransactionType.INCOME -> listOf(BalanceDelta(from, amount))
        TransactionType.TRANSFER -> listOf(
            BalanceDelta(from, -amount),
            BalanceDelta(FundSource(requireNotNull(toAssetId), toPocketId), amount),
        )
    }
}

fun List<BalanceDelta>.undo(): List<BalanceDelta> = map { it.copy(amount = -it.amount) }

/** Satu-satunya jalan mengubah saldo karena transaksi (spec §4.3). */
class BalanceLedger(private val db: RupiKuDatabase) {
    suspend fun applyDeltas(deltas: List<BalanceDelta>) = db.withTransaction {
        deltas.groupBy { it.source.assetId }.forEach { (assetId, changes) ->
            val asset = checkNotNull(db.assetDao().getById(assetId)) { "Aset $assetId tidak ada" }
            db.assetDao().updateBalance(assetId, asset.balance + changes.sumOf { it.amount })
            changes.filter { it.source.pocketId != null }.groupBy { it.source.pocketId!! }.forEach { (pocketId, list) ->
                val pocket = checkNotNull(db.pocketDao().getById(pocketId)) { "Kantong $pocketId tidak ada" }
                check(pocket.assetId == assetId) { "Kantong $pocketId bukan milik aset $assetId" }
                db.pocketDao().updateBalance(pocketId, pocket.balance + list.sumOf { it.amount })
            }
            requireValid(assetId)
        }
    }

    /** Melempar exception (dan membatalkan transaksi Room) jika kantong atau Tak dialokasikan minus. */
    suspend fun requireValid(assetId: Long) {
        val pockets = db.pocketDao().getByAsset(assetId)
        pockets.firstOrNull { it.balance < 0 }?.let {
            throw InsufficientBalanceException(FundSource(assetId, it.id), -it.balance)
        }
        val unallocated = checkNotNull(db.assetDao().getById(assetId)).balance - pockets.sumOf { it.balance }
        if (unallocated < 0) throw InsufficientBalanceException(FundSource(assetId, null), -unallocated)
    }
}
