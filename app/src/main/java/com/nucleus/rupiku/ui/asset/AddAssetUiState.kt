package com.nucleus.rupiku.ui.asset

import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.PocketDraft
import com.nucleus.rupiku.ui.model.allocationRemainder

enum class AddAssetStep { SOURCE, DETAILS, POCKETS }

data class AddAssetUiState(
    val step: AddAssetStep = AddAssetStep.SOURCE,
    val source: AssetSource? = null,
    val provider: String = "",
    val name: String = "",
    val balance: KeypadExpression = KeypadExpression(),
    val pockets: List<PocketDraft> = listOf(PocketDraft(name = "Utama")),
) {
    val balanceValue: Long get() = balance.value ?: 0L
    val canSaveAsset: Boolean get() = name.isNotBlank() && balanceValue >= 0
    val unallocated: Long get() = allocationRemainder(balanceValue, pockets)
    val canSavePockets: Boolean get() = unallocated >= 0 && pockets.all { it.name.isNotBlank() }
}

sealed interface AddAssetEvent {
    data object Back : AddAssetEvent
    data class ProviderSelected(val source: AssetSource, val provider: String) : AddAssetEvent
    data class NameChanged(val name: String) : AddAssetEvent
    data class KeypadPressed(val key: KeypadKey) : AddAssetEvent
    data object SaveAssetClicked : AddAssetEvent
    data class PocketNameChanged(val index: Int, val name: String) : AddAssetEvent
    data class PocketAmountChanged(val index: Int, val amount: Long) : AddAssetEvent
    data object AddPocketClicked : AddAssetEvent
    data class RemovePocket(val index: Int) : AddAssetEvent
    data object SkipPocketsClicked : AddAssetEvent
    data object SavePocketsClicked : AddAssetEvent
    data object CloseSheet : AddAssetEvent
}

fun AddAssetUiState.reduce(event: AddAssetEvent): AddAssetUiState = when (event) {
    is AddAssetEvent.ProviderSelected -> copy(
        step = AddAssetStep.DETAILS,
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
    AddAssetEvent.SaveAssetClicked -> if (canSaveAsset) copy(step = AddAssetStep.POCKETS) else this
    is AddAssetEvent.PocketNameChanged -> copy(pockets = pockets.mapIndexed { i, p -> if (i == event.index) p.copy(name = event.name) else p })
    is AddAssetEvent.PocketAmountChanged -> copy(pockets = pockets.mapIndexed { i, p -> if (i == event.index) p.copy(amount = event.amount) else p })
    AddAssetEvent.AddPocketClicked -> copy(pockets = pockets + PocketDraft())
    is AddAssetEvent.RemovePocket -> copy(pockets = pockets.filterIndexed { i, _ -> i != event.index })
    AddAssetEvent.CloseSheet -> if (step == AddAssetStep.DETAILS) copy(step = AddAssetStep.SOURCE) else this
    AddAssetEvent.Back, AddAssetEvent.SkipPocketsClicked, AddAssetEvent.SavePocketsClicked -> this
}
