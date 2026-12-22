package com.nucleus.rupiku.ui.asset

import androidx.lifecycle.ViewModel
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.ui.common.launchSave
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AddAssetViewModel(private val assets: AssetRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(AddAssetUiState())
    val uiState: StateFlow<AddAssetUiState> = _uiState.asStateFlow()

    fun onEvent(event: AddAssetEvent) {
        if (event == AddAssetEvent.SaveAssetClicked) save() else _uiState.update { it.reduce(event) }
    }

    private fun save() {
        val state = _uiState.value
        val source = state.source ?: return
        if (state.saveStatus != SaveMorphStatus.IDLE || !state.canSaveAsset) return
        launchSave(
            errorMessage = { "Aset belum tersimpan. Coba lagi." },
            onStatus = { status, message -> _uiState.update { it.copy(saveStatus = status, message = message) } },
        ) {
            val id = assets.addAsset(state.name, state.provider, source.name, state.balanceValue)
            _uiState.update { it.copy(savedAssetId = id) }
        }
    }
}
