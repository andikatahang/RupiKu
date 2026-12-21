package com.nucleus.rupiku.ui.asset

import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.PocketDraft
import com.nucleus.rupiku.ui.model.PocketUi
import com.nucleus.rupiku.ui.model.TransactionUi
import com.nucleus.rupiku.ui.model.allocationRemainder

data class AssetDetailUiState(
    val asset: AssetUi,
    val recent: List<TransactionUi>,
    /** Catatan kecil per kantong, misalnya "Sumber dana bajet Makanan". */
    val pocketNotes: Map<Long, String> = emptyMap(),
    /** Isian Atur/Tambah kantong; null jika lembar tertutup. */
    val editor: List<PocketDraft>? = null,
    /** Semua aset, untuk nama tujuan pada baris Pindah dana di "Terakhir di aset ini". */
    val allAssets: List<AssetUi> = listOf(asset),
) {
    val editorRemainder: Long get() = allocationRemainder(asset.balance, editor.orEmpty())
    val canSaveEditor: Boolean get() = editor != null && editorRemainder >= 0 && editor.all { it.name.isNotBlank() }
}

sealed interface AssetDetailEvent {
    data object Back : AssetDetailEvent
    data object EditAssetClicked : AssetDetailEvent
    data object TransferClicked : AssetDetailEvent
    data object EditPocketsClicked : AssetDetailEvent
    data class PocketNameChanged(val index: Int, val name: String) : AssetDetailEvent
    data class PocketAmountChanged(val index: Int, val amount: Long) : AssetDetailEvent
    data object AddPocketClicked : AssetDetailEvent
    data class RemovePocket(val index: Int) : AssetDetailEvent
    data object SavePocketsClicked : AssetDetailEvent
    data object CloseEditor : AssetDetailEvent
    data class TransactionClicked(val id: Long) : AssetDetailEvent
}

fun AssetDetailUiState.reduce(event: AssetDetailEvent): AssetDetailUiState = when (event) {
    AssetDetailEvent.EditPocketsClicked -> copy(
        editor = if (asset.pockets.isEmpty()) {
            listOf(PocketDraft(name = "Utama"))
        } else {
            asset.pockets.map { PocketDraft(it.id, it.name, it.balance) }
        },
    )
    is AssetDetailEvent.PocketNameChanged -> copy(editor = editor?.mapIndexed { i, p -> if (i == event.index) p.copy(name = event.name) else p })
    is AssetDetailEvent.PocketAmountChanged -> copy(editor = editor?.mapIndexed { i, p -> if (i == event.index) p.copy(amount = event.amount) else p })
    AssetDetailEvent.AddPocketClicked -> copy(editor = editor?.plus(PocketDraft()))
    is AssetDetailEvent.RemovePocket -> copy(editor = editor?.filterIndexed { i, _ -> i != event.index })
    AssetDetailEvent.CloseEditor -> copy(editor = null)
    AssetDetailEvent.SavePocketsClicked -> if (canSaveEditor && editor != null) {
        var nextId = (asset.pockets.maxOfOrNull { it.id } ?: (asset.id * 10L)) + 1L
        val updatedPockets = editor.map { draft ->
            PocketUi(id = draft.id ?: nextId++, name = draft.name.trim(), balance = draft.amount)
        }
        val updatedAsset = asset.copy(pockets = updatedPockets)
        copy(
            asset = updatedAsset,
            allAssets = allAssets.map { if (it.id == updatedAsset.id) updatedAsset else it },
            editor = null,
        )
    } else {
        this
    }
    AssetDetailEvent.Back, AssetDetailEvent.EditAssetClicked, AssetDetailEvent.TransferClicked,
    is AssetDetailEvent.TransactionClicked -> this
}
