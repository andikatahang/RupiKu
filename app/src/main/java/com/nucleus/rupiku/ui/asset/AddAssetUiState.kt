package com.nucleus.rupiku.ui.asset

import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetSource

enum class AddAssetStep { SOURCE, DETAILS }

data class AddAssetUiState(
    val step: AddAssetStep = AddAssetStep.SOURCE,
    val source: AssetSource? = null,
    val provider: String = "",
    val name: String = "",
    val balance: KeypadExpression = KeypadExpression(),
    val saveStatus: SaveMorphStatus = SaveMorphStatus.IDLE,
    val message: String? = null,
    /** Terisi setelah tersimpan; tujuan Detail aset. */
    val savedAssetId: Long? = null,
) {
    val balanceValue: Long get() = balance.value ?: 0L
    val canSaveAsset: Boolean get() = source != null && name.isNotBlank() && balanceValue >= 0
}

sealed interface AddAssetEvent {
    data object Back : AddAssetEvent
    data class ProviderSelected(val source: AssetSource, val provider: String) : AddAssetEvent
    data class NameChanged(val name: String) : AddAssetEvent
    data class KeypadPressed(val key: KeypadKey) : AddAssetEvent
    data object SaveAssetClicked : AddAssetEvent
    data object CloseSheet : AddAssetEvent
    data object SaveSettled : AddAssetEvent
}

fun AddAssetUiState.reduce(event: AddAssetEvent): AddAssetUiState = when (event) {
    is AddAssetEvent.ProviderSelected -> copy(
        step = AddAssetStep.DETAILS,
        message = null,
        source = event.source,
        provider = event.provider,
        name = when {
            event.source == AssetSource.CASH -> "Tunai"
            event.provider == "Lainnya" -> ""
            else -> event.provider
        },
    )
    is AddAssetEvent.NameChanged -> copy(name = event.name)
    is AddAssetEvent.KeypadPressed -> copy(balance = balance.press(event.key))
    AddAssetEvent.CloseSheet -> if (step == AddAssetStep.DETAILS) {
        copy(step = AddAssetStep.SOURCE, saveStatus = SaveMorphStatus.IDLE, message = null)
    } else {
        this
    }
    // Sukses: lembar sudah turun, jadi dibuang dari state. Gagal: lembar tetap terbuka.
    AddAssetEvent.SaveSettled -> copy(
        step = if (saveStatus == SaveMorphStatus.SUCCESS) AddAssetStep.SOURCE else step,
        saveStatus = SaveMorphStatus.IDLE,
    )
    AddAssetEvent.Back, AddAssetEvent.SaveAssetClicked -> this
}
