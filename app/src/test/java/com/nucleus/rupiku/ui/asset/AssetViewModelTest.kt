package com.nucleus.rupiku.ui.asset

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.AssetUsage
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.PocketInput
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeBudgetRepository
import com.nucleus.rupiku.ui.testing.FakeCustomCategoryDao
import com.nucleus.rupiku.ui.testing.FakeTransactionRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AssetViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 22)
    private val assets = FakeAssetRepository().apply { assets.value = listOf(bca(1_000_000)) }
    private val transactions = FakeTransactionRepository()
    private val budgets = FakeBudgetRepository()
    private val categories = CategoryRepository(
        FakeCustomCategoryDao(),
        UserPreferencesRepository(object : DataStore<Preferences> {
            override val data = flowOf(emptyPreferences())
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                error("tidak dipakai")
        }),
    )

    private fun viewModel(id: Long = 1, repo: TransactionRepository = transactions) =
        AssetViewModel(id, assets, repo, budgets, categories, MutableStateFlow(today))

    private fun bca(balance: Long, pockets: List<PocketEntity> = emptyList()) =
        AssetWithPockets(AssetEntity(1, "BCA", "BCA", "BANK", balance), pockets)

    private fun budget(id: Long, name: String, pocketId: Long, finished: Boolean = false) = BudgetWithUsage(
        BudgetEntity(
            id = id, name = name, category = "makanan", sourceAssetId = 1, sourcePocketId = pocketId,
            limitType = LimitType.RUPIAH, limitValue = BigDecimal(100_000), limitAmount = 100_000,
            period = BudgetPeriodType.MONTHLY, repeat = true, dailyMode = false, finished = finished,
            startDate = today.withDayOfMonth(1), endDate = today.withDayOfMonth(31),
        ),
        used = 0,
    )

    private fun tx(id: Long) = TransactionEntity(
        id = id, type = TransactionType.EXPENSE, amount = 1_000, date = today, recordedAt = 0,
        note = "", category = "makanan", assetId = 1,
    )

    @Test fun `shows the asset, five newest transactions, and notes of active budgets`() {
        assets.assets.value = listOf(bca(1_000_000, listOf(PocketEntity(11, 1, "Utama", 500_000))))
        transactions.transactions.value = (1L..7L).map(::tx)
        budgets.budgets.value = listOf(
            budget(1, "Makanan", 11),
            budget(2, "Jajan", 11),
            budget(3, "Lama", 11, finished = true),
        )

        val state = viewModel().uiState.value

        assertEquals(DataLoadStatus.CONTENT, state.loadStatus)
        assertEquals("BCA", state.asset.name)
        assertEquals(listOf(7L, 6L, 5L, 4L, 3L), state.recent.map { it.id })
        assertEquals(mapOf(11L to "Sumber dana bajet Makanan, Jajan"), state.pocketNotes)
    }

    @Test fun `unknown asset id is missing`() {
        assertTrue(viewModel(id = 99).uiState.value.isMissing)
    }

    @Test fun `deleting warns first, reports a failure, then closes the screen`() {
        val vm = viewModel()
        vm.onEvent(AssetDetailEvent.DeleteClicked)
        assertEquals(AssetUsage(2, 1), vm.uiState.value.deleteUsage)
        vm.onEvent(AssetDetailEvent.DeleteDismissed)
        assertNull(vm.uiState.value.deleteUsage)
        assertTrue(assets.deleted.isEmpty())

        assets.failure = IllegalStateException("rahasia")
        vm.onEvent(AssetDetailEvent.DeleteConfirmed)
        assertEquals("Aset gagal dihapus. Coba lagi.", vm.uiState.value.message)

        assets.failure = null
        vm.onEvent(AssetDetailEvent.DeleteConfirmed)
        assertEquals(listOf(1L), assets.deleted)
        assertTrue(vm.uiState.value.isMissing)
    }

    @Test fun `edit asset opens rename sheet and cancel closes it`() {
        val vm = viewModel()
        vm.onEvent(AssetDetailEvent.EditAssetClicked)
        assertEquals("BCA", vm.uiState.value.editName)
        vm.onEvent(AssetDetailEvent.CloseEditAsset)
        assertNull(vm.uiState.value.editName)
    }

    @Test fun `opening the editor drops the leftover page message`() {
        val vm = viewModel()
        vm.onEvent(AssetDetailEvent.EditAssetClicked)
        vm.onEvent(AssetDetailEvent.EditPocketsClicked)
        assertNull(vm.uiState.value.message)
    }

    @Test fun `saving pockets stores them and closes the editor only after settling`() {
        val vm = viewModel()
        vm.onEvent(AssetDetailEvent.EditPocketsClicked)
        vm.onEvent(AssetDetailEvent.PocketAmountChanged(0, 500_000))
        vm.onEvent(AssetDetailEvent.SavePocketsClicked)
        vm.onEvent(AssetDetailEvent.SavePocketsClicked)

        assertEquals(listOf(1L to listOf(PocketInput(null, "Utama", 500_000))), assets.savedPockets)
        assertEquals(SaveMorphStatus.SUCCESS, vm.uiState.value.saveStatus)
        assertEquals(1, vm.uiState.value.editor?.size)

        vm.onEvent(AssetDetailEvent.SaveSettled)
        assertNull(vm.uiState.value.editor)
        assertEquals(SaveMorphStatus.IDLE, vm.uiState.value.saveStatus)
    }

    @Test fun `existing pocket ids are sent back so they survive`() {
        assets.assets.value = listOf(bca(1_000_000, listOf(PocketEntity(11, 1, "Utama", 500_000))))
        val vm = viewModel()
        vm.onEvent(AssetDetailEvent.EditPocketsClicked)
        vm.onEvent(AssetDetailEvent.SavePocketsClicked)

        assertEquals(listOf(PocketInput(11, "Utama", 500_000)), assets.savedPockets.single().second)
    }

    @Test fun `balance change keeps the editor input and recomputes the remainder`() {
        val vm = viewModel()
        vm.onEvent(AssetDetailEvent.EditPocketsClicked)
        vm.onEvent(AssetDetailEvent.PocketAmountChanged(0, 500_000))

        assets.assets.value = listOf(bca(800_000))

        assertEquals(500_000L, vm.uiState.value.editor?.single()?.amount)
        assertEquals(300_000L, vm.uiState.value.editorRemainder)
    }

    @Test fun `failed save keeps the editor open with a message`() {
        assets.failure = IllegalStateException("rahasia")
        val vm = viewModel()
        vm.onEvent(AssetDetailEvent.EditPocketsClicked)
        vm.onEvent(AssetDetailEvent.SavePocketsClicked)

        assertEquals(SaveMorphStatus.ERROR, vm.uiState.value.saveStatus)
        assertEquals("Kantong belum tersimpan. Coba lagi.", vm.uiState.value.message)

        vm.onEvent(AssetDetailEvent.SaveSettled)
        assertEquals(1, vm.uiState.value.editor?.size)
        assertEquals(SaveMorphStatus.IDLE, vm.uiState.value.saveStatus)
    }

    @Test fun `read failure shows error and retry reloads`() {
        var fail = true
        val vm = viewModel(
            repo = object : TransactionRepository by transactions {
                override fun observeByAsset(assetId: Long) =
                    if (fail) flow { error("x") } else transactions.observeByAsset(assetId)
            },
        )
        assertEquals(DataLoadStatus.ERROR, vm.uiState.value.loadStatus)

        fail = false
        vm.onEvent(AssetDetailEvent.RetryClicked)
        assertEquals(DataLoadStatus.CONTENT, vm.uiState.value.loadStatus)
    }

    @Test fun `edit asset renames and closes sheet after save settles`() {
        val vm = viewModel()
        vm.onEvent(AssetDetailEvent.EditAssetClicked)
        assertEquals("BCA", vm.uiState.value.editName)

        vm.onEvent(AssetDetailEvent.EditAssetNameChanged("BCA Tabungan"))
        vm.onEvent(AssetDetailEvent.SaveAssetNameClicked)

        assertEquals(listOf(1L to "BCA Tabungan"), assets.renamed)
        assertEquals(SaveMorphStatus.SUCCESS, vm.uiState.value.saveStatus)
        assertEquals("BCA Tabungan", vm.uiState.value.asset.name)

        vm.onEvent(AssetDetailEvent.SaveSettled)
        assertNull(vm.uiState.value.editName)
        assertEquals(SaveMorphStatus.IDLE, vm.uiState.value.saveStatus)
    }

    @Test fun `edit asset rejects duplicate name of another asset`() {
        assets.assets.value = listOf(
            bca(1_000_000),
            AssetWithPockets(AssetEntity(2, "GoPay", "GoPay", "EWALLET", 200_000), emptyList()),
        )
        val vm = viewModel()
        vm.onEvent(AssetDetailEvent.EditAssetClicked)
        vm.onEvent(AssetDetailEvent.EditAssetNameChanged("gopay"))

        assertEquals("Nama ini sudah dipakai aset lain.", vm.uiState.value.editNameError)
        assertTrue(!vm.uiState.value.canSaveEditName)
    }

    @Test fun `delete from edit closes edit sheet and opens delete confirmation`() {
        val vm = viewModel()
        vm.onEvent(AssetDetailEvent.EditAssetClicked)
        vm.onEvent(AssetDetailEvent.DeleteFromEditClicked)

        assertNull(vm.uiState.value.editName)
        assertEquals(AssetUsage(transactions = 2, bills = 1), vm.uiState.value.deleteUsage)
    }
}
