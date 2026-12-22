package com.nucleus.rupiku.ui.assistant

import com.nucleus.rupiku.data.repository.CHAT_QUOTA_LIMIT
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.model.ChatMessageUi
import com.nucleus.rupiku.ui.model.ChatRole

data class AssistantUiState(
    val messages: List<ChatMessageUi> = emptyList(),
    val quotaUsed: Int = 0,
    val input: String = "",
    /** Ditampilkan selama menunggu jawaban; pesan tersimpan baru muncul setelah jawaban ada. */
    val pendingQuestion: String? = null,
    val loadStatus: DataLoadStatus = DataLoadStatus.CONTENT,
    val message: String? = null,
) {
    /** Banner mengikuti jawaban terakhir, bukan status jaringan saat ini. */
    val isOffline: Boolean get() = messages.lastOrNull { it.role == ChatRole.ASSISTANT }?.isOffline == true
    val isSending: Boolean get() = pendingQuestion != null
    val quotaExhausted: Boolean get() = quotaUsed >= QUOTA_LIMIT
    val quotaLabel: String get() = "$quotaUsed/$QUOTA_LIMIT"
    val canSend: Boolean get() = input.isNotBlank() && !quotaExhausted && !isSending

    companion object {
        /** FR-018: 20 chat per hari. */
        const val QUOTA_LIMIT = CHAT_QUOTA_LIMIT
    }
}

sealed interface AssistantEvent {
    data object Back : AssistantEvent
    data class InputChanged(val text: String) : AssistantEvent
    data object SendClicked : AssistantEvent
    data object RecordPurchaseClicked : AssistantEvent
    data object TransferFirstClicked : AssistantEvent
    data object RetryClicked : AssistantEvent
    data object MessageShown : AssistantEvent
}
