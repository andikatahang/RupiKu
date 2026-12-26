package com.nucleus.rupiku.data.repository

import androidx.room.withTransaction
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.balance.balanceDeltas
import com.nucleus.rupiku.data.balance.undo
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.db.entity.TransactionItemEntity
import com.nucleus.rupiku.domain.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

class RoomTransactionRepository(
    private val db: RupiKuDatabase,
    private val ledger: BalanceLedger,
    private val clock: Clock = Clock.systemDefaultZone(),
    /** Dipanggil dengan kategorinya setelah pengeluaran ditambah atau diubah (FR-032). */
    private val onExpenseSaved: (String) -> Unit = {},
) : TransactionRepository {
    private val dao = db.transactionDao()

    override fun observeRange(start: LocalDate, end: LocalDate) = dao.observeByMonth(start, end)

    override fun observeByAsset(assetId: Long) = dao.observeByAsset(assetId)

    override fun observeAvailableYears() = dao.observeAvailableYears()

    override fun observeRecordedDates(): Flow<List<LocalDate>> = dao.observeRecordedAt().map { millis ->
        millis.map { Instant.ofEpochMilli(it).atZone(clock.zone).toLocalDate() }.distinct()
    }

    override suspend fun getById(id: Long) = dao.getById(id)

    override suspend fun getItems(transactionId: Long) = dao.getItems(transactionId)

    override suspend fun add(transaction: TransactionEntity, items: List<TransactionItemEntity>): Long {
        validate(transaction, items)
        val id = db.withTransaction {
            ledger.applyDeltas(transaction.balanceDeltas())
            dao.insert(transaction.copy(id = 0, recordedAt = clock.millis())).also { insertItems(it, items) }
        }
        reportExpense(transaction)
        return id
    }

    override suspend fun update(transaction: TransactionEntity, items: List<TransactionItemEntity>?) {
        validate(transaction, items.orEmpty())
        db.withTransaction {
            val old = checkNotNull(dao.getById(transaction.id)) { "Transaksi ${transaction.id} tidak ada" }
            ledger.applyDeltas(old.balanceDeltas().undo() + transaction.balanceDeltas())
            dao.update(transaction.copy(recordedAt = old.recordedAt, inputSource = old.inputSource))
            if (items != null) {
                dao.deleteItems(transaction.id)
                insertItems(transaction.id, items)
            }
        }
        reportExpense(transaction)
    }

    private suspend fun insertItems(transactionId: Long, items: List<TransactionItemEntity>) =
        dao.insertItems(items.map { it.copy(id = 0, transactionId = transactionId) })

    private fun reportExpense(t: TransactionEntity) {
        if (t.type == TransactionType.EXPENSE) t.category?.let(onExpenseSaved)
    }

    override suspend fun delete(id: Long) = db.withTransaction {
        val old = dao.getById(id) ?: return@withTransaction
        ledger.applyDeltas(old.balanceDeltas().undo())
        dao.delete(old)
    }

    private fun validate(t: TransactionEntity, items: List<TransactionItemEntity>) {
        require(items.all { it.name.isNotBlank() && it.quantity > 0 && it.unitPrice > 0 }) { "Barang tidak lengkap" }
        require(t.amount > 0) { "Nominal harus lebih dari 0" }
        if (t.type == TransactionType.TRANSFER) {
            require(t.toAssetId != null && (t.toAssetId != t.assetId || t.toPocketId != t.pocketId)) {
                "Tujuan harus berbeda"
            }
            require(t.category == null) { "Pindah dana tidak punya kategori" }
        } else {
            require(!t.category.isNullOrBlank()) { "Kategori wajib diisi" }
            require(t.toAssetId == null && t.toPocketId == null) { "Hanya pindah dana yang punya tujuan" }
        }
    }
}
