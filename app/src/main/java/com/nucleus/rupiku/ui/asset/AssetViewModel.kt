package com.nucleus.rupiku.ui.asset

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.BudgetRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.PocketInput
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.ui.common.logFailure
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.common.launchSave
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.toUi
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val RECENT_LIMIT = 5

class AssetViewModel(
    private val assetId: Long,
    private val assets: AssetRepository,
    private val transactions: TransactionRepository,
    private val budgets: BudgetRepository,
    private val categories: CategoryRepository,
    private val today: StateFlow<LocalDate>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AssetDetailUiState.LOADING)
    val uiState: StateFlow<AssetDetailUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private var deleteJob: Job? = null

    init {
        load()
    }

    fun onEvent(event: AssetDetailEvent) {
        when (event) {
            AssetDetailEvent.SavePocketsClicked -> savePockets()
            AssetDetailEvent.SaveAssetNameClicked -> saveAssetName()
            AssetDetailEvent.RetryClicked -> load()
            AssetDetailEvent.DeleteClicked -> openDeleteConfirm()
            AssetDetailEvent.DeleteFromEditClicked -> {
                _uiState.update { it.copy(editName = null, saveStatus = SaveMorphStatus.IDLE, message = null) }
                openDeleteConfirm()
            }
            AssetDetailEvent.DeleteConfirmed -> {
                _uiState.update { it.copy(deleteUsage = null) }
                // Layar tertutup sendiri lewat isMissing setelah asetnya hilang.
                runDelete("Aset gagal dihapus. Coba lagi.") { assets.deleteAsset(assetId) }
            }
            else -> _uiState.update { it.reduce(event) }
        }
    }

    private fun openDeleteConfirm() = runDelete("Aset gagal dimuat. Coba lagi.") {
        val usage = assets.usageOf(assetId)
        _uiState.update { it.copy(deleteUsage = usage, message = null) }
    }

    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(loadStatus = DataLoadStatus.LOADING) }
        val data = combine(
            assets.observeAssets(),
            transactions.observeByAsset(assetId),
            budgets.observeBudgets(),
            categories.custom,
            today,
        ) { assetList, history, budgetList, custom, day ->
            val all = assetList.map { it.toUi() }
            val notes = budgetList.map { it.toUi(custom, day) }
                .filter { !it.finished && it.source?.assetId == assetId }
                .mapNotNull { budget -> budget.source?.pocketId?.let { it to budget.name } }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, names) -> "Sumber dana bajet ${names.joinToString(", ")}" }
            val asset = all.firstOrNull { it.id == assetId }
            val recent = history.take(RECENT_LIMIT).map { it.toUi(custom) }
            // Hanya field data yang diganti; isian editor tetap.
            val apply: (AssetDetailUiState) -> AssetDetailUiState = { state ->
                if (asset == null) {
                    state.copy(isMissing = true)
                } else {
                    state.copy(
                        asset = asset,
                        allAssets = all,
                        recent = recent,
                        pocketNotes = notes,
                        loadStatus = DataLoadStatus.CONTENT,
                        isMissing = false,
                    )
                }
            }
            apply
        }
        loadJob = collectInto(
            data,
            onError = { _uiState.update { it.copy(loadStatus = DataLoadStatus.ERROR) } },
        ) { apply -> _uiState.update(apply) }
    }

    private fun runDelete(errorMessage: String, block: suspend () -> Unit) {
        if (deleteJob?.isActive == true || _uiState.value.loadStatus != DataLoadStatus.CONTENT) return
        deleteJob = viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(e)
                _uiState.update { it.copy(message = errorMessage) }
            }
        }
    }

    private fun savePockets() {
        val state = _uiState.value
        val editor = state.editor ?: return
        if (state.saveStatus != SaveMorphStatus.IDLE || !state.canSaveEditor) return
        launchSave(
            errorMessage = { "Kantong belum tersimpan. Coba lagi." },
            onStatus = { status, message -> _uiState.update { it.copy(saveStatus = status, message = message) } },
        ) {
            assets.savePockets(assetId, editor.map { PocketInput(it.id, it.name.trim(), it.amount) })
        }
    }

    private fun saveAssetName() {
        val state = _uiState.value
        val name = state.editName?.trim() ?: return
        if (state.saveStatus != SaveMorphStatus.IDLE || !state.canSaveEditName) return
        launchSave(
            errorMessage = { "Nama aset gagal diubah. Coba lagi." },
            onStatus = { status, message -> _uiState.update { it.copy(saveStatus = status, message = message) } },
        ) {
            assets.renameAsset(assetId, name)
        }
    }
}
