package com.nucleus.rupiku.ui.assistant

import com.nucleus.rupiku.ui.model.ChatMessageUi

data class AssistantUiState(
    val messages: List<ChatMessageUi>,
    val quotaUsed: Int,
    val input: String = "",
    val isOffline: Boolean = false,
    val isSending: Boolean = false,
) {
    val quotaExhausted: Boolean get() = quotaUsed >= QUOTA_LIMIT
    val quotaLabel: String get() = "$quotaUsed/$QUOTA_LIMIT"
    val canSend: Boolean get() = input.isNotBlank() && !quotaExhausted && !isSending

    companion object {
        /** FR-018: 20 chat per hari. */
        const val QUOTA_LIMIT = 20
    }
}

sealed interface AssistantEvent {
    data object Back : AssistantEvent
    data class InputChanged(val text: String) : AssistantEvent
    data object SendClicked : AssistantEvent
    data object CameraClicked : AssistantEvent
    data object VoiceClicked : AssistantEvent
    data object RecordPurchaseClicked : AssistantEvent
    data object TransferFirstClicked : AssistantEvent
}

fun AssistantUiState.reduce(event: AssistantEvent): AssistantUiState = when (event) {
    is AssistantEvent.InputChanged -> copy(input = event.text)
    // Fase 1: kirim hanya mengosongkan kolom; jawaban sungguhan di Fase 4.
    AssistantEvent.SendClicked -> if (canSend) copy(input = "") else this
    AssistantEvent.Back, AssistantEvent.CameraClicked, AssistantEvent.VoiceClicked,
    AssistantEvent.RecordPurchaseClicked, AssistantEvent.TransferFirstClicked -> this
}
