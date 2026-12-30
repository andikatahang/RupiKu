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
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import java.math.BigDecimal
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RoomSubscriptionRepositoryTest {
    private lateinit var db: RupiKuDatabase
    private lateinit var repository: SubscriptionRepository
    private var bca = 0L
    private var utama = 0L
    private var gopay = 0L

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RupiKuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomSubscriptionRepository(db, RoomTransactionRepository(db, BalanceLedger(db)))
        bca = db.assetDao().insert(
            AssetEntity(name = "BCA", provider = "BCA", source = AssetEntity.SOURCE_BANK, balance = 1_000_000L),
        )
        utama = db.pocketDao().insert(PocketEntity(assetId = bca, name = "Utama", balance = 500_000L))
        gopay = db.assetDao().insert(
            AssetEntity(name = "GoPay", provider = "GoPay", source = AssetEntity.SOURCE_EWALLET, balance = 100_000L),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun addStoresDueDayAndTrimmedName() = runTest {
        val id = add(name = "  Spotify  ", dueDate = date(2027, 1, 31))

        assertEquals(
            listOf(
                SubscriptionEntity(
                    id = id,
                    name = "Spotify",
                    amount = 55_000L,
                    period = BillingPeriod.MONTHLY,
                    dueDay = 31,
                    nextDueDate = date(2027, 1, 31),
                    category = "langganan",
                    assetId = bca,
                    pocketId = utama,
                ),
            ),
            repository.observeAll().first(),
        )
    }

    @Test
    fun invalidSubscriptionsAreRejected() = runTest {
        val invalid: List<suspend () -> Long> = listOf(
            { add(name = " ") },
            { add(category = " ") },
            { add(amount = 0L) },
            { add(amount = -1L) },
        )

        invalid.forEach {
            val error = runCatching { it() }.exceptionOrNull()
            assertTrue("$error", error is IllegalArgumentException)
        }
        assertEquals(emptyList<SubscriptionEntity>(), repository.observeAll().first())
    }

    @Test
    fun payRecordsExpenseAndAdvancesDueDate() = runTest {
        val id = add(category = "hiburan", dueDate = date(2026, 12, 20))

        val transactionId = repository.pay(id, FundSource(bca, utama), TODAY)

        val saved = db.transactionDao().getById(transactionId)!!
        assertEquals(TransactionType.EXPENSE, saved.type)
        assertEquals(55_000L, saved.amount)
        assertEquals(TODAY, saved.date)
        assertEquals("Spotify", saved.note)
        assertEquals("hiburan", saved.category)
        assertEquals(FundSource(bca, utama), FundSource(saved.assetId, saved.pocketId))
        assertEquals(listOf<Long?>(945_000L, 445_000L, 100_000L), balances())
        assertEquals(date(2027, 1, 20), bill(id).nextDueDate)
    }

    @Test
    fun payUsesTheOnlyBudgetOrTheOneNamedLikeTheBill() = runTest {
        suspend fun paidBudget() =
            db.transactionDao().getById(repository.pay(add(dueDate = TODAY), FundSource(bca, null), TODAY))!!.budgetId
        val streaming = budget("Streaming")
        assertEquals(streaming, paidBudget())

        val spotify = budget("spotify")
        assertEquals(spotify, paidBudget())

        db.budgetDao().delete(db.budgetDao().getById(spotify)!!)
        budget("Lain")
        assertEquals(null, paidBudget())
    }

    private suspend fun budget(name: String) = db.budgetDao().insert(
        BudgetEntity(
            name = name,
            category = "langganan",
            limitType = LimitType.RUPIAH,
            limitValue = BigDecimal(100_000),
            limitAmount = 100_000,
            period = BudgetPeriodType.MONTHLY,
            repeat = true,
            dailyMode = false,
            startDate = TODAY.withDayOfMonth(1),
            endDate = TODAY.withDayOfMonth(TODAY.lengthOfMonth()),
        ),
    )

    @Test
    fun payFromOtherSourceKeepsDefaultSource() = runTest {
        val id = add()

        val transactionId = repository.pay(id, FundSource(gopay, null), TODAY)

        assertEquals(gopay, db.transactionDao().getById(transactionId)?.assetId)
        assertEquals(listOf<Long?>(1_000_000L, 500_000L, 45_000L), balances())
        assertEquals(FundSource(bca, utama), FundSource(bill(id).assetId, bill(id).pocketId))
    }

    @Test
    fun payOverBalanceChangesNothing() = runTest {
        val id = add(amount = 600_000L)

        assertRejected<InsufficientBalanceException> { repository.pay(id, FundSource(bca, utama), TODAY) }
    }

    @Test
    fun payUnknownIdChangesNothing() = runTest {
        add()

        assertRejected<IllegalStateException> { repository.pay(12_345L, FundSource(bca, utama), TODAY) }
    }

    @Test
    fun dueDayReturnsAfterShortMonth() = runTest {
        val id = add(dueDate = date(2027, 1, 31))

        repository.pay(id, FundSource(bca, null), TODAY)
        assertEquals(date(2027, 2, 28), bill(id).nextDueDate)

        repository.pay(id, FundSource(bca, null), TODAY)
        assertEquals(date(2027, 3, 31), bill(id).nextDueDate)
    }

    @Test
    fun missedBillAdvancesOnePeriodPerPayment() = runTest {
        val id = add(dueDate = date(2026, 10, 15))

        repository.pay(id, FundSource(bca, null), TODAY)
        assertEquals(date(2026, 11, 15), bill(id).nextDueDate)

        repository.pay(id, FundSource(bca, null), TODAY)
        assertEquals(date(2026, 12, 15), bill(id).nextDueDate)
    }

    @Test
    fun yearlyBillAdvancesOneYear() = runTest {
        val id = add(period = BillingPeriod.YEARLY, dueDate = date(2026, 12, 22))

        repository.pay(id, FundSource(bca, null), TODAY)

        assertEquals(date(2027, 12, 22), bill(id).nextDueDate)
    }

    @Test
    fun unpaidIncludesOverdueUntilEndOfMonth() = runTest {
        val nextMonth = add(dueDate = date(2027, 1, 1))
        val endOfMonth = add(dueDate = date(2026, 12, 31))
        val overdue = add(dueDate = date(2026, 10, 15))

        assertEquals(listOf(overdue, endOfMonth), repository.observeUnpaid(TODAY).first().map { it.id })
        assertEquals(listOf(overdue, endOfMonth, nextMonth), repository.observeAll().first().map { it.id })
    }

    private suspend fun add(
        name: String = "Spotify",
        amount: Long = 55_000L,
        period: BillingPeriod = BillingPeriod.MONTHLY,
        dueDate: LocalDate = TODAY,
        category: String = "langganan",
    ) = repository.add(name, amount, period, dueDate, category, FundSource(bca, utama))

    private suspend fun bill(id: Long) = db.subscriptionDao().getById(id)!!

    private fun date(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day)

    /** Penolakan tidak boleh mengubah saldo, transaksi, maupun tagihan. */
    private suspend inline fun <reified T : Throwable> assertRejected(block: () -> Unit) {
        val bills = db.subscriptionDao().getAll()
        val rows = db.transactionDao().getAll()
        val balances = balances()

        val error = runCatching { block() }.exceptionOrNull()

        assertTrue("$error", error is T)
        assertEquals(bills, db.subscriptionDao().getAll())
        assertEquals(rows, db.transactionDao().getAll())
        assertEquals(balances, balances())
    }

    private suspend fun balances() = listOf(
        db.assetDao().getById(bca)?.balance,
        db.pocketDao().getById(utama)?.balance,
        db.assetDao().getById(gopay)?.balance,
    )

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 12, 22)
    }
}
