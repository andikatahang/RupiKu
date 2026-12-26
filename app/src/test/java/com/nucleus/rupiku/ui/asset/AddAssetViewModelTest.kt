package com.nucleus.rupiku.ui.asset

import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AddAssetViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repo = FakeAssetRepository()
    private val viewModel = AddAssetViewModel(repo)

    private fun fillBca() {
        viewModel.onEvent(AddAssetEvent.ProviderSelected(AssetSource.BANK, "BCA"))
        viewModel.onEvent(AddAssetEvent.KeypadPressed(KeypadKey.Digit(5)))
        repeat(2) { viewModel.onEvent(AddAssetEvent.KeypadPressed(KeypadKey.TripleZero)) }
    }

    @Test fun `saving BCA stores it once and exposes the new id`() {
        fillBca()
        viewModel.onEvent(AddAssetEvent.SaveAssetClicked)
        viewModel.onEvent(AddAssetEvent.SaveAssetClicked)

        val saved = repo.added.single()
        assertEquals("BCA", saved.name)
        assertEquals("BCA", saved.provider)
        assertEquals("BANK", saved.source)
        assertEquals(5_000_000L, saved.balance)
        assertEquals(SaveMorphStatus.SUCCESS, viewModel.uiState.value.saveStatus)
        assertEquals(saved.id, viewModel.uiState.value.savedAssetId)

        viewModel.onEvent(AddAssetEvent.SaveSettled)
        assertEquals(AddAssetStep.SOURCE, viewModel.uiState.value.step)
        assertEquals(SaveMorphStatus.IDLE, viewModel.uiState.value.saveStatus)
        assertEquals(saved.id, viewModel.uiState.value.savedAssetId)
    }

    @Test fun `failed save keeps the sheet with a message`() {
        repo.failure = IllegalStateException("rahasia")
        fillBca()
        viewModel.onEvent(AddAssetEvent.SaveAssetClicked)

        assertEquals(SaveMorphStatus.ERROR, viewModel.uiState.value.saveStatus)
        assertEquals("Aset belum tersimpan. Coba lagi.", viewModel.uiState.value.message)

        viewModel.onEvent(AddAssetEvent.SaveSettled)
        assertEquals(AddAssetStep.DETAILS, viewModel.uiState.value.step)
        assertEquals(SaveMorphStatus.IDLE, viewModel.uiState.value.saveStatus)
        assertNull(viewModel.uiState.value.savedAssetId)
    }
}
