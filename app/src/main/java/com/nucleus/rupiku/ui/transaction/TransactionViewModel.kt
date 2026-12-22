package com.nucleus.rupiku.ui.transaction

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nucleus.rupiku.ai.TransactionDraftParser
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.receipt.ReceiptStore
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val SCAN_FAILED =
    "Foto struk sudah terlampir, tetapi belum bisa dibaca otomatis. Pembacaan struk butuh internet. " +
        "Isi nominal dan kategori secara manual."

private const val VOICE_UNREADABLE = "Suara belum bisa diproses. Ketuk Ulangi lalu coba lagi."

/** Catat transaksi ([transactionId] null) dan Ubah transaksi. */
class TransactionViewModel(
    private val transactionId: Long?,
    initialType: TransactionType?,
    private val transactions: TransactionRepository,
    assets: AssetRepository,
    budgets: BudgetRepository,
    private val categories: CategoryRepository,
    val today: StateFlow<LocalDate>,
    private val parser: TransactionDraftParser,
    private val receipts: ReceiptStore,
    /** Scope aplikasi: penghapusan foto harus selesai walau layar sudah ditutup. */
    private val cleanupScope: CoroutineScope,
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

    /** Foto buatan layar ini yang belum dimiliki transaksi tersimpan. */
    // shortcut: daftar ini hilang jika proses dimatikan sistem, filenya tersisa sampai "Hapus semua data";
    // tambahkan pembersihan saat aplikasi dibuka jika menumpuk.
    private val pendingPhotos = mutableSetOf<String>()
    private var originalPhoto: String? = null
    private var savingPhoto: String? = null

    /** Pembacaan struk atau ucapan yang sedang berjalan. */
    private var draftJob: Job? = null
    private var scannedPhoto: String? = null
    private var beforeDraft: TransactionFormUiState? = null

    /** Hasil kamera atau galeri yang datang sebelum transaksi yang diubah termuat. */
    private var deferredPhoto: TransactionFormEvent? = null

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
        // Dicatat walau nanti diabaikan, supaya filenya tetap ikut dibersihkan.
        if (event is TransactionFormEvent.ReceiptCaptured) pendingPhotos += event.path
        val state = _uiState.value
        // Mode ubah diabaikan sampai nilai asli termuat, supaya isian tidak tertimpa.
        val loading = state.isEditing && state.originalType == null
        val busy = state.saveStatus == SaveMorphStatus.LOADING || state.saveStatus == SaveMorphStatus.SUCCESS ||
            deleteJob?.isActive == true || categoryJob?.isActive == true || state.isClosed
        if (loading && (event is TransactionFormEvent.ReceiptCaptured || event is TransactionFormEvent.ReceiptPicked)) {
            deferredPhoto = event
        }
        if (loading || busy) return
        when (event) {
            TransactionFormEvent.SaveClicked, TransactionFormEvent.SaveSmartDraft -> save()
            TransactionFormEvent.DeleteConfirmed -> delete()
            TransactionFormEvent.NewCategoryConfirmed -> createCategory()
            is TransactionFormEvent.VoiceFinished -> transcribed(event.text)
            TransactionFormEvent.VoiceRetryClicked -> {
                abandonDraft()
                apply(event)
            }
            is TransactionFormEvent.ReceiptCaptured -> scan(event) { event.path }
            is TransactionFormEvent.ReceiptPicked -> scan(event) { receipts.importFrom(event.uri) }
            else -> {
                if (event == TransactionFormEvent.CloseSheet) abandonDraft()
                apply(event)
            }
        }
    }

    private fun apply(event: TransactionFormEvent) = _uiState.update { old ->
        val new = old.reduce(event)
        // Lembar atau tab berganti: tombol yang menampilkan error sudah hilang dan tidak akan melapor selesai.
        if (new.sheet == old.sheet && new.type == old.type) {
            new
        } else {
            new.copy(message = null, saveStatus = SaveMorphStatus.IDLE)
        }
    }

    /** Path relatif dan alamat tulis untuk aplikasi kamera. */
    fun newPhoto(): Pair<String, Uri> = receipts.newReceipt().let { it to receipts.uriFor(it) }

    /** Membuang foto yang tidak jadi dipakai, mis. memotret dibatalkan. */
    fun discardPhoto(path: String) {
        pendingPhotos -= path
        deletePhotos(listOf(path))
    }

    private fun scan(event: TransactionFormEvent, photo: suspend () -> String) {
        abandonDraft()
        scannedPhoto = null
        beforeDraft = null
        apply(event)
        draftJob = viewModelScope.launch {
            var path: String? = null
            val bytes = try {
                val saved = photo()
                path = saved
                pendingPhotos += saved
                scannedPhoto = saved
                receipts.read(saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(e)
                path?.let(::discardPhoto)
                _uiState.update { it.copy(cameraStage = CameraCaptureStage.CAPTURE, message = "Gambar gagal diambil. Coba lagi.") }
                return@launch
            }
            val draft = try {
                parser.parseReceipt(bytes, today.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(e)
                null
            }
            ensureActive()
            val state = _uiState.value
            _uiState.value = if (draft?.amount != null && draft.amount > 0) {
                beforeDraft = state
                state.withDraft(draft, today.value).copy(receiptUri = path, cameraStage = CameraCaptureStage.REVIEW)
            } else {
                state.copy(receiptUri = path, sheet = null, message = SCAN_FAILED)
            }
        }
    }

    private fun transcribed(text: String) {
        if (!_uiState.value.isListening) return
        if (text.isBlank()) {
            apply(TransactionFormEvent.VoiceFailed(VOICE_NOT_HEARD))
            return
        }
        beforeDraft = null
        _uiState.update {
            it.copy(voiceTranscript = text, voiceError = null, voiceStage = VoiceCaptureStage.PROCESSING)
        }
        draftJob = viewModelScope.launch {
            val draft = try {
                parser.parseVoice(text, today.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(e)
                null
            }
            ensureActive()
            val state = _uiState.value
            _uiState.value = if (draft != null) {
                beforeDraft = state
                state.withDraft(draft, today.value).copy(voiceStage = VoiceCaptureStage.REVIEW)
            } else {
                state.copy(voiceStage = VoiceCaptureStage.LISTENING, voiceError = VOICE_UNREADABLE)
            }
        }
    }

    /**
     * Lembar ditutup atau diulang saat draf diproses atau ditinjau: isian dikembalikan.
     * Hanya foto dari pindaian yang dibatalkan yang dibuang, bukan lampiran sebelum suara.
     */
    private fun abandonDraft() {
        val state = _uiState.value
        val camera = state.sheet == TxSheet.CAMERA && state.cameraStage != CameraCaptureStage.CAPTURE
        val voice = state.sheet == TxSheet.VOICE && state.voiceStage != VoiceCaptureStage.LISTENING
        if (!camera && !voice) return
        draftJob?.cancel()
        beforeDraft?.let { old ->
            _uiState.update {
                it.copy(
                    type = old.type,
                    category = old.category,
                    amount = old.amount,
                    note = old.note,
                    date = old.date,
                    source = old.source,
                    target = old.target,
                    receiptUri = old.receiptUri,
                    inputSource = old.inputSource,
                )
            }
        }
        beforeDraft = null
        if (camera) {
            scannedPhoto?.let(::discardPhoto)
            scannedPhoto = null
        }
    }

    private fun deletePhotos(paths: Collection<String>) {
        val targets = paths.toList()
        cleanupScope.launch {
            targets.forEach {
                try {
                    receipts.delete(it)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logFailure(e)
                }
            }
        }
    }

    override fun onCleared() {
        // Simpan yang masih berjalan mungkin sudah menulis barisnya; fotonya dibiarkan.
        deletePhotos(pendingPhotos - setOfNotNull(savingPhoto))
    }

    private fun save() {
        val state = _uiState.value
        if (state.saveStatus != SaveMorphStatus.IDLE || !state.canSave) return
        val transaction = state.toEntity()
        savingPhoto = transaction.receiptUri
        launchSave(
            errorMessage = { saveErrorMessage(it, _uiState.value.assets, "Transaksi gagal disimpan. Coba lagi.") },
            onStatus = { status, message ->
                if (status == SaveMorphStatus.SUCCESS) {
                    // Foto lama atau yang tergantikan baru dibuang setelah barisnya tersimpan.
                    deletePhotos(pendingPhotos + setOfNotNull(originalPhoto) - setOfNotNull(transaction.receiptUri))
                    pendingPhotos.clear()
                }
                if (status != SaveMorphStatus.LOADING) savingPhoto = null
                _uiState.update { it.copy(saveStatus = status, message = message) }
            },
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
                deletePhotos(pendingPhotos + setOfNotNull(originalPhoto))
                pendingPhotos.clear()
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
                originalPhoto = entity.receiptUri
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
                deferredPhoto?.let {
                    deferredPhoto = null
                    onEvent(it)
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
