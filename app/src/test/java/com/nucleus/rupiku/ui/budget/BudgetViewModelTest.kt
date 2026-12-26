package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeBudgetRepository
import com.nucleus.rupiku.ui.testing.FakeCustomCategoryDao
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class BudgetViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test fun `splits active and finished budgets and lists custom categories`() {
        val budgets = FakeBudgetRepository().apply { budgets.value = listOf(budget(1), budget(2, finished = true)) }
        val state = BudgetViewModel(budgets, FakeAssetRepository(), categories(), MutableStateFlow(TODAY)).uiState.value

        assertEquals(DataLoadStatus.CONTENT, state.loadStatus)
        assertEquals(listOf(1L), state.budgets.map { it.id })
        assertEquals(listOf(2L), state.finished.map { it.id })
        assertTrue(state.categoryChoices.any { it.label == "Kos" })
    }

    @Test fun `kategori baru tersimpan lalu siap dibuka di form bajet`() {
        val vm = BudgetViewModel(FakeBudgetRepository(), FakeAssetRepository(), categories(), MutableStateFlow(TODAY))
        vm.onEvent(BudgetEvent.AddClicked)
        vm.onEvent(BudgetEvent.NewCategoryClicked)
        assertFalse(vm.uiState.value.categoryPickerOpen)
        vm.onEvent(BudgetEvent.NewCategoryNameChanged("kos"))
        vm.onEvent(BudgetEvent.NewCategoryIconPicked(Category.HIBURAN))
        vm.onEvent(BudgetEvent.NewCategoryConfirmed)
        assertNull(vm.uiState.value.createdCategory)

        vm.onEvent(BudgetEvent.NewCategoryNameChanged("Nongkrong"))
        vm.onEvent(BudgetEvent.NewCategoryConfirmed)
        assertEquals("Nongkrong", vm.uiState.value.createdCategory?.label)
        assertFalse(vm.uiState.value.newCategoryOpen)
        vm.onEvent(BudgetEvent.CreatedCategoryOpened)
        assertNull(vm.uiState.value.createdCategory)
    }

    @Test fun `gagal membuat kategori menutup pop-up dan menampilkan pesan`() {
        val dao = FakeCustomCategoryDao().apply { failure = IOException("disk penuh") }
        val vm = BudgetViewModel(FakeBudgetRepository(), FakeAssetRepository(), categories(dao), MutableStateFlow(TODAY))
        vm.confirmNewCategory("Nongkrong")

        assertFalse(vm.uiState.value.newCategoryOpen)
        assertNull(vm.uiState.value.createdCategory)
        assertEquals("Kategori gagal dibuat. Coba lagi.", vm.uiState.value.message)
        vm.onEvent(BudgetEvent.MessageShown)
        assertNull(vm.uiState.value.message)
    }

    @Test fun `nama kategori jenis lain ditolak dan pop-up ditutup`() {
        val dao = FakeCustomCategoryDao()
        val vm = BudgetViewModel(FakeBudgetRepository(), FakeAssetRepository(), categories(dao), MutableStateFlow(TODAY))
        vm.confirmNewCategory("Gaji")

        assertFalse(vm.uiState.value.newCategoryOpen)
        assertNull(vm.uiState.value.createdCategory)
        assertNull(vm.uiState.value.message)
        assertTrue(dao.inserted.isEmpty())
    }

    private fun BudgetViewModel.confirmNewCategory(name: String) {
        onEvent(BudgetEvent.NewCategoryClicked)
        onEvent(BudgetEvent.NewCategoryNameChanged(name))
        onEvent(BudgetEvent.NewCategoryIconPicked(Category.HIBURAN))
        onEvent(BudgetEvent.NewCategoryConfirmed)
    }
}
