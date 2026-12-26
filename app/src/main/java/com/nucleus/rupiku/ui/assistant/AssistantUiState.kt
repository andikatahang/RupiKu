package com.nucleus.rupiku.ui.assistant

import com.nucleus.rupiku.data.repository.CHAT_QUOTA_LIMIT
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.ChatMessageUi

data class AssistantUiState(
    val messages: List<ChatMessageUi> = emptyList(),
    val quotaUsed: Int = 0,
    val input: String = "",
    /** Ditampilkan selama menunggu jawaban; pesan tersimpan baru muncul setelah jawaban ada. */
    val pendingQuestion: String? = null,
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
    val message: String? = null,
    /** Pop-up gagal kirim terbuka; pertanyaannya sudah kembali ke [input]. */
    val sendFailed: Boolean = false,
    val isOnline: Boolean = true,
    val assets: List<AssetUi> = emptyList(),
    /** Null berarti pengguna belum pernah memilih aset yang boleh dibaca. */
    val allowedAssets: Set<Long>? = null,
    /** Pilihan sementara selama pop-up izin terbuka. */
    val accessDraft: Set<Long>? = null,
) {
    val isSending: Boolean get() = pendingQuestion != null
    val quotaExhausted: Boolean get() = quotaUsed >= QUOTA_LIMIT
    val quotaLabel: String get() = "$quotaUsed/$QUOTA_LIMIT"
    val needsAccessChoice: Boolean get() = allowedAssets == null && assets.isNotEmpty()
    val canSend: Boolean get() = input.isNotBlank() && !quotaExhausted && !isSending && isOnline

    companion object {
        /** FR-018: 20 chat per hari. */
        const val QUOTA_LIMIT = CHAT_QUOTA_LIMIT
    }
}

sealed interface AssistantEvent {
    data object Back : AssistantEvent
    data class InputChanged(val text: String) : AssistantEvent
    data object SendClicked : AssistantEvent
    data object SendRetried : AssistantEvent
    data object SendFailureClosed : AssistantEvent
    data object RecordPurchaseClicked : AssistantEvent
    data object TransferFirstClicked : AssistantEvent
    data object RetryClicked : AssistantEvent
    data object MessageShown : AssistantEvent
    data object AccessClicked : AssistantEvent
    data class AccessChanged(val assetIds: Set<Long>) : AssistantEvent
    data object AccessSaved : AssistantEvent
    data object AccessClosed : AssistantEvent
}
