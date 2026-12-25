package com.nucleus.rupiku.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.ChatRepository
import com.nucleus.rupiku.data.repository.ChatResult
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.common.logFailure
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.model.toUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

private const val ACCESS_FAILED = "Pilihan aset belum tersimpan. Coba lagi."

class AssistantViewModel(
    private val chat: ChatRepository,
    private val prefs: UserPreferencesRepository,
    private val today: StateFlow<LocalDate>,
    private val assets: AssetRepository,
    private val online: Flow<Boolean>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AssistantUiState(loadStatus = DataLoadStatus.LOADING))
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    /** Pop-up izin dibuka sendiri paling banyak sekali per kunjungan. */
    private var accessOffered = false

    init {
        load()
    }

    fun onEvent(event: AssistantEvent) {
        when (event) {
            is AssistantEvent.InputChanged -> _uiState.update { it.copy(input = event.text) }
            AssistantEvent.SendClicked -> send()
            AssistantEvent.SendRetried -> {
                _uiState.update { it.copy(sendFailed = false) }
                send()
            }
            AssistantEvent.SendFailureClosed -> _uiState.update { it.copy(sendFailed = false) }
            AssistantEvent.RetryClicked -> load()
            AssistantEvent.MessageShown -> _uiState.update { it.copy(message = null) }
            AssistantEvent.AccessClicked -> _uiState.update { it.copy(accessDraft = it.allowedAssets.orEmpty()) }
            is AssistantEvent.AccessChanged -> _uiState.update { it.copy(accessDraft = event.assetIds) }
            AssistantEvent.AccessSaved -> saveAccess()
            AssistantEvent.AccessClosed -> _uiState.update { it.copy(accessDraft = null) }
            // Navigasi ditangani route.
            AssistantEvent.Back, AssistantEvent.RecordPurchaseClicked, AssistantEvent.TransferFirstClicked -> Unit
        }
    }

    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(loadStatus = DataLoadStatus.LOADING) }
        val data = combine(
            chat.observeMessages(), prefs.preferences, today, assets.observeAssets(), online,
        ) { rows, saved, day, assetRows, isOnline ->
            val zone = ZoneId.systemDefault()
            val loaded: (AssistantUiState) -> AssistantUiState = {
                it.copy(
                    messages = rows.map { row -> row.toUi(zone) },
                    quotaUsed = if (saved.chatQuotaDate == day) saved.chatQuotaCount else 0,
                    assets = assetRows.map { row -> row.toUi() },
                    allowedAssets = saved.chatAssetIds,
                    isOnline = isOnline,
                    loadStatus = DataLoadStatus.CONTENT,
                )
            }
            loaded
        }
        loadJob = collectInto(data, onError = { _uiState.update { it.copy(loadStatus = DataLoadStatus.ERROR) } }) {
                loaded ->
            _uiState.update(loaded)
            if (_uiState.value.needsAccessChoice && !accessOffered) {
                accessOffered = true
                onEvent(AssistantEvent.AccessClicked)
            }
        }
    }

    private fun send() {
        val state = _uiState.value
        if (!state.canSend) return
        if (state.needsAccessChoice) {
            onEvent(AssistantEvent.AccessClicked)
            return
        }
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
                finishSend(restore = question, failed = true)
            }
        }
    }

    private fun saveAccess() {
        val draft = _uiState.value.accessDraft ?: return
        _uiState.update { it.copy(accessDraft = null) }
        viewModelScope.launch {
            try {
                prefs.setChatAssets(draft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(e)
                _uiState.update { it.copy(message = ACCESS_FAILED) }
            }
        }
    }

    /** [restore] hanya dipakai jika kolom masih kosong, supaya ketikan baru tidak tertimpa. */
    private fun finishSend(restore: String?, failed: Boolean = false) {
        _uiState.update {
            it.copy(
                pendingQuestion = null,
                input = if (restore != null && it.input.isEmpty()) restore else it.input,
                sendFailed = failed,
            )
        }
    }
}
