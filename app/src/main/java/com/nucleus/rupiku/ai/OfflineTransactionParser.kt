package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import java.time.LocalDate

/** Parser tanpa internet, berbasis kata kunci. Hasilnya tetap diperiksa pengguna sebelum disimpan. */
class OfflineTransactionParser : TransactionDraftParser {

    override suspend fun parseVoice(transcript: String, today: LocalDate): TransactionDraft {
        val type = typeOf(transcript)
        return TransactionDraft(
            type = type,
            category = CategoryKeywords.find(transcript, type),
            amount = AmountText.parse(transcript),
            note = transcript,
            date = if (YESTERDAY.containsMatchIn(transcript)) today.minusDays(1) else today,
            sourceHint = sourceHint(transcript),
            receiptUri = null,
            inputSource = InputSource.VOICE,
        )
    }

    /** Struk tidak bisa dibaca offline; nominal dibiarkan kosong supaya diisi manual. */
    override suspend fun parseReceipt(imageBytes: ByteArray, today: LocalDate) = TransactionDraft(
        type = TransactionType.EXPENSE,
        category = null,
        amount = null,
        note = "",
        date = today,
        sourceHint = null,
        receiptUri = null,
        inputSource = InputSource.RECEIPT,
    )

    // Pindah dana dicek lebih dulu: "pindah gaji" adalah pindah dana, bukan pemasukan.
    private fun typeOf(text: String): TransactionType = when {
        TRANSFER.containsMatchIn(text) -> TransactionType.TRANSFER
        INCOME.containsMatchIn(text.replace(ENTRANCE_FEE, "")) -> TransactionType.INCOME
        else -> TransactionType.EXPENSE
    }

    private fun sourceHint(text: String): String? {
        val keyword = PAID_WITH.find(text) ?: FROM.find(text) ?: return null
        val rest = text.substring(keyword.range.last + 1)
        val end = HINT_END.find(rest)?.range?.first ?: rest.length
        return rest.substring(0, end).trim().ifEmpty { null }
    }

    private companion object {
        val TRANSFER = wordRegex("pindah|top up|topup")
        val INCOME = wordRegex("gaji|terima|dapat|masuk|cashback|dividen")
        val ENTRANCE_FEE = wordRegex("(?:tiket|biaya) masuk")
        val YESTERDAY = wordRegex("kemarin")
        val PAID_WITH = wordRegex("pakai|lewat|via")
        val FROM = wordRegex("dari")
        val HINT_END = Regex(
            """[,;!?]|[.:](?=\s|$)|(?<![\p{L}\p{N}])""" +
                """(?:(?:kemarin|hari ini|tadi|dari)(?![\p{L}\p{N}])|rp\.?\s*\d|\d+(?:[.,]\d+)*\s*(?:rb|ribu|k|jt|juta)\b)""",
            RegexOption.IGNORE_CASE,
        )
    }
}
