package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeBudgetRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BudgetViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test fun `lists all budgets and custom categories`() {
        val budgets = FakeBudgetRepository().apply { budgets.value = listOf(budget(1), budget(2, finished = true)) }
        val state = BudgetViewModel(budgets, FakeAssetRepository(), categories(), MutableStateFlow(TODAY)).uiState.value

        assertEquals(DataLoadStatus.CONTENT, state.loadStatus)
        assertEquals(listOf(1L, 2L), state.budgets.map { it.id })
        assertTrue(state.categoryChoices.any { it.label == "Kos" })
    }
}
