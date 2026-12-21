package com.nucleus.rupiku.ui.asset

import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.ui.model.AssetSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddAssetReducerTest {
    @Test fun `choosing a provider opens details with provider as name`() {
        val s = AddAssetUiState().reduce(AddAssetEvent.ProviderSelected(AssetSource.EWALLET, "OVO"))
        assertEquals(AddAssetStep.DETAILS, s.step)
        assertEquals("OVO", s.name)
    }

    @Test fun `Lainnya leaves the name empty and cash uses Tunai`() {
        assertEquals("", AddAssetUiState().reduce(AddAssetEvent.ProviderSelected(AssetSource.BANK, "Lainnya")).name)
        assertEquals("Tunai", AddAssetUiState().reduce(AddAssetEvent.ProviderSelected(AssetSource.CASH, "")).name)
    }

    @Test fun `save asset requires source and non-blank name`() {
        val details = AddAssetUiState(step = AddAssetStep.DETAILS, source = AssetSource.BANK, name = "")
        assertFalse(details.canSaveAsset)
        val named = details.reduce(AddAssetEvent.NameChanged("BCA")).reduce(AddAssetEvent.KeypadPressed(KeypadKey.Digit(5)))
        assertTrue(named.canSaveAsset)
        assertEquals(5L, named.balanceValue)
    }

    @Test fun `closing details returns to source`() {
        assertEquals(AddAssetStep.SOURCE, AddAssetUiState(step = AddAssetStep.DETAILS).reduce(AddAssetEvent.CloseSheet).step)
    }
}
