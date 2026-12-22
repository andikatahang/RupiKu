package com.nucleus.rupiku.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.ChatRepository
import com.nucleus.rupiku.data.repository.ChatResult
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.common.logFailure
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.model.toUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

private const val SEND_FAILED = "Pertanyaan belum terkirim. Coba lagi."

class AssistantViewModel(
    private val chat: ChatRepository,
    private val prefs: UserPreferencesRepository,
    private val today: StateFlow<LocalDate>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AssistantUiState(loadStatus = DataLoadStatus.LOADING))
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun onEvent(event: AssistantEvent) {
        when (event) {
            is AssistantEvent.InputChanged -> _uiState.update { it.copy(input = event.text) }
            AssistantEvent.SendClicked -> send()
            AssistantEvent.RetryClicked -> load()
            AssistantEvent.MessageShown -> _uiState.update { it.copy(message = null) }
            // Navigasi ditangani route.
            AssistantEvent.Back, AssistantEvent.RecordPurchaseClicked, AssistantEvent.TransferFirstClicked -> Unit
        }
    }

    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(loadStatus = DataLoadStatus.LOADING) }
        val data = combine(chat.observeMessages(), prefs.preferences, today) { rows, saved, day ->
            val zone = ZoneId.systemDefault()
            rows.map { it.toUi(zone) } to if (saved.chatQuotaDate == day) saved.chatQuotaCount else 0
        }
        loadJob = collectInto(data, onError = { _uiState.update { it.copy(loadStatus = DataLoadStatus.ERROR) } }) {
                (messages, quotaUsed) ->
            _uiState.update {
                it.copy(messages = messages, quotaUsed = quotaUsed, loadStatus = DataLoadStatus.CONTENT)
            }
        }
    }

    private fun send() {
        val state = _uiState.value
        if (!state.canSend) return
        val question = state.input
        _uiState.update { it.copy(input = "", pendingQuestion = question) }
        viewModelScope.launch {
            try {
                val result = chat.ask(question, today.value)
                finishSend(restore = question.takeIf { result == ChatResult.QUOTA_EXHAUSTED })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(e)
                finishSend(restore = question, message = SEND_FAILED)
            }
        }
    }

    /** [restore] hanya dipakai jika kolom masih kosong, supaya ketikan baru tidak tertimpa. */
    private fun finishSend(restore: String?, message: String? = null) {
        _uiState.update {
            it.copy(
                pendingQuestion = null,
                input = if (restore != null && it.input.isEmpty()) restore else it.input,
                message = message,
            )
        }
    }
}
