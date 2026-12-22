package com.nucleus.rupiku.ui.category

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
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.testing.FakeCustomCategoryDao
import com.nucleus.rupiku.ui.testing.FakeTransactionRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

class CategoryViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val today = MutableStateFlow(LocalDate.of(2026, 12, 22))
    private val transactions = FakeTransactionRepository()
    private val dao = FakeCustomCategoryDao()

    /** DataStore di memori; [gate] menahan penulisan pertama, [failure] menggagalkannya. */
    private val store = object : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        var gate: CompletableDeferred<Unit>? = null
        var failure: Exception? = null
        var writes = 0

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            failure?.let { throw it }
            if (writes++ == 0) gate?.await()
            return transform(data.value).also { data.value = it }
        }
    }
    private val categories = CategoryRepository(dao, UserPreferencesRepository(store))

    private fun viewModel(repo: TransactionRepository = transactions) = CategoryViewModel(categories, repo, today)

    private fun savedOrder() = runBlocking { categories.order.first() }

    private fun CategoryViewModel.keys() = uiState.value.items.map { it.key }

    private fun tx(id: Long, type: TransactionType, category: String?, amount: Long, date: LocalDate = today.value) =
        TransactionEntity(
            id = id, type = type, amount = amount, date = date, recordedAt = 0,
            note = "", category = category, assetId = 1, toAssetId = if (type == TransactionType.TRANSFER) 2 else null,
        )

    @Test fun `usage sums expense and income of this month only, without transfers`() {
        transactions.transactions.value = listOf(
            tx(1, TransactionType.EXPENSE, "makanan", 10_000),
            tx(2, TransactionType.EXPENSE, "makanan", 5_000),
            tx(3, TransactionType.INCOME, "gaji", 100_000),
            tx(4, TransactionType.TRANSFER, null, 7_000),
            tx(5, TransactionType.EXPENSE, "makanan", 999, LocalDate.of(2026, 11, 30)),
            tx(6, TransactionType.EXPENSE, "makanan", 2_000, LocalDate.of(2027, 1, 2)),
        )
        val vm = viewModel()

        assertEquals(mapOf("makanan" to 15_000L, "gaji" to 100_000L), vm.uiState.value.usage)

        today.value = LocalDate.of(2027, 1, 2)
        assertEquals(mapOf("makanan" to 2_000L), vm.uiState.value.usage)
    }

    @Test fun `starts from custom categories and the saved order`() {
        dao.entities.value = listOf(CustomCategoryEntity(1, "Nongkrong", "hiburan", TransactionType.EXPENSE, 0))
        runBlocking { categories.saveOrder(listOf("custom_1")) }

        val vm = viewModel()

        assertEquals("Nongkrong", vm.uiState.value.items.first().label)
        assertEquals(DataLoadStatus.CONTENT, vm.uiState.value.loadStatus)
    }

    @Test fun `moving saves the new order`() {
        val vm = viewModel()
        vm.onEvent(CategoryEvent.Moved(4, 0))

        assertEquals(vm.keys(), savedOrder())
        assertEquals(Category.BELANJA.key, savedOrder().first())
    }

    @Test fun `the last order wins while an earlier write is still running`() {
        val gate = CompletableDeferred<Unit>()
        store.gate = gate
        val vm = viewModel()
        vm.onEvent(CategoryEvent.Moved(4, 0))
        vm.onEvent(CategoryEvent.Moved(0, 2))
        vm.onEvent(CategoryEvent.Moved(3, 1))
        gate.complete(Unit)

        assertEquals(vm.keys(), savedOrder())
    }

    @Test fun `a re-emitted stored order does not move cards back`() {
        val vm = viewModel()
        vm.onEvent(CategoryEvent.Moved(4, 0))
        val dragged = vm.keys()

        runBlocking { categories.saveOrder(listOf("makanan")) }
        transactions.transactions.value = listOf(tx(1, TransactionType.EXPENSE, "makanan", 1))

        assertEquals(dragged, vm.keys())
        assertEquals(1L, vm.uiState.value.usage["makanan"])
    }

    @Test fun `reset saves an empty order`() {
        val vm = viewModel()
        vm.onEvent(CategoryEvent.Moved(4, 0))
        vm.onEvent(CategoryEvent.Reset)

        assertEquals(emptyList<String>(), savedOrder())
        assertEquals(Category.orderable(emptyList()), vm.uiState.value.items)
    }

    @Test fun `failed save shows a message`() {
        store.failure = IOException("rahasia")
        val vm = viewModel()
        vm.onEvent(CategoryEvent.Moved(4, 0))

        assertEquals("Urutan belum tersimpan. Coba lagi.", vm.uiState.value.message)
        vm.onEvent(CategoryEvent.MessageShown)
        assertNull(vm.uiState.value.message)
    }

    @Test fun `read failure shows error and retry reloads`() {
        var fail = true
        val vm = viewModel(
            object : TransactionRepository by transactions {
                override fun observeRange(start: LocalDate, end: LocalDate) =
                    if (fail) flow { error("x") } else transactions.observeRange(start, end)
            },
        )
        assertEquals(DataLoadStatus.ERROR, vm.uiState.value.loadStatus)

        fail = false
        vm.onEvent(CategoryEvent.RetryClicked)
        assertEquals(DataLoadStatus.CONTENT, vm.uiState.value.loadStatus)
    }
}
