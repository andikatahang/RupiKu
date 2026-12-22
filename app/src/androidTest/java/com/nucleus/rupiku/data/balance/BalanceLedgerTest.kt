package com.nucleus.rupiku.data.balance

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class BalanceLedgerTest {
    private lateinit var db: RupiKuDatabase
    private lateinit var ledger: BalanceLedger
    private var bca = 0L
    private var utama = 0L
    private var gopay = 0L

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RupiKuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ledger = BalanceLedger(db)
        bca = db.assetDao().insert(
            AssetEntity(name = "BCA", provider = "BCA", source = AssetEntity.SOURCE_BANK, balance = 5_000_000L),
        )
        utama = db.pocketDao().insert(PocketEntity(assetId = bca, name = "Utama", balance = 500_000L))
        gopay = db.assetDao().insert(
            AssetEntity(name = "GoPay", provider = "GoPay", source = AssetEntity.SOURCE_EWALLET, balance = 300_000L),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun expenseFromPocketLowersAssetAndPocket() = runTest {
        ledger.applyDeltas(tx(TransactionType.EXPENSE, 200_000L, bca, utama).balanceDeltas())

        assertBalances(bca = 4_800_000L, utama = 300_000L, gopay = 300_000L)
    }

    @Test
    fun incomeToPocketRaisesAssetAndPocket() = runTest {
        ledger.applyDeltas(tx(TransactionType.INCOME, 200_000L, bca, utama).balanceDeltas())

        assertBalances(bca = 5_200_000L, utama = 700_000L, gopay = 300_000L)
    }

    @Test
    fun expenseOverPocketIsRejected() = runTest {
        assertRejected(
            tx(TransactionType.EXPENSE, 600_000L, bca, utama).balanceDeltas(),
            source = FundSource(bca, utama),
            shortfall = 100_000L,
        )
    }

    @Test
    fun expenseOverUnallocatedIsRejected() = runTest {
        assertRejected(
            tx(TransactionType.EXPENSE, 4_500_001L, bca, null).balanceDeltas(),
            source = FundSource(bca, null),
            shortfall = 1L,
        )
    }

    @Test
    fun transferFromPocketToUnallocatedKeepsAssetBalance() = runTest {
        ledger.applyDeltas(
            tx(TransactionType.TRANSFER, 100_000L, bca, utama, toAssetId = bca).balanceDeltas(),
        )

        assertBalances(bca = 5_000_000L, utama = 400_000L, gopay = 300_000L)
    }

    @Test
    fun transferOverSourceBalanceRollsBackTarget() = runTest {
        val deltas = tx(TransactionType.TRANSFER, 400_000L, gopay, null, toAssetId = bca).balanceDeltas()

        assertRejected(deltas, source = FundSource(gopay, null), shortfall = 100_000L)
        // Dibalik supaya BCA sudah ditulis sebelum GoPay ditolak.
        assertRejected(deltas.reversed(), source = FundSource(gopay, null), shortfall = 100_000L)
    }

    @Test
    fun undoAndNewEffectAreCheckedOnlyAtTheEnd() = runTest {
        val old = tx(TransactionType.INCOME, 100_000L, gopay, null)
        ledger.applyDeltas(old.balanceDeltas())
        ledger.applyDeltas(tx(TransactionType.EXPENSE, 400_000L, gopay, null).balanceDeltas())

        ledger.applyDeltas(old.balanceDeltas().undo() + old.copy(amount = 150_000L).balanceDeltas())

        assertBalances(bca = 5_000_000L, utama = 500_000L, gopay = 50_000L)
    }

    @Test
    fun pocketOfAnotherAssetIsRejected() = runTest {
        val result = runCatching {
            ledger.applyDeltas(tx(TransactionType.EXPENSE, 100_000L, gopay, utama).balanceDeltas())
        }

        assertTrue(result.exceptionOrNull() is IllegalStateException)
        assertBalances(bca = 5_000_000L, utama = 500_000L, gopay = 300_000L)
    }

    private fun tx(type: TransactionType, amount: Long, assetId: Long, pocketId: Long?, toAssetId: Long? = null) =
        TransactionEntity(
            type = type,
            amount = amount,
            date = LocalDate.of(2026, 12, 22),
            recordedAt = 0L,
            note = "",
            category = null,
            assetId = assetId,
            pocketId = pocketId,
            toAssetId = toAssetId,
        )

    private suspend fun assertRejected(deltas: List<BalanceDelta>, source: FundSource, shortfall: Long) {
        val error = runCatching { ledger.applyDeltas(deltas) }.exceptionOrNull()

        assertTrue("$error", error is InsufficientBalanceException)
        error as InsufficientBalanceException
        assertEquals(source, error.source)
        assertEquals(shortfall, error.shortfall)
        assertBalances(bca = 5_000_000L, utama = 500_000L, gopay = 300_000L)
    }

    private suspend fun assertBalances(bca: Long, utama: Long, gopay: Long) {
        assertEquals("BCA", bca, db.assetDao().getById(this.bca)?.balance)
        assertEquals("Utama", utama, db.pocketDao().getById(this.utama)?.balance)
        assertEquals("GoPay", gopay, db.assetDao().getById(this.gopay)?.balance)
    }
}
