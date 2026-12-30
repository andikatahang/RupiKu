package com.nucleus.rupiku.ui.asset

import com.nucleus.rupiku.data.repository.AssetUsage
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.PocketDraft
import com.nucleus.rupiku.ui.model.TransactionUi
import com.nucleus.rupiku.ui.model.allocationRemainder

const val MAX_ASSET_NAME = 30

data class AssetDetailUiState(
    val asset: AssetUi,
    val recent: List<TransactionUi>,
    /** Catatan kecil per kantong, misalnya "Sumber dana bajet Makanan". */
    val pocketNotes: Map<Long, String> = emptyMap(),
    /** Isian Atur/Tambah kantong; null jika lembar tertutup. */
    val editor: List<PocketDraft>? = null,
    /** Isian Ubah nama aset; null jika lembar tertutup. */
    val editName: String? = null,
    /** Semua aset, untuk nama tujuan pada baris Pindah dana di "Terakhir di aset ini". */
    val allAssets: List<AssetUi> = listOf(asset),
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
    val saveStatus: SaveMorphStatus = SaveMorphStatus.IDLE,
    val message: String? = null,
    val isMissing: Boolean = false,
    /** Terisi saat peringatan hapus terbuka. */
    val deleteUsage: AssetUsage? = null,
) {
    val editorRemainder: Long get() = allocationRemainder(asset.balance, editor.orEmpty())
    val canSaveEditor: Boolean get() = editor != null && editorRemainder >= 0 && editor.all { it.name.isNotBlank() }

    val editNameError: String?
        get() {
            val trimmed = editName?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val taken = allAssets.any { it.id != asset.id && it.name.trim().equals(trimmed, ignoreCase = true) }
            return if (taken) "Nama ini sudah dipakai aset lain." else null
        }

    val canSaveEditName: Boolean
        get() = editName != null && editName.trim().isNotEmpty() && editName.length <= MAX_ASSET_NAME && editNameError == null

    val hasOpenSheet: Boolean get() = editor != null || editName != null || deleteUsage != null

    companion object {
        /** Isi sementara sampai aset terbaca. */
        val LOADING = AssetDetailUiState(
            asset = AssetUi(0, "", AssetSource.BANK, 0, emptyList()),
            recent = emptyList(),
            loadStatus = DataLoadStatus.LOADING,
        )
    }
}

sealed interface AssetDetailEvent {
    data object Back : AssetDetailEvent
    data object EditAssetClicked : AssetDetailEvent
    data class EditAssetNameChanged(val name: String) : AssetDetailEvent
    data object SaveAssetNameClicked : AssetDetailEvent
    data object CloseEditAsset : AssetDetailEvent
    data object DeleteFromEditClicked : AssetDetailEvent
    data object TransferClicked : AssetDetailEvent
    data object EditPocketsClicked : AssetDetailEvent
    data class PocketNameChanged(val index: Int, val name: String) : AssetDetailEvent
    data class PocketAmountChanged(val index: Int, val amount: Long) : AssetDetailEvent
    data object AddPocketClicked : AssetDetailEvent
    data class RemovePocket(val index: Int) : AssetDetailEvent
    data object SavePocketsClicked : AssetDetailEvent
    data object CloseEditor : AssetDetailEvent
    data class TransactionClicked(val id: Long) : AssetDetailEvent
    data object RetryClicked : AssetDetailEvent
    data object DeleteClicked : AssetDetailEvent
    data object DeleteConfirmed : AssetDetailEvent
    data object DeleteDismissed : AssetDetailEvent
    data object SaveSettled : AssetDetailEvent
    data object MessageShown : AssetDetailEvent
}

fun AssetDetailUiState.reduce(event: AssetDetailEvent): AssetDetailUiState = when (event) {
    // Sebelum aset terbaca, editor akan berisi aset kosong dan bisa menghapus semua kantong.
    AssetDetailEvent.EditPocketsClicked -> if (loadStatus != DataLoadStatus.CONTENT) this else copy(
        editor = if (asset.pockets.isEmpty()) {
            listOf(PocketDraft(name = "Utama"))
        } else {
            asset.pockets.map { PocketDraft(it.id, it.name, it.balance) }
        },
        message = null,
    )
    is AssetDetailEvent.PocketNameChanged -> copy(editor = editor?.mapIndexed { i, p -> if (i == event.index) p.copy(name = event.name) else p })
    is AssetDetailEvent.PocketAmountChanged -> copy(editor = editor?.mapIndexed { i, p -> if (i == event.index) p.copy(amount = event.amount) else p })
    AssetDetailEvent.AddPocketClicked -> copy(editor = editor?.plus(PocketDraft()))
    is AssetDetailEvent.RemovePocket -> copy(editor = editor?.filterIndexed { i, _ -> i != event.index })
    AssetDetailEvent.CloseEditor -> copy(editor = null, saveStatus = SaveMorphStatus.IDLE, message = null)
    AssetDetailEvent.SaveSettled -> copy(
        editor = if (saveStatus == SaveMorphStatus.SUCCESS) null else editor,
        editName = if (saveStatus == SaveMorphStatus.SUCCESS) null else editName,
        saveStatus = SaveMorphStatus.IDLE,
    )
    AssetDetailEvent.EditAssetClicked -> if (loadStatus != DataLoadStatus.CONTENT) this else copy(
        editName = asset.name.take(MAX_ASSET_NAME),
        saveStatus = SaveMorphStatus.IDLE,
        message = null,
    )
    is AssetDetailEvent.EditAssetNameChanged -> copy(editName = event.name.take(MAX_ASSET_NAME), message = null)
    AssetDetailEvent.CloseEditAsset -> copy(editName = null, saveStatus = SaveMorphStatus.IDLE, message = null)
    AssetDetailEvent.MessageShown -> copy(message = null)
    AssetDetailEvent.DeleteDismissed -> copy(deleteUsage = null)
    AssetDetailEvent.Back, AssetDetailEvent.TransferClicked, AssetDetailEvent.SavePocketsClicked,
    AssetDetailEvent.SaveAssetNameClicked, AssetDetailEvent.DeleteFromEditClicked,
    AssetDetailEvent.RetryClicked, AssetDetailEvent.DeleteClicked, AssetDetailEvent.DeleteConfirmed, is AssetDetailEvent.TransactionClicked -> this
}
