package com.nucleus.rupiku.ui.asset

import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class AssetDetailReducerTest {
    private val state = AssetDetailUiState(asset = SampleData.assets.first(), recent = SampleData.transactions)

    @Test fun `opening the editor copies the pockets`() {
        assertEquals(listOf("Utama", "Tabungan"), state.reduce(AssetDetailEvent.EditPocketsClicked).editor?.map { it.name })
    }

    @Test fun `opening the editor on an asset without pockets starts with Utama draft`() {
        val emptyAsset = AssetUi(99, "OVO", AssetSource.EWALLET, 500_000, emptyList())
        val s = AssetDetailUiState(asset = emptyAsset, recent = emptyList())
            .reduce(AssetDetailEvent.EditPocketsClicked)
        assertEquals(listOf("Utama"), s.editor?.map { it.name })
    }

    @Test fun `saving pockets updates the asset and closes the editor`() {
        val emptyAsset = AssetUi(99, "OVO", AssetSource.EWALLET, 500_000, emptyList())
        val s = AssetDetailUiState(asset = emptyAsset, recent = emptyList())
            .reduce(AssetDetailEvent.EditPocketsClicked)
            .reduce(AssetDetailEvent.PocketAmountChanged(0, 300_000))
            .reduce(AssetDetailEvent.SavePocketsClicked)
        assertNull(s.editor)
        assertEquals(1, s.asset.pockets.size)
        assertEquals("Utama", s.asset.pockets.first().name)
        assertEquals(300_000L, s.asset.pockets.first().balance)
        assertEquals(200_000L, s.asset.unallocated)
    }

    @Test fun `over-allocation blocks saving`() {
        val s = state.reduce(AssetDetailEvent.EditPocketsClicked).reduce(AssetDetailEvent.PocketAmountChanged(1, 1_100_000))
        assertEquals(-100_000L, s.editorRemainder)
        assertFalse(s.canSaveEditor)
    }

    @Test fun `closing the editor discards it`() {
        assertNull(state.reduce(AssetDetailEvent.EditPocketsClicked).reduce(AssetDetailEvent.CloseEditor).editor)
    }
}
