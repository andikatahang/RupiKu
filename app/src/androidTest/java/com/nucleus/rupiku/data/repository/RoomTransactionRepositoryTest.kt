package com.nucleus.rupiku.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.balance.InsufficientBalanceException
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.db.entity.TransactionItemEntity
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class RoomTransactionRepositoryTest {
    private lateinit var db: RupiKuDatabase
    private lateinit var repository: TransactionRepository
    private var bca = 0L
    private var utama = 0L
    private var gopay = 0L

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RupiKuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = repositoryAt(NOW)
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
    fun addChangesBalanceAndStampsRecordedAt() = runTest {
        val id = repository.add(expense(200_000L).copy(id = 99L, recordedAt = 1L))

        assertBalances(bca = 4_800_000L, utama = 300_000L, gopay = 300_000L)
        assertEquals(expense(200_000L).copy(id = id, recordedAt = millis(NOW)), repository.getById(id))
        assertTrue(id != 99L)
    }

    @Test
    fun itemsAreSavedReplacedAndDeletedWithTheirTransaction() = runTest {
        fun item(name: String) = TransactionItemEntity(transactionId = 0, name = name, quantity = 2, unitPrice = 1_000L)
        val id = repository.add(expense(200_000L), listOf(item("Kopi"), item("Roti")))
        assertEquals(listOf("Kopi", "Roti"), repository.getItems(id).map { it.name })

        repository.update(expense(100_000L).copy(id = id))
        assertEquals(2, repository.getItems(id).size)
        repository.update(expense(100_000L).copy(id = id), listOf(item("Teh")))
        assertEquals(listOf("Teh"), repository.getItems(id).map { it.name })

        repository.delete(id)
        assertTrue(repository.getItems(id).isEmpty())
    }

    @Test
    fun updateAmountRestoresDifference() = runTest {
        val id = repository.add(expense(200_000L))

        repository.update(expense(50_000L).copy(id = id))

        assertBalances(bca = 4_950_000L, utama = 450_000L, gopay = 300_000L)
        assertEquals(50_000L, repository.getById(id)?.amount)
    }

    @Test
    fun updateSourceMovesEffect() = runTest {
        val id = repository.add(expense(200_000L))

        repository.update(expense(200_000L).copy(id = id, assetId = gopay, pocketId = null))

        assertBalances(bca = 5_000_000L, utama = 500_000L, gopay = 100_000L)
    }

    @Test
    fun updateTypeFromExpenseToIncome() = runTest {
        val id = repository.add(expense(200_000L))

        repository.update(income(200_000L).copy(id = id))

        assertBalances(bca = 5_200_000L, utama = 700_000L, gopay = 300_000L)
        assertEquals(TransactionType.INCOME, repository.getById(id)?.type)
    }

    @Test
    fun updateKeepsRecordedAtAndInputSource() = runTest {
        val id = repository.add(expense(200_000L).copy(inputSource = InputSource.VOICE))

        repositoryAt(NOW.plusDays(3)).update(expense(100_000L).copy(id = id))

        val saved = repository.getById(id)
        assertEquals(millis(NOW), saved?.recordedAt)
        assertEquals(InputSource.VOICE, saved?.inputSource)
    }

    @Test
    fun deleteRestoresBalance() = runTest {
        val id = repository.add(expense(200_000L))

        repository.delete(id)

        assertBalances(bca = 5_000_000L, utama = 500_000L, gopay = 300_000L)
        assertNull(repository.getById(id))
    }

    @Test
    fun deleteTransferReversesBothSides() = runTest {
        val id = repository.add(transfer(100_000L, from = bca, fromPocket = utama, to = gopay))
        assertBalances(bca = 4_900_000L, utama = 400_000L, gopay = 400_000L)

        repository.delete(id)

        assertBalances(bca = 5_000_000L, utama = 500_000L, gopay = 300_000L)
        assertNull(repository.getById(id))
    }

    @Test
    fun deleteUnknownIdDoesNothing() = runTest {
        repository.add(expense(200_000L))
        val rows = db.transactionDao().getAll()

        repository.delete(12_345L)

        assertBalances(bca = 4_800_000L, utama = 300_000L, gopay = 300_000L)
        assertEquals(rows, db.transactionDao().getAll())
    }

    @Test
    fun addOverBalanceIsRejected() = runTest {
        assertRejected<InsufficientBalanceException> { repository.add(expense(600_000L)) }
    }

    @Test
    fun updateOverBalanceIsRejected() = runTest {
        val id = repository.add(expense(200_000L))

        assertRejected<InsufficientBalanceException> { repository.update(expense(500_001L).copy(id = id)) }
    }

    @Test
    fun deleteSpentIncomeIsRejected() = runTest {
        val id = repository.add(income(200_000L).copy(assetId = gopay, pocketId = null))
        repository.add(expense(400_000L).copy(assetId = gopay, pocketId = null))

        assertRejected<InsufficientBalanceException> { repository.delete(id) }
    }

    @Test
    fun updateUnknownIdIsRejected() = runTest {
        assertRejected<IllegalStateException> { repository.update(expense(1_000L).copy(id = 12_345L)) }
    }

    @Test
    fun invalidTransactionsAreRejected() = runTest {
        val id = repository.add(expense(200_000L))
        val invalid = listOf(
            expense(0L),
            expense(-1L),
            expense(1_000L).copy(category = null),
            income(1_000L).copy(category = null),
            expense(1_000L).copy(category = " "),
            expense(1_000L).copy(toAssetId = gopay),
            transfer(1_000L, from = bca, fromPocket = utama, to = gopay).copy(category = "makan"),
            transfer(1_000L, from = bca, fromPocket = utama, to = bca, toPocket = utama),
            transfer(1_000L, from = gopay, fromPocket = null, to = gopay),
            transfer(1_000L, from = gopay, fromPocket = null, to = bca).copy(toAssetId = null),
        )

        invalid.forEach {
            assertRejected<IllegalArgumentException> { repository.add(it) }
            assertRejected<IllegalArgumentException> { repository.update(it.copy(id = id)) }
        }
    }

    @Test
    fun recordedDatesUseClockZoneAndAreDistinct() = runTest {
        val day = LocalDate.of(2026, 12, 22)
        repositoryAt(day.atTime(23, 59)).add(expense(1_000L))
        repositoryAt(day.plusDays(1).atTime(0, 1)).add(expense(1_000L))
        repositoryAt(day.plusDays(1).atTime(12, 0)).add(expense(1_000L))

        assertEquals(listOf(day, day.plusDays(1)), repository.observeRecordedDates().first().sorted())
    }

    @Test
    fun observeByAssetIncludesBothTransferDirections() = runTest {
        val out = repository.add(transfer(1_000L, from = bca, fromPocket = null, to = gopay))
        val into = repository.add(transfer(1_000L, from = gopay, fromPocket = null, to = bca))
        repository.add(expense(1_000L).copy(assetId = gopay, pocketId = null))

        assertEquals(listOf(into, out), repository.observeByAsset(bca).first().map { it.id })
    }

    @Test
    fun observeRangeAndYearsFollowTransactionDate() = runTest {
        val old = repository.add(expense(1_000L).copy(date = LocalDate.of(2025, 12, 31)))
        val new = repository.add(expense(1_000L).copy(date = LocalDate.of(2026, 1, 1)))

        val inRange = repository.observeRange(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31)).first()

        assertEquals(listOf(old), inRange.map { it.id })
        assertEquals(listOf(2026, 2025), repository.observeAvailableYears().first())
        assertTrue(new != old)
    }

    @Test
    fun onlySavedExpensesReportTheirCategory() = runTest {
        val reported = mutableListOf<String>()
        val repo = RoomTransactionRepository(db, BalanceLedger(db), onExpenseSaved = { reported += it })

        val id = repo.add(expense(1_000L))
        repo.update(expense(1_000L).copy(id = id, category = "belanja"))
        repo.add(income(1_000L))
        repo.delete(id)

        assertEquals(listOf("makan", "belanja"), reported)
    }

    private fun repositoryAt(time: LocalDateTime) =
        RoomTransactionRepository(db, BalanceLedger(db), Clock.fixed(time.atZone(ZONE).toInstant(), ZONE))

    private fun millis(time: LocalDateTime) = time.atZone(ZONE).toInstant().toEpochMilli()

    private fun expense(amount: Long) = TransactionEntity(
        type = TransactionType.EXPENSE,
        amount = amount,
        date = NOW.toLocalDate(),
        recordedAt = 0L,
        note = "",
        category = "makan",
        assetId = bca,
        pocketId = utama,
    )

    private fun income(amount: Long) = expense(amount).copy(type = TransactionType.INCOME, category = "gaji")

    private fun transfer(amount: Long, from: Long, fromPocket: Long?, to: Long, toPocket: Long? = null) =
        expense(amount).copy(
            type = TransactionType.TRANSFER,
            category = null,
            assetId = from,
            pocketId = fromPocket,
            toAssetId = to,
            toPocketId = toPocket,
        )

    /** Penolakan tidak boleh mengubah saldo maupun baris transaksi. */
    private suspend inline fun <reified T : Throwable> assertRejected(block: () -> Unit) {
        val rows = db.transactionDao().getAll()
        val balances = balances()

        val error = runCatching { block() }.exceptionOrNull()

        assertTrue("$error", error is T)
        assertEquals(rows, db.transactionDao().getAll())
        assertEquals(balances, balances())
    }

    private suspend fun balances() = listOf(
        db.assetDao().getById(bca)?.balance,
        db.pocketDao().getById(utama)?.balance,
        db.assetDao().getById(gopay)?.balance,
    )

    private suspend fun assertBalances(bca: Long, utama: Long, gopay: Long) =
        assertEquals(listOf<Long?>(bca, utama, gopay), balances())

    private companion object {
        val ZONE: ZoneId = ZoneId.of("Asia/Jakarta")
        val NOW: LocalDateTime = LocalDateTime.of(2026, 12, 22, 10, 0)
    }
}
