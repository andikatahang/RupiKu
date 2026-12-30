package com.nucleus.rupiku.ui.transaction

import android.net.Uri
import com.nucleus.rupiku.ai.MAX_AMOUNT
import com.nucleus.rupiku.ai.MAX_ITEM_NAME
import com.nucleus.rupiku.ai.MAX_QUANTITY
import com.nucleus.rupiku.ai.ReceiptItem
import com.nucleus.rupiku.ai.clampNoteWords
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetChoice
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.available
import com.nucleus.rupiku.ui.model.fundSourceOptions
import java.time.LocalDate

/** Isian yang bisa diisi draf suara atau struk. */
enum class DraftField { AMOUNT, CATEGORY, NOTE, ITEM_NAME, SOURCE, DATE }

/** [TransactionFormUiState.budgetId] saat pengguna memilih "Tanpa bajet"; id Room dimulai dari 1. */
const val NO_BUDGET = 0L

/** Lembar bawah yang sedang terbuka. CATEGORY dan BUDGET dipakai halaman rincian (ubah dan konfirmasi); NEW_CATEGORY dari kartu "+ Baru". */
enum class TxSheet { AMOUNT, SOURCE, TARGET, CATEGORY, BUDGET, NEEDS_ASSET, ITEM, NEW_CATEGORY, VOICE, CAMERA }

/** Isian lembar barang; angka disimpan sebagai teks karena bisa kosong saat diketik. [index] null = barang baru. */
data class ItemForm(val index: Int? = null, val name: String = "", val quantity: String = "1", val unitPrice: String = "") {
    val item: ReceiptItem?
        get() = ReceiptItem(name.trim(), unitPrice.toLongOrNull() ?: 0, quantity.toIntOrNull() ?: 0).takeIf { it.isValid }
}

enum class VoiceCaptureStage { LISTENING, PROCESSING, SUCCESS, ERROR }

enum class CameraCaptureStage { CAPTURE, SCANNING }

data class TransactionFormUiState(
    val date: LocalDate,
    val assets: List<AssetUi>,
    val budgets: List<BudgetChoice> = emptyList(),
    /** Pilihan pengguna atau ucapan; null = belum dipilih, [NO_BUDGET] = tanpa bajet. Yang dipakai: [selectedBudget]. */
    val budgetId: Long? = null,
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
    /** Sumber dana diisi aplikasi, bukan dipilih atau disebut pengguna; boleh diganti saat bajetnya berganti (FR-006). */
    val isAutoSource: Boolean = false,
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
    /** Isian manual, suara, atau struk sedang dikonfirmasi sebelum disimpan. */
    val isReviewing: Boolean = false,
    val receiptItems: List<ReceiptItem> = emptyList(),
    val itemForm: ItemForm = ItemForm(),
    /** Nama produk dari draf; digabung ke catatan saat disimpan. */
    val itemName: String = "",
    /** Diisi draf terakhir dan belum diubah pengguna; dikosongkan saat draf diulang. */
    val drafted: Set<DraftField> = emptySet(),
    val assetsLoaded: Boolean = false,
) {
    val isEditing: Boolean get() = editingId != null

    /** Tanpa aset, memulai pencatatan jenis apa pun membuka lembar tambah aset. Baru benar setelah aset selesai dimuat. */
    val needsAsset: Boolean get() = assetsLoaded && assets.isEmpty() && !isEditing

    /** Ubah transaksi dan periksa draf memakai halaman yang sama: pop-up selalu kembali ke halaman itu. */
    val isDetailPage: Boolean get() = isEditing || isReviewing

    /** Bajet di kategori ini yang periodenya memuat tanggal transaksi. */
    val budgetOptions: List<BudgetChoice>
        get() = if (type != TransactionType.EXPENSE) emptyList() else budgets.filter { it.category == category && date in it.start..it.end }

    /** Satu-satunya bajet yang terpotong. Pilihan yang tidak lagi cocok diabaikan. */
    val selectedBudget: BudgetChoice?
        get() = budgetOptions.firstOrNull { it.id == budgetId }
            ?: budgetOptions.singleOrNull().takeIf { budgetId != NO_BUDGET }

    val needsBudget: Boolean get() = budgetOptions.size > 1 && selectedBudget == null && budgetId != NO_BUDGET

    /** X di langkah pencatatan baru membuang isian; di halaman rincian dan pindah dana hanya menutup lembar. */
    val closingDiscards: Boolean
        get() = !isDetailPage && type != TransactionType.TRANSFER &&
            sheet in setOf(TxSheet.BUDGET, TxSheet.AMOUNT, TxSheet.SOURCE, TxSheet.VOICE, TxSheet.CAMERA)

    /** Data wajib yang masih kosong, untuk pemberitahuan di halaman konfirmasi. */
    val missingFields: List<String>
        get() = buildList {
            if (amountValue <= 0) add("nominal")
            if (type != TransactionType.TRANSFER && category == null) add("kategori")
            if (needsBudget) add("bajet")
            if (source == null) add(if (type == TransactionType.INCOME) "kantong tujuan" else "sumber dana")
            if (type == TransactionType.TRANSFER && target == null) add("kantong tujuan")
        }

    val showsItems: Boolean get() = type == TransactionType.EXPENSE && (receiptItems.isNotEmpty() || receiptUri != null)

    val isSamePocket: Boolean get() = source != null && target == source

    val isListening: Boolean get() = sheet == TxSheet.VOICE && voiceStage == VoiceCaptureStage.LISTENING

    /** Kategori yang tampil di grid untuk jenis transaksi saat ini, termasuk kategori kustom. */
    val categoryChoices: List<Category> get() = Category.forType(type, customCategories, categoryOrder)

    val canCreateCategory: Boolean
        get() = newCategoryIcon != null && Category.validateCustomName(newCategoryName, Category.all(customCategories)) == null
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

    /** "Pindah dana dulu": pengeluaran baru yang kantongnya, atau semua kantong, tidak cukup. */
    val offersTransferFirst: Boolean
        get() = !isEditing && type == TransactionType.EXPENSE && saveStatus == SaveMorphStatus.IDLE &&
            ((source != null && !isSourceSufficient) ||
                assets.none { asset -> asset.fundSourceOptions().any { it.balance >= amountValue } })

    val canSave: Boolean
        // Bajet dipilih di halaman rincian, jadi belum menahan langkah sebelumnya.
        get() = amountValue > 0 && source != null && isSourceSufficient && !(isDetailPage && needsBudget) && when (type) {
            TransactionType.EXPENSE, TransactionType.INCOME -> category != null
            TransactionType.TRANSFER -> target != null && target != source
        }
}

sealed interface TransactionFormEvent {
    data object Back : TransactionFormEvent
    /** Ditangani route: membuka halaman tambah aset di atas form. */
    data object AddAssetClicked : TransactionFormEvent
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
    data class ItemNameChanged(val name: String) : TransactionFormEvent
    /** Null = tambah barang. */
    data class ItemClicked(val index: Int?) : TransactionFormEvent
    data class ItemFormChanged(val form: ItemForm) : TransactionFormEvent
    data object ItemSaved : TransactionFormEvent
    data object ItemDeleted : TransactionFormEvent
    data object ReviewClicked : TransactionFormEvent
    data object ReviewClosed : TransactionFormEvent
    data object AmountClicked : TransactionFormEvent
    data object AmountDone : TransactionFormEvent
    data object SourceClicked : TransactionFormEvent
    data object TargetClicked : TransactionFormEvent
    data object CategoryFieldClicked : TransactionFormEvent
    data object BudgetClicked : TransactionFormEvent
    /** Null = tanpa bajet. */
    data class BudgetSelected(val id: Long?) : TransactionFormEvent
    data class SourceSelected(val source: FundSource) : TransactionFormEvent
    data class TargetSelected(val target: FundSource) : TransactionFormEvent
    data object SwapTransferSources : TransactionFormEvent
    data object TransferFirstClicked : TransactionFormEvent
    data object CloseSheet : TransactionFormEvent
    /** Tombol Batal di halaman konfirmasi: seluruh isian dibuang. */
    data object CancelClicked : TransactionFormEvent
    data object SaveClicked : TransactionFormEvent
    data object DeleteClicked : TransactionFormEvent
    data object DeleteConfirmed : TransactionFormEvent
    data object DeleteDismissed : TransactionFormEvent
    /** Animasi tombol simpan selesai. */
    data object SaveSettled : TransactionFormEvent
    data object MessageShown : TransactionFormEvent
}

private val TransactionFormEvent.startsEntry: Boolean
    get() = this is TransactionFormEvent.CategorySelected || this is TransactionFormEvent.KeypadPressed ||
        this == TransactionFormEvent.NewCategoryClicked || this == TransactionFormEvent.SourceClicked ||
        this == TransactionFormEvent.TargetClicked || this == TransactionFormEvent.VoiceClicked ||
        this == TransactionFormEvent.CameraClicked

fun TransactionFormUiState.reduce(event: TransactionFormEvent): TransactionFormUiState =
    if (needsAsset && event.startsEntry) copy(sheet = TxSheet.NEEDS_ASSET) else reduceEntry(event)

private fun TransactionFormUiState.reduceEntry(event: TransactionFormEvent): TransactionFormUiState = when (event) {
    is TransactionFormEvent.TypeSelected -> if (
        expenseDraft != null && type != TransactionType.EXPENSE && event.type == TransactionType.EXPENSE
    ) {
        resumeExpense()
    } else {
        val allowed = Category.forType(event.type, customCategories)
        val keptCategory = category?.takeIf { it in allowed }
        val dropAutoSource = !isEditing && isAutoSource && event.type != TransactionType.EXPENSE
        copy(
            type = event.type,
            sheet = null,
            category = keptCategory,
            source = if (dropAutoSource) null else source,
            isAutoSource = isAutoSource && !dropAutoSource,
            budgetId = budgetId.takeIf { event.type == type },
        )
    }
    is TransactionFormEvent.CategorySelected -> {
        // Halaman rincian tidak mengganti kantong pilihan pengguna; auto-fill bajet hanya untuk pengeluaran.
        val next = copy(category = event.category, budgetId = budgetId.takeIf { event.category == category })
        val fromBudget = next.selectedBudget?.source
        val picked = when {
            isEditing -> source
            isReviewing -> source.takeUnless { isAutoSource } ?: fromBudget ?: next.copy(source = null).withDefaultSource().source
            else -> fromBudget
        }
        next.copy(
            isAutoSource = if (picked == source) isAutoSource else picked != null,
            drafted = drafted - DraftField.CATEGORY -
                listOfNotNull(DraftField.SOURCE.takeIf { picked != source }).toSet(),
            source = picked,
            sheet = when {
                isDetailPage -> null
                next.budgetOptions.isNotEmpty() -> TxSheet.BUDGET
                else -> TxSheet.AMOUNT
            },
        )
    }
    TransactionFormEvent.NewCategoryClicked -> copy(sheet = TxSheet.NEW_CATEGORY, newCategoryName = "", newCategoryIcon = null)
    is TransactionFormEvent.NewCategoryNameChanged -> copy(newCategoryName = event.name.take(Category.MAX_CUSTOM_NAME))
    is TransactionFormEvent.NewCategoryIconPicked -> copy(newCategoryIcon = event.icon)
    is TransactionFormEvent.CustomCategoryCreated ->
        copy(customCategories = (customCategories + event.category).distinctBy { it.key }, newCategoryName = "", newCategoryIcon = null)
            .reduce(TransactionFormEvent.CategorySelected(event.category))
    is TransactionFormEvent.KeypadPressed -> copy(amount = amount.press(event.key), drafted = drafted - DraftField.AMOUNT)
    is TransactionFormEvent.NoteChanged -> copy(note = clampNoteWords(event.note), drafted = drafted - DraftField.NOTE)
    is TransactionFormEvent.ItemNameChanged -> copy(itemName = event.name, drafted = drafted - DraftField.ITEM_NAME)
    is TransactionFormEvent.ItemClicked -> copy(
        sheet = TxSheet.ITEM,
        itemForm = event.index?.let(receiptItems::getOrNull)
            ?.let { ItemForm(event.index, it.name, it.quantity.toString(), it.unitPrice.toString()) }
            ?: ItemForm(),
    )
    is TransactionFormEvent.ItemFormChanged -> copy(
        itemForm = event.form.copy(
            name = event.form.name.take(MAX_ITEM_NAME),
            quantity = event.form.quantity.filter(Char::isDigit).take(MAX_QUANTITY.toString().length),
            unitPrice = event.form.unitPrice.filter(Char::isDigit).take(MAX_AMOUNT.toString().length),
        ),
    )
    TransactionFormEvent.ItemSaved -> {
        val item = itemForm.item
        val index = itemForm.index
        when {
            item == null -> this
            index == null -> copy(receiptItems = receiptItems + item, sheet = null)
            else -> copy(receiptItems = receiptItems.mapIndexed { i, old -> if (i == index) item else old }, sheet = null)
        }
    }
    TransactionFormEvent.ItemDeleted -> copy(receiptItems = receiptItems.filterIndexed { i, _ -> i != itemForm.index }, sheet = null)
    TransactionFormEvent.ReviewClicked -> if (canSave) copy(isReviewing = true, sheet = null) else this
    // Kembali ke langkah sebelumnya: lembar sumber dana untuk pengeluaran/pemasukan, selain itu form.
    TransactionFormEvent.ReviewClosed -> copy(
        isReviewing = false,
        sheet = TxSheet.SOURCE.takeIf { type != TransactionType.TRANSFER && category != null && amountValue > 0 },
    )
    TransactionFormEvent.DateClicked -> copy(datePickerOpen = true)
    is TransactionFormEvent.DatePicked -> copy(date = event.date, datePickerOpen = false, drafted = drafted - DraftField.DATE)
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
    TransactionFormEvent.AmountClicked ->
        copy(sheet = if (type == TransactionType.TRANSFER && !isDetailPage) null else TxSheet.AMOUNT)
    TransactionFormEvent.AmountDone -> when {
        amountValue <= 0 -> this
        type == TransactionType.TRANSFER || isDetailPage || category == null -> copy(sheet = null)
        else -> copy(sheet = TxSheet.SOURCE)
    }
    TransactionFormEvent.SourceClicked -> copy(sheet = TxSheet.SOURCE)
    TransactionFormEvent.BudgetClicked -> copy(sheet = TxSheet.BUDGET)
    is TransactionFormEvent.BudgetSelected -> {
        val next = copy(budgetId = event.id ?: NO_BUDGET, sheet = if (isDetailPage) null else TxSheet.AMOUNT)
        val fromBudget = next.selectedBudget?.source
        when {
            isEditing || source != null && !isAutoSource -> next
            fromBudget != null -> next.copy(source = fromBudget, isAutoSource = true)
            // Alur manual masih punya langkah sumber dana sendiri.
            !isDetailPage -> next.copy(source = null, isAutoSource = false)
            // Isian otomatis dari bajet sebelumnya tidak berlaku lagi.
            else -> next.copy(source = null).withDefaultSource()
        }
    }
    TransactionFormEvent.TargetClicked -> copy(sheet = TxSheet.TARGET)
    TransactionFormEvent.CategoryFieldClicked -> copy(sheet = TxSheet.CATEGORY)
    is TransactionFormEvent.SourceSelected -> copy(
        source = event.source,
        isAutoSource = false,
        drafted = drafted - DraftField.SOURCE,
        sheet = if (type == TransactionType.TRANSFER || isDetailPage) null else sheet,
    )
    is TransactionFormEvent.TargetSelected -> copy(target = event.target, sheet = null)
    TransactionFormEvent.SwapTransferSources -> copy(source = target, target = source, isAutoSource = false, drafted = drafted - DraftField.SOURCE)
    // Mode ubah diabaikan: transaksi lama tidak boleh berubah menjadi pindah dana.
    TransactionFormEvent.TransferFirstClicked -> if (isEditing) this else copy(
        expenseDraft = copy(expenseDraft = null),
        type = TransactionType.TRANSFER,
        target = source,
        source = null,
        isAutoSource = false,
        budgetId = null,
        amount = source?.let { KeypadExpression.of(amountValue - assets.available(it)) } ?: amount,
        note = "",
        receiptUri = null,
        inputSource = InputSource.MANUAL,
        sheet = null,
        isReviewing = false,
        receiptItems = emptyList(),
        itemName = "",
        drafted = emptySet(),
    )
    TransactionFormEvent.CloseSheet -> copy(sheet = null)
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
    TransactionFormEvent.SaveClicked, TransactionFormEvent.DeleteConfirmed, TransactionFormEvent.CancelClicked,
    TransactionFormEvent.NewCategoryConfirmed, TransactionFormEvent.AddAssetClicked -> this
}

/** Form baru yang kosong; hanya jenis dan data dari repository yang dipertahankan. */
fun TransactionFormUiState.cancelled(today: LocalDate) = TransactionFormUiState(
    date = today,
    assets = assets,
    budgets = budgets,
    type = if (expenseDraft != null) TransactionType.EXPENSE else type,
    customCategories = customCategories,
    categoryOrder = categoryOrder,
    voiceAttempt = voiceAttempt,
    assetsLoaded = assetsLoaded,
)

/** Hanya isian pengguna; data dari repository tetap yang terbaru. */
fun TransactionFormUiState.withFieldsOf(other: TransactionFormUiState): TransactionFormUiState = copy(
    type = other.type,
    category = other.category,
    amount = other.amount,
    note = other.note,
    date = other.date,
    source = other.source,
    isAutoSource = other.isAutoSource,
    budgetId = other.budgetId,
    target = other.target,
    receiptUri = other.receiptUri,
    inputSource = other.inputSource,
    isReviewing = other.isReviewing,
    receiptItems = other.receiptItems,
    itemName = other.itemName,
    drafted = other.drafted,
)

private fun TransactionFormUiState.resumeExpense(): TransactionFormUiState {
    val draft = checkNotNull(expenseDraft)
    return withFieldsOf(draft).copy(
        expenseDraft = null,
        sheet = if (draft.isReviewing) null else TxSheet.SOURCE,
        saveStatus = SaveMorphStatus.IDLE,
        message = null,
    )
}
