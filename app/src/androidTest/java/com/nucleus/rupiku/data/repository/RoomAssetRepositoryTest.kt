package com.nucleus.rupiku.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.balance.InsufficientBalanceException
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RoomAssetRepositoryTest {
    private lateinit var db: RupiKuDatabase
    private lateinit var repository: AssetRepository
    private var bca = 0L
    private var utama = 0L
    private var jajan = 0L

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RupiKuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomAssetRepository(db, BalanceLedger(db))
        bca = repository.addAsset("BCA", "BCA", AssetEntity.SOURCE_BANK, 5_000_000L)
        repository.savePockets(
            bca,
            listOf(PocketInput(null, "Utama", 500_000L), PocketInput(null, "Jajan", 200_000L)),
        )
        val pockets = db.pocketDao().getByAsset(bca)
        utama = pockets[0].id
        jajan = pockets[1].id
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun addAssetReturnsIdWithEverythingUnallocated() = runTest {
        val id = repository.addAsset("  Dompet ", "Tunai", AssetEntity.SOURCE_CASH, 0L)

        val added = repository.observeAssets().first().single { it.asset.id == id }
        assertEquals(AssetEntity(id, "Dompet", "Tunai", AssetEntity.SOURCE_CASH, 0L), added.asset)
        assertTrue(added.pockets.isEmpty())
        assertEquals(0L, added.unallocated)
        assertEquals(4_300_000L, repository.balanceOf(FundSource(bca, null)))
    }

    @Test
    fun addAssetRejectsInvalidInput() = runTest {
        assertFails<IllegalArgumentException> { repository.addAsset(" ", "BCA", AssetEntity.SOURCE_BANK, 1L) }
        assertFails<IllegalArgumentException> { repository.addAsset("A", "BCA", AssetEntity.SOURCE_BANK, -1L) }
        assertFails<IllegalArgumentException> { repository.addAsset("A", "BCA", "KRIPTO", 1L) }

        assertEquals(1, db.assetDao().getAll().size)
    }

    @Test
    fun savePocketsAddsChangesAndDeletesWithoutChangingAssetBalance() = runTest {
        repository.savePockets(
            bca,
            listOf(PocketInput(utama, " Harian ", 800_000L), PocketInput(null, "Tabungan", 1_000_000L)),
        )

        val saved = repository.observeAssets().first().single()
        assertEquals(5_000_000L, saved.asset.balance)
        assertEquals(listOf("Harian" to 800_000L, "Tabungan" to 1_000_000L), saved.pockets.map { it.name to it.balance })
        assertEquals(utama, saved.pockets[0].id)
        assertEquals(3_200_000L, saved.unallocated)
    }

    @Test
    fun deletedPocketBalanceReturnsToUnallocated() = runTest {
        repository.savePockets(bca, listOf(PocketInput(utama, "Utama", 500_000L)))

        assertEquals(4_500_000L, repository.balanceOf(FundSource(bca, null)))
        assertEquals(500_000L, repository.balanceOf(FundSource(bca, utama)))
    }

    @Test
    fun observeAssetsEmitsAfterSavePockets() = runTest {
        val emissions = repository.observeAssets().produceIn(backgroundScope)
        assertEquals(4_300_000L, emissions.receive().single().unallocated)

        repository.savePockets(bca, emptyList())

        val updated = emissions.receive().single()
        assertTrue(updated.pockets.isEmpty())
        assertEquals(5_000_000L, updated.unallocated)
    }

    @Test
    fun deletedPocketIsClearedFromReferences() = runTest {
        val refs = insertReferences()

        repository.savePockets(bca, listOf(PocketInput(utama, "Utama", 500_000L)))

        val tx = db.transactionDao().getById(refs.transaction)!!
        assertEquals(null, tx.pocketId)
        assertEquals(utama, tx.toPocketId)
        assertEquals(null, db.budgetDao().getById(refs.budget)!!.sourcePocketId)
        assertEquals(null, db.subscriptionDao().getById(refs.subscription)!!.pocketId)
    }

    @Test
    fun deletingAssetRemovesItsRecordsButKeepsOtherAssetsAndBudgets() = runTest {
        val deleted = mutableListOf<Pair<Long, List<String>>>()
        val repository = RoomAssetRepository(db, BalanceLedger(db)) { id, photos -> deleted += id to photos }
        val refs = insertReferences()
        val gopay = repository.addAsset("GoPay", "GoPay", AssetEntity.SOURCE_EWALLET, 300_000L)
        val template = db.transactionDao().getById(refs.transaction)!!
        // Pindah dana masuk ke BCA ikut terhapus; pengeluaran GoPay tetap.
        db.transactionDao().insert(
            template.copy(id = 0, assetId = gopay, pocketId = null, toAssetId = bca, toPocketId = jajan, receiptUri = "receipts/a.jpg"),
        )
        val kept = db.transactionDao().insert(
            template.copy(
                id = 0, type = TransactionType.EXPENSE, category = "makanan",
                assetId = gopay, pocketId = null, toAssetId = null, toPocketId = null,
            ),
        )
        db.budgetDao().update(
            db.budgetDao().getById(refs.budget)!!.copy(limitType = LimitType.VALUE, limitValue = BigDecimal("0.5"), limitAmount = 70_000L),
        )
        assertEquals(AssetUsage(transactions = 2, bills = 1), repository.usageOf(bca))

        repository.deleteAsset(bca)

        assertEquals(listOf(gopay to 300_000L), db.assetDao().getAll().map { it.id to it.balance })
        assertTrue(db.pocketDao().getAll().isEmpty())
        assertEquals(listOf(kept), db.transactionDao().getAll().map { it.id })
        assertTrue(db.subscriptionDao().getAll().isEmpty())
        val budget = db.budgetDao().getById(refs.budget)!!
        assertEquals(listOf(null, null, LimitType.RUPIAH, 70_000L), listOf(budget.sourceAssetId, budget.sourcePocketId, budget.limitType, budget.limitAmount))
        assertEquals(0, budget.limitValue.compareTo(BigDecimal(70_000)))
        assertEquals(listOf(bca to listOf("receipts/a.jpg")), deleted)

        repository.deleteAsset(bca)
        assertEquals(1, deleted.size)
    }

    @Test
    fun pocketTotalOverAssetBalanceChangesNothing() = runTest {
        assertRejected<InsufficientBalanceException>(
            listOf(PocketInput(utama, "Harian", 4_000_000L), PocketInput(null, "Baru", 1_000_001L)),
        )
    }

    @Test
    fun invalidPocketInputChangesNothing() = runTest {
        assertRejected<IllegalArgumentException>(listOf(PocketInput(utama, "  ", 1L)))
        assertRejected<IllegalArgumentException>(listOf(PocketInput(utama, "Utama", -1L)))
        assertRejected<IllegalArgumentException>(
            listOf(PocketInput(utama, "A", 1L), PocketInput(utama, "B", 1L)),
        )
    }

    @Test
    fun pocketOfAnotherAssetIsRejected() = runTest {
        val gopay = repository.addAsset("GoPay", "GoPay", AssetEntity.SOURCE_EWALLET, 300_000L)
        repository.savePockets(gopay, listOf(PocketInput(null, "Ojek", 100_000L)))
        val ojek = db.pocketDao().getByAsset(gopay).single()

        assertRejected<IllegalStateException>(listOf(PocketInput(ojek.id, "Curian", 1L)))

        assertEquals(listOf(ojek), db.pocketDao().getByAsset(gopay))
        assertFails<IllegalStateException> { repository.balanceOf(FundSource(bca, ojek.id)) }
    }

    @Test
    fun missingAssetOrPocketIsNotZero() = runTest {
        assertFails<IllegalStateException> { repository.balanceOf(FundSource(999L, null)) }
        assertFails<IllegalStateException> { repository.balanceOf(FundSource(bca, 999L)) }
        assertFails<IllegalStateException> { repository.savePockets(999L, emptyList()) }
    }

    private class References(val transaction: Long, val budget: Long, val subscription: Long)

    /** Semuanya menunjuk Jajan, kecuali tujuan pindah dana yang menunjuk Utama. */
    private suspend fun insertReferences(): References {
        val date = LocalDate.of(2026, 12, 22)
        return References(
            transaction = db.transactionDao().insert(
                TransactionEntity(
                    type = TransactionType.TRANSFER,
                    amount = 1L,
                    date = date,
                    recordedAt = 0L,
                    note = "",
                    category = null,
                    assetId = bca,
                    pocketId = jajan,
                    toAssetId = bca,
                    toPocketId = utama,
                ),
            ),
            budget = db.budgetDao().insert(
                BudgetEntity(
                    name = "Makan",
                    category = "MAKAN",
                    sourceAssetId = bca,
                    sourcePocketId = jajan,
                    limitType = LimitType.RUPIAH,
                    limitValue = BigDecimal("100000"),
                    limitAmount = 100_000L,
                    period = BudgetPeriodType.MONTHLY,
                    repeat = true,
                    dailyMode = false,
                    startDate = date,
                    endDate = date,
                ),
            ),
            subscription = db.subscriptionDao().insert(
                SubscriptionEntity(
                    name = "Spotify",
                    amount = 55_000L,
                    period = BillingPeriod.MONTHLY,
                    dueDay = 22,
                    nextDueDate = date,
                    category = "HIBURAN",
                    assetId = bca,
                    pocketId = jajan,
                ),
            ),
        )
    }

    /** Ditolak tanpa mengubah aset, kantong, maupun referensi ke kantong yang akan terhapus. */
    private suspend inline fun <reified E : Exception> assertRejected(pockets: List<PocketInput>) {
        insertReferences()
        val before = snapshot()

        assertFails<E> { repository.savePockets(bca, pockets) }

        assertEquals(before, snapshot())
    }

    private suspend fun snapshot() = listOf(
        db.assetDao().getById(bca),
        db.pocketDao().getByAsset(bca),
        db.transactionDao().getAll(),
        db.budgetDao().getAll(),
        db.subscriptionDao().getAll(),
    )

    private inline fun <reified E : Exception> assertFails(block: () -> Unit) {
        val error = runCatching(block).exceptionOrNull()

        assertTrue("$error", error is E)
    }
}
