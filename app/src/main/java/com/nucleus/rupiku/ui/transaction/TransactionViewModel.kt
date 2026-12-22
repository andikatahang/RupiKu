package com.nucleus.rupiku.ui.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.BudgetRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.common.launchSave
import com.nucleus.rupiku.ui.common.logFailure
import com.nucleus.rupiku.ui.common.saveErrorMessage
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.toUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Catat transaksi ([transactionId] null) dan Ubah transaksi. */
class TransactionViewModel(
    private val transactionId: Long?,
    initialType: TransactionType?,
    private val transactions: TransactionRepository,
    assets: AssetRepository,
    budgets: BudgetRepository,
    private val categories: CategoryRepository,
    val today: StateFlow<LocalDate>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        TransactionFormUiState(
            date = today.value,
            assets = emptyList(),
            editingId = transactionId,
            type = initialType ?: TransactionType.EXPENSE,
        ),
    )
    val uiState: StateFlow<TransactionFormUiState> = _uiState.asStateFlow()

    private var deleteJob: Job? = null
    private var categoryJob: Job? = null

    init {
        collectInto(assets.observeAssets(), ::loadFailed) { list ->
            _uiState.update { state -> state.copy(assets = list.map { it.toUi() }) }
        }
        collectInto(combine(budgets.observeBudgets(), categories.custom, ::Pair), ::loadFailed) { (list, custom) ->
            _uiState.update {
                it.copy(
                    budgetSources = budgetSources(list, custom),
                    customCategories = custom,
                )
            }
        }
        collectInto(categories.order, ::loadFailed) { order -> _uiState.update { it.copy(categoryOrder = order) } }
        if (transactionId != null) load(transactionId)
    }

    fun onEvent(event: TransactionFormEvent) {
        if (event == TransactionFormEvent.MessageShown || event == TransactionFormEvent.SaveSettled) {
            _uiState.update { it.reduce(event) }
            return
        }
        val state = _uiState.value
        // Mode ubah diabaikan sampai nilai asli termuat, supaya isian tidak tertimpa.
        val loading = state.isEditing && state.originalType == null
        val busy = state.saveStatus == SaveMorphStatus.LOADING || state.saveStatus == SaveMorphStatus.SUCCESS ||
            deleteJob?.isActive == true || categoryJob?.isActive == true || state.isClosed
        if (loading || busy) return
        when (event) {
            TransactionFormEvent.SaveClicked -> save()
            TransactionFormEvent.DeleteConfirmed -> delete()
            TransactionFormEvent.NewCategoryConfirmed -> createCategory()
            // Alur suara dan kamera masih contoh; jangan sampai tersimpan sebagai transaksi sungguhan.
            TransactionFormEvent.VoiceClicked -> showMessage("Input suara belum tersedia.")
            TransactionFormEvent.CameraClicked -> showMessage("Foto struk belum tersedia.")
            else -> _uiState.update { old ->
                val new = old.reduce(event)
                // Lembar atau tab berganti: tombol yang menampilkan error sudah hilang dan tidak akan melapor selesai.
                if (new.sheet == old.sheet && new.type == old.type) {
                    new
                } else {
                    new.copy(message = null, saveStatus = SaveMorphStatus.IDLE)
                }
            }
        }
    }

    private fun save() {
        val state = _uiState.value
        if (state.saveStatus != SaveMorphStatus.IDLE || !state.canSave) return
        val transaction = state.toEntity()
        launchSave(
            errorMessage = { saveErrorMessage(it, _uiState.value.assets, "Transaksi gagal disimpan. Coba lagi.") },
            onStatus = { status, message -> _uiState.update { it.copy(saveStatus = status, message = message) } },
        ) {
            if (state.isEditing) transactions.update(transaction) else transactions.add(transaction)
        }
    }

    private fun delete() {
        val id = transactionId ?: return
        _uiState.update { it.copy(confirmDelete = false, message = null, saveStatus = SaveMorphStatus.IDLE) }
        deleteJob = viewModelScope.launch {
            try {
                transactions.delete(id)
                _uiState.update { it.copy(isClosed = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(e)
                showMessage(saveErrorMessage(e, _uiState.value.assets, "Transaksi gagal dihapus. Coba lagi.", advice = "Pindah dana ke kantong itu dulu."))
            }
        }
    }

    private fun createCategory() {
        val state = _uiState.value
        val icon = state.newCategoryIcon ?: return
        if (!state.canCreateCategory) return
        categoryJob = viewModelScope.launch {
            try {
                val created = categories.add(state.newCategoryName, icon, state.type)
                _uiState.update { it.reduce(TransactionFormEvent.CustomCategoryCreated(created)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(e)
                // Lembarnya sudah meluncur turun; harus dibuang agar tidak menutupi layar.
                _uiState.update { it.copy(sheet = null, message = "Kategori gagal dibuat. Coba lagi.") }
            }
        }
    }

    private fun load(id: Long) {
        viewModelScope.launch {
            try {
                val entity = transactions.getById(id)
                if (entity == null) {
                    _uiState.update { it.copy(isClosed = true) }
                    return@launch
                }
                val tx = entity.toUi(categories.custom.first())
                _uiState.update {
                    it.copy(
                        type = tx.type,
                        category = tx.category,
                        amount = KeypadExpression.of(tx.amount),
                        note = tx.note,
                        date = tx.date,
                        source = tx.source,
                        target = tx.target,
                        receiptUri = entity.receiptUri,
                        inputSource = entity.inputSource,
                        originalType = tx.type,
                        originalAmount = tx.amount,
                        originalSource = tx.source,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(e)
                loadFailed()
            }
        }
    }

    private fun loadFailed() = showMessage("Data gagal dimuat.")

    private fun showMessage(message: String) = _uiState.update { it.copy(message = message) }

    /** Sama dengan `BudgetRepository.sourceForCategory`: bajet aktif pertama yang punya sumber dana. */
    private fun budgetSources(list: List<BudgetWithUsage>, custom: List<Category>): Map<Category, FundSource> =
        buildMap {
            list.map { it.budget }.filterNot { it.finished }.forEach { budget ->
                val category = Category.fromKey(budget.category, custom) ?: return@forEach
                val assetId = budget.sourceAssetId ?: return@forEach
                putIfAbsent(category, FundSource(assetId, budget.sourcePocketId))
            }
        }

    /** Hanya dipanggil setelah [TransactionFormUiState.canSave]; `recordedAt` diisi repository. */
    private fun TransactionFormUiState.toEntity(): TransactionEntity {
        val from = checkNotNull(source)
        val to = target.takeIf { type == TransactionType.TRANSFER }
        return TransactionEntity(
            id = editingId ?: 0,
            type = type,
            amount = amountValue,
            date = date,
            recordedAt = 0,
            note = note.trim(),
            category = if (type == TransactionType.TRANSFER) null else checkNotNull(category).key,
            assetId = from.assetId,
            pocketId = from.pocketId,
            toAssetId = to?.assetId,
            toPocketId = to?.pocketId,
            receiptUri = receiptUri,
            inputSource = inputSource,
        )
    }
}
