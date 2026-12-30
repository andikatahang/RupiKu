package com.nucleus.rupiku.data.repository

import androidx.room.withTransaction
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.budget.LimitType
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

class RoomAssetRepository(
    private val db: RupiKuDatabase,
    private val ledger: BalanceLedger,
    /** Dipanggil setelah aset terhapus, dengan foto struk yang sudah tidak punya transaksi. */
    private val onAssetDeleted: (assetId: Long, photos: List<String>) -> Unit = { _, _ -> },
) : AssetRepository {
    override fun observeAssets(): Flow<List<AssetWithPockets>> = db.assetDao().observeWithPockets()

    override suspend fun addAsset(name: String, provider: String, source: String, balance: Long): Long {
        require(name.isNotBlank()) { "Nama aset kosong" }
        require(balance >= 0) { "Saldo aset minus" }
        require(source in SOURCES) { "Sumber aset tidak dikenal: $source" }
        return db.assetDao().insert(
            AssetEntity(name = name.trim(), provider = provider, source = source, balance = balance),
        )
    }

    override suspend fun renameAsset(assetId: Long, name: String) {
        val trimmed = name.trim()
        require(trimmed.isNotBlank()) { "Nama aset kosong" }
        db.assetDao().updateName(assetId, trimmed)
    }

    override suspend fun savePockets(assetId: Long, pockets: List<PocketInput>) {
        require(pockets.all { it.name.isNotBlank() }) { "Nama kantong kosong" }
        require(pockets.all { it.balance >= 0 }) { "Saldo kantong minus" }
        val keptIds = pockets.mapNotNull { it.id }
        require(keptIds.size == keptIds.toSet().size) { "Id kantong ganda" }

        db.withTransaction {
            val existing = db.pocketDao().getByAsset(assetId)
            val existingIds = existing.map { it.id }.toSet()
            check(existingIds.containsAll(keptIds)) { "Ada kantong yang bukan milik aset $assetId" }

            existing.filter { it.id !in keptIds }.forEach { pocket ->
                db.transactionDao().clearPocketReferences(pocket.id)
                db.budgetDao().clearSourcePocket(pocket.id)
                db.subscriptionDao().clearPocketReferences(pocket.id)
                db.pocketDao().delete(pocket)
            }
            pockets.forEach {
                val entity = PocketEntity(assetId = assetId, name = it.name.trim(), balance = it.balance)
                if (it.id == null) db.pocketDao().insert(entity) else db.pocketDao().update(entity.copy(id = it.id))
            }
            ledger.requireValid(assetId)
        }
    }

    override suspend fun usageOf(assetId: Long) = db.withTransaction {
        AssetUsage(db.transactionDao().countByAsset(assetId), db.subscriptionDao().getByAsset(assetId).size)
    }

    override suspend fun deleteAsset(assetId: Long) {
        val photos = db.withTransaction {
            val asset = db.assetDao().getById(assetId) ?: return@withTransaction null
            db.budgetDao().getBySourceAsset(assetId).forEach { budget ->
                // Bajet persentase butuh saldo sumber; batas periode ini dibekukan menjadi Rupiah.
                val isValue = budget.limitType == LimitType.VALUE
                db.budgetDao().update(
                    budget.copy(
                        sourceAssetId = null,
                        sourcePocketId = null,
                        limitType = LimitType.RUPIAH,
                        limitValue = if (isValue) BigDecimal(budget.limitAmount) else budget.limitValue,
                    ),
                )
            }
            val history = db.transactionDao().getByAsset(assetId)
            db.transactionDao().delete(history)
            db.subscriptionDao().delete(db.subscriptionDao().getByAsset(assetId))
            db.assetDao().delete(asset)
            history.mapNotNull { it.receiptUri }
        } ?: return
        onAssetDeleted(assetId, photos)
    }

    override suspend fun balanceOf(source: FundSource): Long = db.withTransaction {
        val asset = checkNotNull(db.assetDao().getById(source.assetId)) { "Aset ${source.assetId} tidak ada" }
        val pockets = db.pocketDao().getByAsset(source.assetId)
        if (source.pocketId == null) {
            AssetWithPockets(asset, pockets).unallocated
        } else {
            checkNotNull(pockets.firstOrNull { it.id == source.pocketId }) {
                "Kantong ${source.pocketId} bukan milik aset ${source.assetId}"
            }.balance
        }
    }

    private companion object {
        val SOURCES = setOf(AssetEntity.SOURCE_BANK, AssetEntity.SOURCE_EWALLET, AssetEntity.SOURCE_CASH)
    }
}
