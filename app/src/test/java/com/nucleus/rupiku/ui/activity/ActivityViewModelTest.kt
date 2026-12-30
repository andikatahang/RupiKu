package com.nucleus.rupiku.ui.activity

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.nucleus.rupiku.data.db.entity.CustomCategoryEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.report.DateRange
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.model.ReportRange
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeCustomCategoryDao
import com.nucleus.rupiku.ui.testing.FakeTransactionRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ActivityViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val today = MutableStateFlow(LocalDate.of(2026, 12, 22))
    private val transactions = FakeTransactionRepository()
    private val assets = FakeAssetRepository()
    private val dao = FakeCustomCategoryDao()
    private val store = object : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(data.value).also { data.value = it }
    }
    private val categories = CategoryRepository(dao, UserPreferencesRepository(store))
    private val november = YearMonth.of(2026, 11)

    private fun viewModel(repo: TransactionRepository = transactions) =
        ActivityViewModel(ActivityTab.HISTORY, repo, assets, categories, today)

    private fun tx(id: Long, type: TransactionType, amount: Long, date: LocalDate) = TransactionEntity(
        id = id, type = type, amount = amount, date = date, recordedAt = 0, note = "",
        category = when (type) {
            TransactionType.EXPENSE -> "makanan"
            TransactionType.INCOME -> "gaji"
            TransactionType.TRANSFER -> null
        },
        assetId = 1, toAssetId = if (type == TransactionType.TRANSFER) 2 else null,
    )

    private fun seed() {
        transactions.transactions.value = listOf(
            tx(1, TransactionType.EXPENSE, 10_000, LocalDate.of(2026, 12, 22)),
            tx(2, TransactionType.EXPENSE, 20_000, LocalDate.of(2026, 12, 2)),
            tx(3, TransactionType.INCOME, 30_000, LocalDate.of(2026, 12, 21)),
            tx(4, TransactionType.INCOME, 40_000, LocalDate.of(2026, 12, 1)),
            tx(5, TransactionType.EXPENSE, 50_000, LocalDate.of(2026, 11, 10)),
            tx(6, TransactionType.INCOME, 60_000, LocalDate.of(2026, 11, 11)),
        )
    }

    private fun ActivityViewModel.historyIds() = uiState.value.history.flatMap { g -> g.items.map { it.id } }

    private fun ActivityViewModel.reportIds(type: TransactionType) = uiState.value.reportTransactions(type).map { it.id }

    @Test fun `picking November moves history and both reports to November`() {
        seed()
        val vm = viewModel()
        assertEquals(listOf(1L, 3L, 2L, 4L), vm.historyIds())

        vm.onEvent(ActivityEvent.PeriodSelected(november))
        val state = vm.uiState.value

        assertEquals(november, state.selectedPeriod)
        assertEquals(listOf(6L, 5L), vm.historyIds())
        assertEquals(50_000L, state.report.total)
        assertEquals(60_000L, state.incomeReport.total)
        assertEquals(DateRange(november.atDay(1), november.atEndOfMonth()), state.reportDates)
    }

    @Test fun `weekly totals and slice transactions use the same dates`() {
        seed()
        val vm = viewModel()
        vm.onEvent(ActivityEvent.ReportRangeSelected(ReportRange.WEEKLY))
        val state = vm.uiState.value

        assertEquals(DateRange(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 27)), state.reportDates)
        assertEquals(10_000L, state.report.total)
        assertEquals(listOf(1L), vm.reportIds(TransactionType.EXPENSE))
        assertEquals(30_000L, state.incomeReport.total)
        assertEquals(listOf(3L), vm.reportIds(TransactionType.INCOME))
        // Riwayat tetap sebulan penuh.
        assertEquals(listOf(1L, 3L, 2L, 4L), vm.historyIds())
    }

    @Test fun `no income means an empty income report`() {
        transactions.transactions.value = listOf(tx(1, TransactionType.EXPENSE, 10_000, today.value))
        val vm = viewModel()

        assertTrue(vm.uiState.value.incomeReport.items.isEmpty())
        assertEquals(0L, vm.uiState.value.incomeReport.total)
        assertTrue(vm.reportIds(TransactionType.INCOME).isEmpty())
    }

    @Test fun `years come from the database plus the current year`() {
        transactions.transactions.value = listOf(tx(1, TransactionType.EXPENSE, 1, LocalDate.of(2024, 5, 1)))

        assertEquals(listOf(2026, 2024), viewModel().uiState.value.years)
    }

    @Test fun `changing period keeps the filter`() {
        seed()
        val vm = viewModel()
        vm.onEvent(ActivityEvent.QuickTypeSelected(TransactionType.INCOME))
        vm.onEvent(ActivityEvent.PeriodSelected(november))

        assertEquals(TransactionType.INCOME, vm.uiState.value.quickType)
        assertEquals(listOf(6L), vm.historyIds())
    }

    @Test fun `old data keeps the old title until the new period arrives`() {
        seed()
        val pending = MutableSharedFlow<List<TransactionEntity>>()
        val vm = viewModel(
            object : TransactionRepository by transactions {
                override fun observeRange(start: LocalDate, end: LocalDate) =
                    if (start.monthValue == 10) pending else transactions.observeRange(start, end)
            },
        )
        vm.onEvent(ActivityEvent.PeriodSelected(november))

        assertEquals(YearMonth.of(2026, 12), vm.uiState.value.selectedPeriod)
        assertEquals(30_000L, vm.uiState.value.report.total)
        assertEquals(DataLoadStatus.CONTENT, vm.uiState.value.loadStatus)

        runBlocking { pending.emit(listOf(tx(5, TransactionType.EXPENSE, 50_000, LocalDate.of(2026, 11, 10)))) }

        assertEquals(november, vm.uiState.value.selectedPeriod)
        assertEquals(50_000L, vm.uiState.value.report.total)
    }

    @Test fun `filter categories follow custom categories and the saved order`() {
        dao.entities.value = listOf(CustomCategoryEntity(1, "Nongkrong", "hiburan", TransactionType.EXPENSE, 0))
        runBlocking { categories.saveOrder(listOf("custom_1")) }

        val choices = viewModel().uiState.value.categoryChoices

        assertEquals("Nongkrong", choices.first().label)
        assertEquals(Category.PEMASUKAN_LAINNYA, choices.last())
    }

    @Test fun `read failure shows error and retry reloads`() {
        seed()
        var fail = true
        val vm = viewModel(
            object : TransactionRepository by transactions {
                override fun observeRange(start: LocalDate, end: LocalDate) =
                    if (fail) flow { error("x") } else transactions.observeRange(start, end)
            },
        )
        assertEquals(DataLoadStatus.ERROR, vm.uiState.value.loadStatus)

        fail = false
        vm.onEvent(ActivityEvent.RetryClicked)

        assertEquals(DataLoadStatus.CONTENT, vm.uiState.value.loadStatus)
        assertEquals(30_000L, vm.uiState.value.report.total)
    }

    @Test fun `opening report tab caps period to previous month (H-1 month)`() {
        seed()
        val vm = viewModel()
        assertEquals(YearMonth.of(2026, 12), vm.uiState.value.selectedPeriod)

        vm.onEvent(ActivityEvent.TabSelected(ActivityTab.REPORT))
        assertEquals(november, vm.uiState.value.selectedPeriod)

        // Memilih bulan berjalan di Laporan ditahan di H-1 bulan (November).
        vm.onEvent(ActivityEvent.PeriodSelected(YearMonth.of(2026, 12)))
        assertEquals(november, vm.uiState.value.selectedPeriod)
    }

    @Test fun `trend line chart tracks expense and income, and hides on transfer`() {
        seed()
        val vm = viewModel()

        val expenseTrend = buildActivityTrend(vm.uiState.value)!!
        assertEquals(TransactionType.EXPENSE, expenseTrend.type)
        assertEquals(30_000L, expenseTrend.displayTotal)
        assertEquals(50_000L, expenseTrend.previousSeries.last())

        vm.onEvent(ActivityEvent.QuickTypeSelected(TransactionType.INCOME))
        val incomeTrend = buildActivityTrend(vm.uiState.value)!!
        assertEquals(TransactionType.INCOME, incomeTrend.type)
        assertEquals(70_000L, incomeTrend.displayTotal)

        vm.onEvent(ActivityEvent.QuickTypeSelected(TransactionType.TRANSFER))
        assertEquals(null, buildActivityTrend(vm.uiState.value))
    }
}
