package com.nucleus.rupiku.ui.home

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.nucleus.rupiku.data.balance.InsufficientBalanceException
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.SubscriptionRepository
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeAuthRepository
import com.nucleus.rupiku.ui.testing.FakeBudgetRepository
import com.nucleus.rupiku.ui.testing.FakeCustomCategoryDao
import com.nucleus.rupiku.ui.testing.FakeSubscriptionRepository
import com.nucleus.rupiku.ui.testing.FakeTransactionRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class HomeViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val today = MutableStateFlow(LocalDate.of(2026, 12, 22))
    private val assets = FakeAssetRepository()
    private val subscriptions = FakeSubscriptionRepository()
    private val transactions = FakeTransactionRepository()
    private val categories = CategoryRepository(
        FakeCustomCategoryDao(),
        UserPreferencesRepository(object : DataStore<Preferences> {
            override val data = flowOf(emptyPreferences())
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                error("tidak dipakai")
        }),
    )

    private fun viewModel(subs: SubscriptionRepository = subscriptions) =
        HomeViewModel(FakeAuthRepository(), assets, FakeBudgetRepository(), subs, transactions, categories, today)

    private fun seedBill() {
        assets.assets.value = listOf(
            AssetWithPockets(AssetEntity(1, "BCA", "BCA", "BANK", 1_000_000), emptyList()),
            AssetWithPockets(AssetEntity(2, "Dompet", "Dompet", "CASH", 500_000), emptyList()),
        )
        subscriptions.subscriptions.value = listOf(
            SubscriptionEntity(7, "Spotify", 55_000, BillingPeriod.MONTHLY, 25, today.value.withDayOfMonth(25), "hiburan", 1, null),
        )
    }

    private fun tx(id: Long, type: TransactionType, amount: Long, date: LocalDate) = TransactionEntity(
        id = id, type = type, amount = amount, date = date, recordedAt = 0, note = "",
        category = if (type == TransactionType.EXPENSE) "makanan" else null, assetId = 1, pocketId = null,
    )

    @Test fun `new user sees an empty home without sample numbers`() {
        val state = viewModel().uiState.value

        assertEquals(DataLoadStatus.CONTENT, state.loadStatus)
        assertTrue(state.isEmpty)
        assertEquals(0L, state.totalAssets)
        assertEquals(0L, state.monthlyReport.total)
        assertTrue(state.monthlyReport.items.isEmpty())
        assertEquals(0L, state.monthlyIncome.total)
        assertTrue(state.budgets.isEmpty() && state.bills.isEmpty())
        HomeReportTab.entries.forEach { assertTrue(buildHomeReportDataset(state, it).slices.isEmpty()) }
    }

    @Test fun `tapping pay twice pays once and the sheet closes after the animation`() {
        seedBill()
        val gate = CompletableDeferred<Unit>()
        val viewModel = viewModel(object : SubscriptionRepository by subscriptions {
            override suspend fun pay(id: Long, source: FundSource, today: LocalDate): Long {
                gate.await()
                return subscriptions.pay(id, source, today)
            }
        })
        viewModel.onEvent(HomeEvent.PayBillClicked(7))
        viewModel.onEvent(HomeEvent.PaySourceSelected(FundSource(2, null)))

        viewModel.onEvent(HomeEvent.PayConfirmed)
        viewModel.onEvent(HomeEvent.PayConfirmed)
        viewModel.onEvent(HomeEvent.PayClosed)
        assertNotNull(viewModel.uiState.value.paying)
        // Room memajukan jatuh tempo dan memotong saldo sebelum animasi selesai.
        subscriptions.subscriptions.value = emptyList()
        assets.assets.value = assets.assets.value.map { it.copy(asset = it.asset.copy(balance = 0)) }
        gate.complete(Unit)
        viewModel.onEvent(HomeEvent.PayConfirmed)

        assertEquals(listOf(Triple(7L, FundSource(2, null), today.value)), subscriptions.paid)
        val done = viewModel.uiState.value
        assertEquals(SaveMorphStatus.SUCCESS, done.saveStatus)
        assertEquals("Spotify", done.paying?.name)
        assertTrue(done.canPay)

        viewModel.onEvent(HomeEvent.SaveSettled)
        assertNull(viewModel.uiState.value.paying)
        assertEquals(SaveMorphStatus.IDLE, viewModel.uiState.value.saveStatus)
    }

    @Test fun `insufficient balance keeps the sheet open with a message`() {
        seedBill()
        subscriptions.failure = InsufficientBalanceException(FundSource(1, null), 5_000)
        val viewModel = viewModel()
        viewModel.onEvent(HomeEvent.PayBillClicked(7))

        viewModel.onEvent(HomeEvent.PayConfirmed)
        assertEquals(SaveMorphStatus.ERROR, viewModel.uiState.value.saveStatus)
        viewModel.onEvent(HomeEvent.SaveSettled)

        val state = viewModel.uiState.value
        assertEquals("Spotify", state.paying?.name)
        assertEquals(SaveMorphStatus.IDLE, state.saveStatus)
        assertTrue(state.message.orEmpty().contains("Rp5.000"))
        viewModel.onEvent(HomeEvent.PayClosed)
        assertNull(viewModel.uiState.value.message)
    }

    @Test fun `income by category becomes the only income slice`() {
        assets.assets.value = listOf(AssetWithPockets(AssetEntity(1, "BCA", "BCA", "BANK", 2_000_000), emptyList()))
        transactions.transactions.value = listOf(
            tx(1, TransactionType.INCOME, 2_000_000, today.value).copy(category = "gaji"),
        )

        val state = viewModel().uiState.value

        val slice = buildHomeReportDataset(state, HomeReportTab.EARNING).slices.single()
        assertEquals("Gaji", slice.label)
        assertEquals(100, slice.percent)
        assertEquals(2_000_000L, slice.amount)
        // Arus kas tidak menggambar irisan bernilai 0.
        assertEquals(1, buildHomeReportDataset(state, HomeReportTab.CASHFLOW).slices.size)
    }

    @Test fun `report follows the month of today and compares with the month before`() {
        transactions.transactions.value = listOf(
            tx(1, TransactionType.EXPENSE, 10_000, LocalDate.of(2026, 11, 30)),
            tx(2, TransactionType.EXPENSE, 20_000, LocalDate.of(2026, 12, 31)),
            tx(3, TransactionType.EXPENSE, 30_000, LocalDate.of(2027, 1, 1)),
        )
        val viewModel = viewModel()
        assertEquals(20_000L, viewModel.uiState.value.monthlyReport.total)
        assertEquals(10_000L, viewModel.uiState.value.monthlyReport.previousTotal)

        today.value = LocalDate.of(2027, 1, 1)

        assertEquals(today.value, viewModel.uiState.value.today)
        assertEquals(30_000L, viewModel.uiState.value.monthlyReport.total)
        assertEquals(20_000L, viewModel.uiState.value.monthlyReport.previousTotal)
    }

    @Test fun `load failure shows an error and retry recovers`() {
        var fail = true
        val viewModel = viewModel(object : SubscriptionRepository by subscriptions {
            override fun observeUnpaid(today: LocalDate) =
                if (fail) flow { error("rusak") } else subscriptions.observeUnpaid(today)
        })
        assertEquals(DataLoadStatus.ERROR, viewModel.uiState.value.loadStatus)
        assertFalse(viewModel.uiState.value.canPay)

        fail = false
        viewModel.onEvent(HomeEvent.RetryClicked)

        assertEquals(DataLoadStatus.CONTENT, viewModel.uiState.value.loadStatus)
    }
}
