package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeBudgetRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test fun `rupiah limit is saved without fund source and auto repeats, once`() {
        val vm = viewModel(category = "makanan")
        vm.onEvent(BudgetFormEvent.NameChanged("Makan"))
        vm.onEvent(BudgetFormEvent.RupiahChanged("500.000"))
        assertEquals(500_000L, vm.uiState.value.limitAmount)

        vm.onEvent(BudgetFormEvent.SaveClicked)
        vm.onEvent(BudgetFormEvent.SaveClicked)

        val input = budgets.added.single().first
        assertNull(input.source)
        assertEquals(LimitType.RUPIAH, input.limitType)
        assertEquals(BigDecimal(500_000L), input.limitValue)
        assertTrue(input.repeat)
        assertEquals(SaveMorphStatus.SUCCESS, vm.uiState.value.saveStatus)
    }

    @Test fun `initial category accepts custom ones and ignores unknown or income ones`() {
        assertEquals("Kos", viewModel(category = "custom_1").uiState.value.category?.label)
        assertNull(viewModel(category = "tidak_ada").uiState.value.category)
        assertNull(viewModel(category = "gaji").uiState.value.sheet)
    }

    @Test fun `editing a legacy value budget migrates to rupiah limit without source`() {
        budgets.budgets.value = listOf(budget(1, LimitType.VALUE, "0.25", limitAmount = 300_000))
        val vm = viewModel(id = 1)
        assertEquals("300000", vm.uiState.value.rupiahInput)
        assertEquals(Category.MAKANAN, vm.uiState.value.category)
        assertEquals(300_000L, vm.uiState.value.limitAmount)

        vm.onEvent(BudgetFormEvent.RupiahChanged("1.000.000"))
        assertEquals(1_000_000L, vm.uiState.value.limitAmount)

        vm.onEvent(BudgetFormEvent.SaveClicked)
        val updated = budgets.updated.single().second
        assertNull(updated.source)
        assertEquals(LimitType.RUPIAH, updated.limitType)
        assertEquals(BigDecimal(1_000_000L), updated.limitValue)
        assertTrue(updated.repeat)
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
