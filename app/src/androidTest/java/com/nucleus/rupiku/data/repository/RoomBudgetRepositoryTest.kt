package com.nucleus.rupiku.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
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
class RoomBudgetRepositoryTest {
    private lateinit var db: RupiKuDatabase
    private lateinit var assets: AssetRepository
    private lateinit var repository: BudgetRepository
    private var bca = 0L
    private var utama = 0L

    private val today = LocalDate.of(2026, 12, 14)
    private val january = LocalDate.of(2027, 1, 5)

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RupiKuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        assets = RoomAssetRepository(db, BalanceLedger(db))
        repository = RoomBudgetRepository(db, assets)
        bca = assets.addAsset("BCA", "BCA", AssetEntity.SOURCE_BANK, 5_000_000L)
        assets.savePockets(bca, listOf(PocketInput(null, "Utama", 2_000_000L)))
        utama = db.pocketDao().getByAsset(bca).single().id
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun valueLimitIsFrozenFromSourceBalanceForTheCurrentMonth() = runTest {
        val id = repository.add(valueInput(name = "  Makan "), today)

        assertEquals(
            BudgetEntity(
                id = id,
                name = "Makan",
                category = "makanan",
                sourceAssetId = bca,
                sourcePocketId = utama,
                limitType = LimitType.VALUE,
                limitValue = BigDecimal("0.25"),
                limitAmount = 500_000L,
                period = BudgetPeriodType.MONTHLY,
                repeat = true,
                dailyMode = false,
                startDate = date(12, 1),
                endDate = date(12, 31),
            ),
            budget(id),
        )
    }

    @Test
    fun oneExpenseUsesOnlyItsOwnBudgetWhenTwoShareACategory() = runTest {
        val gocar = repository.add(rupiahInput(name = "Gocar"), today)
        val gojek = repository.add(rupiahInput(name = "Gojek"), today)
        spend(20_000L, today, budgetId = gojek)
        spend(5_000L, today)

        assertEquals(mapOf(gocar to 0L, gojek to 20_000L), usage())
    }

    @Test
    fun firstBudgetOfACategoryAdoptsEarlierExpensesButTheSecondDoesNot() = runTest {
        spend(10_000L, date(12, 2))
        spend(40_000L, today, category = "hiburan")
        val first = repository.add(rupiahInput(), today)
        spend(7_000L, today)
        val second = repository.add(rupiahInput(), today)

        assertEquals(mapOf(first to 10_000L, second to 0L), usage())

        repository.delete(first)
        assertEquals(listOf(null), db.transactionDao().getAll().filter { it.amount == 10_000L }.map { it.budgetId })
    }

    @Test
    fun changingBudgetCategoryReleasesItsExpenses() = runTest {
        spend(10_000L, today)
        spend(3_000L, today, category = "minuman")
        val id = repository.add(valueInput(), today)

        repository.update(id, valueInput(category = "minuman"), today)

        assertEquals(mapOf(id to 3_000L), usage())
        assertEquals(null, db.transactionDao().getAll().single { it.amount == 10_000L }.budgetId)
    }

    @Test
    fun usageIsCountedPerPeriodRangeFromAnySource() = runTest {
        val weekly = repository.add(rupiahInput(period = BudgetPeriodType.WEEKLY), today)
        val monthly = repository.add(rupiahInput(), today)
        spend(10_000L, date(12, 15), pocketId = utama, budgetId = weekly)
        spend(20_000L, date(12, 2), pocketId = null, budgetId = monthly)
        spend(30_000L, date(12, 2), budgetId = weekly)

        assertEquals(mapOf(weekly to 10_000L, monthly to 20_000L), usage())
    }

    @Test
    fun expensesOnBothPeriodEdgesCountButNotOneDayOutside() = runTest {
        val id = repository.add(rupiahInput(), today)
        spend(1L, date(11, 30), budgetId = id)
        spend(10L, date(12, 1), budgetId = id)
        spend(100L, date(12, 31), budgetId = id)
        spend(1_000L, LocalDate.of(2027, 1, 1), budgetId = id)

        assertEquals(mapOf(id to 110L), usage())
    }

    @Test
    fun incomeAndTransferAreNotCounted() = runTest {
        val id = repository.add(rupiahInput(), today)
        spend(10_000L, today, type = TransactionType.INCOME)
        spend(20_000L, today, type = TransactionType.TRANSFER, category = null)

        assertEquals(mapOf(id to 0L), usage())
    }

    @Test
    fun observeBudgetsEmitsAgainWhenTransactionsChange() = runTest {
        val id = repository.add(rupiahInput(), today)
        val emissions = repository.observeBudgets().produceIn(backgroundScope)
        assertEquals(0L, emissions.receive().single().used)

        spend(25_000L, today, budgetId = id)

        assertEquals(25_000L, emissions.receive().single().used)
    }

    @Test
    fun refreshStartsNewPeriodAndRecalculatesValueLimit() = runTest {
        val id = repository.add(valueInput(), today)
        spend(100_000L, today, budgetId = id)
        setPocketBalance(1_000_000L)

        repository.refreshPeriods(january)

        val renewed = budget(id)
        assertEquals(LocalDate.of(2027, 1, 1), renewed.startDate)
        assertEquals(LocalDate.of(2027, 1, 31), renewed.endDate)
        assertEquals(250_000L, renewed.limitAmount)
        assertEquals(mapOf(id to 0L), usage())
    }

    @Test
    fun refreshAfterMonthsJumpsToThePeriodContainingToday() = runTest {
        val id = repository.add(rupiahInput(), today)

        repository.refreshPeriods(LocalDate.of(2027, 3, 20))

        val renewed = budget(id)
        assertEquals(LocalDate.of(2027, 3, 1), renewed.startDate)
        assertEquals(LocalDate.of(2027, 3, 31), renewed.endDate)
    }

    @Test
    fun refreshFinishesNonRepeatingBudgetAndKeepsItsDates() = runTest {
        val id = repository.add(rupiahInput(repeat = false), today)
        val before = budget(id)

        repository.refreshPeriods(date(12, 31))
        assertEquals(before, budget(id))

        repository.refreshPeriods(january)
        assertEquals(before.copy(finished = true), budget(id))
    }

    @Test
    fun refreshTwiceGivesTheSameResult() = runTest {
        repository.add(valueInput(), today)
        repository.add(rupiahInput(repeat = false), today)
        repository.refreshPeriods(january)
        val once = db.budgetDao().getAll()
        setPocketBalance(1_000_000L)

        repository.refreshPeriods(january)

        assertEquals(once, db.budgetDao().getAll())
    }

    @Test
    fun newPeriodWithEmptySourceHasZeroLimit() = runTest {
        val id = repository.add(valueInput(), today)
        setPocketBalance(0L)

        repository.refreshPeriods(january)

        assertEquals(0L, budget(id).limitAmount)
    }

    @Test
    fun editingWithoutChangingLimitInputsKeepsFrozenLimit() = runTest {
        val id = repository.add(valueInput(), today)
        setPocketBalance(1_000_000L)

        repository.update(
            id,
            valueInput(name = "Jatah makan", value = "0.250", category = "minuman", repeat = false, dailyMode = true),
            january,
        )

        val edited = budget(id)
        assertEquals("Jatah makan", edited.name)
        assertEquals("minuman", edited.category)
        assertEquals(false, edited.repeat)
        assertEquals(true, edited.dailyMode)
        assertEquals(500_000L, edited.limitAmount)
        assertEquals(date(12, 1), edited.startDate)
        assertEquals(date(12, 31), edited.endDate)
    }

    @Test
    fun editingValueSourceOrTypeRecalculatesLimitButKeepsDates() = runTest {
        val id = repository.add(valueInput(), today)

        repository.update(id, valueInput(value = "0.5"), january)
        assertEquals(1_000_000L, budget(id).limitAmount)

        repository.update(id, valueInput(value = "0.5", source = FundSource(bca, null)), january)
        assertEquals(1_500_000L, budget(id).limitAmount)

        repository.update(id, rupiahInput(amount = "750000"), january)
        assertEquals(750_000L, budget(id).limitAmount)
        assertEquals(date(12, 1), budget(id).startDate)
        assertEquals(date(12, 31), budget(id).endDate)
    }

    @Test
    fun editingPeriodRecalculatesLimitAndDates() = runTest {
        val id = repository.add(valueInput(), today)
        setPocketBalance(1_000_000L)

        repository.update(id, valueInput(period = BudgetPeriodType.WEEKLY), today)

        val edited = budget(id)
        assertEquals(250_000L, edited.limitAmount)
        assertEquals(date(12, 14), edited.startDate)
        assertEquals(date(12, 20), edited.endDate)
    }

    @Test
    fun editingFinishedBudgetReactivatesIt() = runTest {
        val id = repository.add(valueInput(repeat = false), today)
        repository.refreshPeriods(january)
        setPocketBalance(1_000_000L)

        repository.update(id, valueInput(repeat = false), january)

        val edited = budget(id)
        assertEquals(false, edited.finished)
        assertEquals(LocalDate.of(2027, 1, 1), edited.startDate)
        assertEquals(LocalDate.of(2027, 1, 31), edited.endDate)
        assertEquals(250_000L, edited.limitAmount)
    }

    @Test
    fun invalidInputIsRejectedByAddAndUpdate() = runTest {
        val id = repository.add(rupiahInput(), today)
        val before = db.budgetDao().getAll()

        listOf(
            rupiahInput(name = "  "),
            rupiahInput(amount = "0"),
            rupiahInput(amount = "-1"),
            rupiahInput(amount = "1000.5"),
            rupiahInput(amount = "9223372036854775808"),
            valueInput(value = "0"),
            valueInput(value = "1.01"),
            valueInput(source = null),
            // 0.0000001 × 2.000.000 dibulatkan ke bawah menjadi Rp0
            valueInput(value = "0.0000001"),
        ).forEach { input ->
            assertRejected(input) { repository.add(input, today) }
            assertRejected(input) { repository.update(id, input, today) }
        }

        assertEquals(before, db.budgetDao().getAll())
    }

    @Test
    fun deleteRemovesOnlyThatBudget() = runTest {
        val first = repository.add(rupiahInput(), today)
        val second = repository.add(rupiahInput(), today)

        repository.delete(first)
        repository.delete(999L)

        assertEquals(listOf(second), db.budgetDao().getAll().map { it.id })
    }

    @Test
    fun sourceForCategoryUsesFirstActiveBudgetThatHasASource() = runTest {
        assertEquals(null, repository.sourceForCategory("makanan"))
        repository.add(valueInput(repeat = false), today)
        repository.refreshPeriods(january)
        repository.add(rupiahInput(), january)
        assertEquals(null, repository.sourceForCategory("makanan"))

        repository.add(rupiahInput(source = FundSource(bca, null)), january)
        repository.add(valueInput(), january)

        assertEquals(FundSource(bca, null), repository.sourceForCategory("makanan"))
        assertEquals(null, repository.sourceForCategory("hiburan"))
    }

    private fun date(month: Int, day: Int) = LocalDate.of(2026, month, day)

    private fun valueInput(
        name: String = "Makan",
        value: String = "0.25",
        category: String = "makanan",
        source: FundSource? = FundSource(bca, utama),
        period: BudgetPeriodType = BudgetPeriodType.MONTHLY,
        repeat: Boolean = true,
        dailyMode: Boolean = false,
    ) = BudgetInput(name, category, source, LimitType.VALUE, BigDecimal(value), period, repeat, dailyMode)

    private fun rupiahInput(
        name: String = "Makan",
        amount: String = "300000",
        source: FundSource? = null,
        period: BudgetPeriodType = BudgetPeriodType.MONTHLY,
        repeat: Boolean = true,
    ) = BudgetInput(name, "makanan", source, LimitType.RUPIAH, BigDecimal(amount), period, repeat, false)

    private suspend fun budget(id: Long) = db.budgetDao().getById(id)!!

    private suspend fun usage() = repository.observeBudgets().first().associate { it.budget.id to it.used }

    private suspend fun setPocketBalance(balance: Long) =
        assets.savePockets(bca, listOf(PocketInput(utama, "Utama", balance)))

    private suspend fun spend(
        amount: Long,
        date: LocalDate,
        type: TransactionType = TransactionType.EXPENSE,
        category: String? = "makanan",
        pocketId: Long? = null,
        budgetId: Long? = null,
    ) {
        db.transactionDao().insert(
            TransactionEntity(
                type = type,
                amount = amount,
                date = date,
                recordedAt = 0L,
                note = "",
                category = category,
                assetId = bca,
                pocketId = pocketId,
                budgetId = budgetId,
            ),
        )
    }

    private inline fun assertRejected(input: BudgetInput, block: () -> Unit) {
        val error = runCatching(block).exceptionOrNull()

        assertTrue("$input → $error", error is IllegalArgumentException)
    }
}
