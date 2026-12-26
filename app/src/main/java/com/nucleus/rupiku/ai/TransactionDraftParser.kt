package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import java.time.LocalDate

/** Batas panjang nama produk dan nama barang, dipakai parser offline maupun Gemini. */
internal const val MAX_ITEM_NAME = 60
internal const val MAX_NOTE = 100

/** Satu baris belanja di struk; [amount] sudah dikali jumlah barangnya. */
data class ReceiptItem(val name: String, val amount: Long)

data class TransactionDraft(
    val type: TransactionType,
    val category: Category?,
    val amount: Long?,
    val note: String,
    val date: LocalDate?,
    val sourceHint: String?,
    val receiptUri: String?,
    val inputSource: InputSource,
    /** Hanya untuk diperiksa pengguna; tidak disimpan. */
    val items: List<ReceiptItem> = emptyList(),
    /** Nama produk atau inti transaksi; [note] hanya keterangan tambahan. */
    val itemName: String = "",
) {
    /** Tidak ada yang terbaca selain jenis dan tanggal. */
    val isEmpty: Boolean
        get() = (amount ?: 0) <= 0 && category == null && itemName.isBlank() && note.isBlank() && items.isEmpty()
}

interface TransactionDraftParser {
    suspend fun parseVoice(transcript: String, today: LocalDate): TransactionDraft
    suspend fun parseReceipt(imageBytes: ByteArray, today: LocalDate): TransactionDraft
}
