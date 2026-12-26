package com.nucleus.rupiku.ui.transaction

import android.net.Uri
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.available
import java.time.LocalDate

/** Lembar bawah yang sedang terbuka. CATEGORY hanya dipakai mode ubah; NEW_CATEGORY dari kartu "+ Baru". */
enum class TxSheet { AMOUNT, SOURCE, TARGET, CATEGORY, NEW_CATEGORY, VOICE, CAMERA }

enum class VoiceCaptureStage { LISTENING, PROCESSING, REVIEW }

enum class CameraCaptureStage { CAPTURE, SCANNING, REVIEW }

data class TransactionFormUiState(
    val date: LocalDate,
    val assets: List<AssetUi>,
    /** Sumber dana bajet per kategori untuk mengisi otomatis (FR-006). */
    val budgetSources: Map<Category, FundSource> = emptyMap(),
    val editingId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val sheet: TxSheet? = null,
    val category: Category? = null,
    /** Kategori kustom buatan pengguna (DECISIONS §8). */
    val customCategories: List<Category> = emptyList(),
    /** Urutan kategori dari halaman Kategori (kunci), kosong = urutan bawaan. */
    val categoryOrder: List<String> = emptyList(),
    val newCategoryName: String = "",
    val newCategoryIcon: Category? = null,
    val amount: KeypadExpression = KeypadExpression(),
    val note: String = "",
    val receiptUri: String? = null,
    val source: FundSource? = null,
    val target: FundSource? = null,
    val datePickerOpen: Boolean = false,
    val confirmDelete: Boolean = false,
    val voiceStage: VoiceCaptureStage = VoiceCaptureStage.LISTENING,
    val cameraStage: CameraCaptureStage = CameraCaptureStage.CAPTURE,
    val voiceTranscript: String = "",
    /** Terisi saat mendengarkan gagal; perekam diam sampai "Ulangi". */
    val voiceError: String? = null,
    /** Naik tiap "Ulangi" supaya route memulai perekam lagi. */
    val voiceAttempt: Int = 0,
    /** Nilai transaksi sebelum diubah (mode ubah); dipakai agar cek saldo menghitung efek aslinya. */
    val originalType: TransactionType? = null,
    val originalAmount: Long = 0,
    val originalSource: FundSource? = null,
    /** Pengeluaran yang ditunda oleh "Pindah dana dulu"; kembali setelah pindah dana tersimpan. */
    val expenseDraft: TransactionFormUiState? = null,
    val inputSource: InputSource = InputSource.MANUAL,
    val saveStatus: SaveMorphStatus = SaveMorphStatus.IDLE,
    val message: String? = null,
    /** Route menutup form. */
    val isClosed: Boolean = false,
) {
    val isEditing: Boolean get() = editingId != null

    val isListening: Boolean get() = sheet == TxSheet.VOICE && voiceStage == VoiceCaptureStage.LISTENING

    /** Kategori yang tampil di grid untuk jenis transaksi saat ini, termasuk kategori kustom. */
    val categoryChoices: List<Category> get() = Category.forType(type, customCategories, categoryOrder)

    val canCreateCategory: Boolean
        get() = newCategoryIcon != null && Category.validateCustomName(newCategoryName, categoryChoices) == null
    val amountValue: Long get() = amount.value ?: 0L

    /**
     * Saldo tidak boleh minus (DECISIONS §3). Pengeluaran/pindah dana: saldo + nilai asli di kantong yang sama.
     * Ubah pemasukan: kantong asal harus sanggup mengembalikan selisih (atau seluruh nilai asli jika kantong diganti).
     */
    val isSourceSufficient: Boolean
        get() {
            val src = source ?: return false
            // Saldo yang sudah terpotong oleh simpan ini tidak boleh memunculkan peringatan saat animasi sukses.
            if (saveStatus == SaveMorphStatus.LOADING || saveStatus == SaveMorphStatus.SUCCESS) return true
            val sameKind = isEditing && originalType != null &&
                (originalType == TransactionType.INCOME) == (type == TransactionType.INCOME)
            if (type == TransactionType.INCOME) {
                val back = when {
                    !sameKind || originalSource == null -> return true
                    src == originalSource -> (originalAmount - amountValue).coerceAtLeast(0)
                    else -> originalAmount
                }
                return assets.available(originalSource) >= back
            }
            return assets.available(src) + debitCredit(src) >= amountValue
        }

    /** Nilai asli yang dikembalikan ke [src] saat ubah pengeluaran/pindah dana di kantong yang sama. */
    fun debitCredit(src: FundSource): Long =
        if (isEditing && originalType != null && originalType != TransactionType.INCOME &&
            type != TransactionType.INCOME && src == originalSource
        ) {
            originalAmount
        } else {
            0L
        }

    val canSave: Boolean
        get() = amountValue > 0 && source != null && isSourceSufficient && when (type) {
            TransactionType.EXPENSE, TransactionType.INCOME -> category != null
            TransactionType.TRANSFER -> target != null && target != source
        }
}

sealed interface TransactionFormEvent {
    data object Back : TransactionFormEvent
    data class TypeSelected(val type: TransactionType) : TransactionFormEvent
    data class CategorySelected(val category: Category) : TransactionFormEvent
    data object NewCategoryClicked : TransactionFormEvent
    data class NewCategoryNameChanged(val name: String) : TransactionFormEvent
    data class NewCategoryIconPicked(val icon: Category) : TransactionFormEvent
    /** Ditangani route: menyimpan kategori lalu mengirim [CustomCategoryCreated]. */
    data object NewCategoryConfirmed : TransactionFormEvent
    data class CustomCategoryCreated(val category: Category) : TransactionFormEvent
    data class KeypadPressed(val key: KeypadKey) : TransactionFormEvent
    data class NoteChanged(val note: String) : TransactionFormEvent
    data object DateClicked : TransactionFormEvent
    data class DatePicked(val date: LocalDate) : TransactionFormEvent
    data object DateDismissed : TransactionFormEvent
    data object VoiceClicked : TransactionFormEvent
    data object CameraClicked : TransactionFormEvent
    data class VoicePartial(val text: String) : TransactionFormEvent
    data class VoiceFinished(val text: String) : TransactionFormEvent
    data class VoiceFailed(val message: String) : TransactionFormEvent
    /** Ditangani route: menghentikan perekam. */
    data object VoiceStopClicked : TransactionFormEvent
    data object VoiceRetryClicked : TransactionFormEvent
    /** Ditangani route: minta izin lalu membuka kamera. */
    data object TakePhotoClicked : TransactionFormEvent
    /** Ditangani route: membuka pemilih gambar. */
    data object PickPhotoClicked : TransactionFormEvent
    data class ReceiptCaptured(val path: String) : TransactionFormEvent
    data class ReceiptPicked(val uri: Uri) : TransactionFormEvent
    /** Kamera atau mikrofon tidak bisa dipakai. */
    data class InputUnavailable(val message: String) : TransactionFormEvent
    data object SaveSmartDraft : TransactionFormEvent
    data object AmountClicked : TransactionFormEvent
    data object AmountDone : TransactionFormEvent
    data object SourceClicked : TransactionFormEvent
    data object TargetClicked : TransactionFormEvent
    data object CategoryFieldClicked : TransactionFormEvent
    data class SourceSelected(val source: FundSource) : TransactionFormEvent
    data class TargetSelected(val target: FundSource) : TransactionFormEvent
    data object SwapTransferSources : TransactionFormEvent
    data object TransferFirstClicked : TransactionFormEvent
    data object CloseSheet : TransactionFormEvent
    data object SaveClicked : TransactionFormEvent
    data object DeleteClicked : TransactionFormEvent
    data object DeleteConfirmed : TransactionFormEvent
    data object DeleteDismissed : TransactionFormEvent
    /** Animasi tombol simpan selesai. */
    data object SaveSettled : TransactionFormEvent
    data object MessageShown : TransactionFormEvent
}

fun TransactionFormUiState.reduce(event: TransactionFormEvent): TransactionFormUiState = when (event) {
    is TransactionFormEvent.TypeSelected -> if (
        expenseDraft != null && type != TransactionType.EXPENSE && event.type == TransactionType.EXPENSE
    ) {
        resumeExpense()
    } else {
        val allowed = Category.forType(event.type, customCategories)
        val keptCategory = category?.takeIf { it in allowed }
        val dropAutoSource = !isEditing && event.type != TransactionType.EXPENSE &&
            category != null && source == budgetSources[category]
        copy(
            type = event.type,
            sheet = null,
            category = keptCategory,
            source = if (dropAutoSource) null else source,
        )
    }
    is TransactionFormEvent.CategorySelected -> copy(
        category = event.category,
        // Mode ubah tidak mengganti kantong pilihan pengguna; auto-fill bajet hanya untuk pengeluaran.
        source = when {
            isEditing -> source
            type == TransactionType.EXPENSE -> budgetSources[event.category]
            else -> null
        },
        sheet = if (isEditing) null else TxSheet.AMOUNT,
    )
    TransactionFormEvent.NewCategoryClicked -> copy(sheet = TxSheet.NEW_CATEGORY, newCategoryName = "", newCategoryIcon = null)
    is TransactionFormEvent.NewCategoryNameChanged -> copy(newCategoryName = event.name.take(Category.MAX_CUSTOM_NAME))
    is TransactionFormEvent.NewCategoryIconPicked -> copy(newCategoryIcon = event.icon)
    is TransactionFormEvent.CustomCategoryCreated ->
        copy(customCategories = (customCategories + event.category).distinctBy { it.key }, newCategoryName = "", newCategoryIcon = null)
            .reduce(TransactionFormEvent.CategorySelected(event.category))
    is TransactionFormEvent.KeypadPressed -> copy(amount = amount.press(event.key))
    is TransactionFormEvent.NoteChanged -> copy(note = event.note)
    TransactionFormEvent.DateClicked -> copy(datePickerOpen = true)
    is TransactionFormEvent.DatePicked -> copy(date = event.date, datePickerOpen = false)
    TransactionFormEvent.DateDismissed -> copy(datePickerOpen = false)
    TransactionFormEvent.VoiceClicked ->
        copy(sheet = TxSheet.VOICE, voiceStage = VoiceCaptureStage.LISTENING, voiceTranscript = "", voiceError = null)
    is TransactionFormEvent.VoicePartial ->
        if (isListening && voiceError == null) copy(voiceTranscript = event.text) else this
    is TransactionFormEvent.VoiceFailed -> if (isListening) copy(voiceError = event.message) else this
    TransactionFormEvent.VoiceRetryClicked -> copy(
        voiceStage = VoiceCaptureStage.LISTENING,
        voiceTranscript = "",
        voiceError = null,
        voiceAttempt = voiceAttempt + 1,
        message = null,
        saveStatus = SaveMorphStatus.IDLE,
    )
    TransactionFormEvent.CameraClicked -> copy(sheet = TxSheet.CAMERA, cameraStage = CameraCaptureStage.CAPTURE)
    TransactionFormEvent.TakePhotoClicked, TransactionFormEvent.PickPhotoClicked -> copy(message = null)
    is TransactionFormEvent.ReceiptCaptured, is TransactionFormEvent.ReceiptPicked ->
        copy(sheet = TxSheet.CAMERA, cameraStage = CameraCaptureStage.SCANNING, message = null, saveStatus = SaveMorphStatus.IDLE)
    is TransactionFormEvent.InputUnavailable -> copy(message = event.message)
    // Pindah dana baru memasukkan nominal di halamannya sendiri, bukan di lembar.
    TransactionFormEvent.AmountClicked -> copy(sheet = if (type == TransactionType.TRANSFER && !isEditing) null else TxSheet.AMOUNT)
    TransactionFormEvent.AmountDone -> when {
        amountValue <= 0 -> this
        type == TransactionType.TRANSFER || isEditing || category == null -> copy(sheet = null)
        else -> copy(sheet = TxSheet.SOURCE)
    }
    TransactionFormEvent.SourceClicked -> copy(sheet = TxSheet.SOURCE)
    TransactionFormEvent.TargetClicked -> copy(sheet = TxSheet.TARGET)
    TransactionFormEvent.CategoryFieldClicked -> copy(sheet = TxSheet.CATEGORY)
    is TransactionFormEvent.SourceSelected -> copy(
        source = event.source,
        sheet = if (type == TransactionType.TRANSFER || isEditing) null else sheet,
    )
    is TransactionFormEvent.TargetSelected -> copy(target = event.target, sheet = null)
    TransactionFormEvent.SwapTransferSources -> copy(source = target, target = source)
    // Mode ubah diabaikan: transaksi lama tidak boleh berubah menjadi pindah dana.
    TransactionFormEvent.TransferFirstClicked -> if (isEditing) this else copy(
        expenseDraft = copy(expenseDraft = null),
        type = TransactionType.TRANSFER,
        target = source,
        source = null,
        amount = source?.let { KeypadExpression.of(amountValue - assets.available(it)) } ?: amount,
        note = "",
        receiptUri = null,
        inputSource = InputSource.MANUAL,
        sheet = null,
    )
    TransactionFormEvent.CloseSheet -> copy(
        sheet = if (sheet == TxSheet.SOURCE && !isEditing && type != TransactionType.TRANSFER) TxSheet.AMOUNT else null,
    )
    TransactionFormEvent.DeleteClicked -> copy(confirmDelete = true)
    TransactionFormEvent.DeleteDismissed -> copy(confirmDelete = false)
    TransactionFormEvent.MessageShown -> copy(message = null)
    TransactionFormEvent.SaveSettled -> when (saveStatus) {
        SaveMorphStatus.SUCCESS ->
            if (expenseDraft != null && type == TransactionType.TRANSFER) resumeExpense() else copy(sheet = null, isClosed = true)
        SaveMorphStatus.ERROR -> copy(saveStatus = SaveMorphStatus.IDLE)
        else -> this
    }
    TransactionFormEvent.Back, is TransactionFormEvent.VoiceFinished, TransactionFormEvent.VoiceStopClicked,
    TransactionFormEvent.SaveClicked, TransactionFormEvent.SaveSmartDraft, TransactionFormEvent.DeleteConfirmed,
    TransactionFormEvent.NewCategoryConfirmed -> this
}

/** Hanya isian pengguna; data dari repository tetap yang terbaru. */
fun TransactionFormUiState.withFieldsOf(other: TransactionFormUiState): TransactionFormUiState = copy(
    type = other.type,
    category = other.category,
    amount = other.amount,
    note = other.note,
    date = other.date,
    source = other.source,
    target = other.target,
    receiptUri = other.receiptUri,
    inputSource = other.inputSource,
)

private fun TransactionFormUiState.resumeExpense(): TransactionFormUiState =
    withFieldsOf(checkNotNull(expenseDraft)).copy(
        expenseDraft = null,
        sheet = TxSheet.SOURCE,
        saveStatus = SaveMorphStatus.IDLE,
        message = null,
    )
