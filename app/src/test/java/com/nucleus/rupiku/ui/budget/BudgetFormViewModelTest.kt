package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeBudgetRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class BudgetFormViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val assets = FakeAssetRepository().apply { assets.value = listOf(BCA) }
    private val budgets = FakeBudgetRepository()

    private fun viewModel(id: Long? = null, category: String? = null) =
        BudgetFormViewModel(id, category, budgets, assets, categories(), MutableStateFlow(TODAY))

    @Test fun `value limit is saved as the ratio, once`() {
        val vm = viewModel(category = "makanan")
        vm.onEvent(BudgetFormEvent.NameChanged("Makan"))
        vm.onEvent(BudgetFormEvent.SourceChosen(FundSource(1, null)))
        vm.onEvent(BudgetFormEvent.LimitTypeSelected(LimitType.VALUE))
        vm.onEvent(BudgetFormEvent.ValueChanged("0,25"))
        assertEquals(500_000L, vm.uiState.value.limitAmount)

        vm.onEvent(BudgetFormEvent.SaveClicked)
        vm.onEvent(BudgetFormEvent.SaveClicked)

        val input = budgets.added.single().first
        assertEquals(LimitType.VALUE, input.limitType)
        assertEquals(BigDecimal("0.25"), input.limitValue)
        assertEquals(SaveMorphStatus.SUCCESS, vm.uiState.value.saveStatus)
    }

    @Test fun `initial category accepts custom ones and ignores unknown or income ones`() {
        assertEquals("Kos", viewModel(category = "custom_1").uiState.value.category?.label)
        assertNull(viewModel(category = "tidak_ada").uiState.value.category)
        assertNull(viewModel(category = "gaji").uiState.value.sheet)
    }

    @Test fun `editing a value budget restores the ratio and keeps the frozen limit until changed`() {
        budgets.budgets.value = listOf(budget(1, LimitType.VALUE, "0.25", limitAmount = 300_000))
        val vm = viewModel(id = 1)
        assertEquals(LimitType.VALUE, vm.uiState.value.limitType)
        assertEquals("0,25", vm.uiState.value.valueInput)
        assertEquals(Category.MAKANAN, vm.uiState.value.category)
        assertEquals(300_000L, vm.uiState.value.limitAmount)

        vm.onEvent(BudgetFormEvent.ValueChanged("0,5"))
        assertEquals(1_000_000L, vm.uiState.value.limitAmount)
    }

    @Test fun `editing loads once and updates through the repository`() {
        budgets.budgets.value = listOf(budget(1))
        val vm = viewModel(id = 1)
        assertEquals("500000", vm.uiState.value.rupiahInput)

        vm.onEvent(BudgetFormEvent.NameChanged("Jajan"))
        budgets.budgets.value = listOf(budget(1, limitValue = "900000", limitAmount = 900_000))
        assertEquals("Jajan", vm.uiState.value.name)
        assertEquals("500000", vm.uiState.value.rupiahInput)

        vm.onEvent(BudgetFormEvent.SaveClicked)
        assertEquals("Jajan", budgets.updated.single().second.name)
    }

    @Test fun `a missing budget cannot be edited`() {
        assertEquals(DataLoadStatus.ERROR, viewModel(id = 9).uiState.value.loadStatus)
    }

    @Test fun `save failure shows a message and allows retry`() {
        budgets.failure = IllegalStateException("rahasia")
        val vm = viewModel(category = "makanan")
        vm.onEvent(BudgetFormEvent.NameChanged("Makan"))
        vm.onEvent(BudgetFormEvent.RupiahChanged("1000"))
        vm.onEvent(BudgetFormEvent.SaveClicked)
        assertEquals("Bajet belum tersimpan. Coba lagi.", vm.uiState.value.message)

        vm.onEvent(BudgetFormEvent.SaveSettled)
        assertEquals(SaveMorphStatus.IDLE, vm.uiState.value.saveStatus)
    }
}
