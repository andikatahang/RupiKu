package com.nucleus.rupiku.ui.asset

import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.ui.model.AssetSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddAssetReducerTest {
    @Test fun `choosing a provider opens details with provider as name`() {
        val s = AddAssetUiState().reduce(AddAssetEvent.ProviderSelected(AssetSource.BANK, "BCA"))
        assertEquals(AddAssetStep.DETAILS, s.step)
        assertEquals("BCA", s.name)
    }

    @Test fun `Lainnya leaves the name empty and cash uses Tunai`() {
        assertEquals("", AddAssetUiState().reduce(AddAssetEvent.ProviderSelected(AssetSource.BANK, "Lainnya")).name)
        assertEquals("Tunai", AddAssetUiState().reduce(AddAssetEvent.ProviderSelected(AssetSource.CASH, "")).name)
    }

    @Test fun `save asset needs a name and moves to pockets`() {
        val details = AddAssetUiState(step = AddAssetStep.DETAILS, source = AssetSource.BANK, name = "")
        assertFalse(details.canSaveAsset)
        val named = details.reduce(AddAssetEvent.NameChanged("BCA")).reduce(AddAssetEvent.KeypadPressed(KeypadKey.Digit(5)))
        assertTrue(named.canSaveAsset)
        assertEquals(AddAssetStep.POCKETS, named.reduce(AddAssetEvent.SaveAssetClicked).step)
    }

    @Test fun `pockets cannot exceed balance`() {
        val s = AddAssetUiState(step = AddAssetStep.POCKETS, name = "BCA")
            .reduce(AddAssetEvent.KeypadPressed(KeypadKey.Digit(5)))
            .reduce(AddAssetEvent.PocketAmountChanged(0, 6))
        assertEquals(-1L, s.unallocated)
        assertFalse(s.canSavePockets)
    }

    @Test fun `add and remove pocket rows`() {
        val s = AddAssetUiState().reduce(AddAssetEvent.AddPocketClicked)
        assertEquals(2, s.pockets.size)
        assertEquals(1, s.reduce(AddAssetEvent.RemovePocket(1)).pockets.size)
    }

    @Test fun `removing a pocket raises the unallocated remainder by its amount`() {
        val s = AddAssetUiState(step = AddAssetStep.POCKETS, name = "BCA")
            .reduce(AddAssetEvent.KeypadPressed(KeypadKey.Digit(9)))
            .reduce(AddAssetEvent.AddPocketClicked)
            .reduce(AddAssetEvent.PocketAmountChanged(1, 4))
        assertEquals(s.unallocated + 4, s.reduce(AddAssetEvent.RemovePocket(1)).unallocated)
    }

    @Test fun `closing details returns to source`() {
        assertEquals(AddAssetStep.SOURCE, AddAssetUiState(step = AddAssetStep.DETAILS).reduce(AddAssetEvent.CloseSheet).step)
    }
}
