package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeBudgetRepository
import com.nucleus.rupiku.ui.testing.FakeTransactionRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class BudgetDetailViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val budgets = FakeBudgetRepository().apply { budgets.value = listOf(budget(1)) }
    private val transactions = FakeTransactionRepository()

    private fun viewModel() = BudgetDetailViewModel(
        1, budgets, transactions, FakeAssetRepository(), categories(), MutableStateFlow(TODAY),
    )

    private fun tx(
        id: Long,
        type: TransactionType = TransactionType.EXPENSE,
        category: String = "makanan",
        date: LocalDate = TODAY,
        budgetId: Long? = 1,
    ) = TransactionEntity(
        id = id, type = type, amount = 1_000, date = date, recordedAt = 0,
        note = "", category = category, assetId = 1, budgetId = budgetId,
    )

    @Test fun `shows only expenses of the budget inside the period`() {
        transactions.transactions.value = listOf(
            tx(1),
            tx(2, budgetId = 2),
            tx(3, date = TODAY.minusMonths(1)),
            tx(4, type = TransactionType.INCOME),
        )
        assertEquals(listOf(1L), viewModel().uiState.value.transactions.map { it.id })
    }

    @Test fun `deleting marks the budget missing`() {
        val vm = viewModel()
        vm.onEvent(BudgetDetailEvent.DeleteClicked)
        vm.onEvent(BudgetDetailEvent.DeleteConfirmed)

        assertEquals(listOf(1L), budgets.deleted)
        assertTrue(vm.uiState.value.isMissing)
        assertFalse(vm.uiState.value.confirmDelete)
    }

    @Test fun `delete failure keeps the screen open with a message`() {
        budgets.failure = IllegalStateException("rahasia")
        val vm = viewModel()
        vm.onEvent(BudgetDetailEvent.DeleteConfirmed)

        assertNotNull(vm.uiState.value.message)
        assertFalse(vm.uiState.value.isMissing)

        budgets.failure = null
        vm.onEvent(BudgetDetailEvent.DeleteConfirmed)
        assertTrue(vm.uiState.value.isMissing)
    }
}
