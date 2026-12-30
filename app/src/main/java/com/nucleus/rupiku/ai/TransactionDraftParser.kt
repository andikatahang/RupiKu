package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import java.time.LocalDate

/** Batas panjang nama produk dan nama barang, dipakai parser offline maupun Gemini. */
internal const val MAX_ITEM_NAME = 60
internal const val MAX_NOTE = 100
internal const val MAX_NOTE_WORDS = 8

private val WORD_REGEX = Regex("""\S+""")

/** Menghitung jumlah kata (token non-spasi) pada keterangan transaksi. */
internal fun countNoteWords(text: String): Int = WORD_REGEX.findAll(text).count()

/**
 * Membatasi keterangan transaksi maksimal [maxWords] kata dan [MAX_NOTE] karakter.
 * Spasi di akhir tetap dipertahankan selama jumlah kata belum mencapai batas agar mengetik terasa alami.
 */
internal fun clampNoteWords(text: String, maxWords: Int = MAX_NOTE_WORDS): String {
    val bounded = text.take(MAX_NOTE)
    val matches = WORD_REGEX.findAll(bounded).toList()
    if (matches.size < maxWords) return bounded
    val cutoff = matches[maxWords - 1].range.last + 1
    return bounded.substring(0, cutoff)
}
internal const val MAX_AMOUNT = 999_999_999_999L
internal const val MAX_QUANTITY = 999

/** Satu baris belanja di struk. */
data class ReceiptItem(val name: String, val unitPrice: Long, val quantity: Int = 1) {
    val total: Long get() = unitPrice * quantity

    val isValid: Boolean get() = name.isNotBlank() && unitPrice in 1..MAX_AMOUNT && quantity in 1..MAX_QUANTITY
}

data class TransactionDraft(
    val type: TransactionType,
    val category: Category?,
    val amount: Long?,
    val note: String,
    val date: LocalDate?,
    val sourceHint: String?,
    val receiptUri: String?,
    val inputSource: InputSource,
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
