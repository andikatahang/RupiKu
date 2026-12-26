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
            note = "",
            date = dateOf(transcript, today),
            sourceHint = sourceHint(transcript),
            receiptUri = null,
            inputSource = InputSource.VOICE,
            itemName = if (type == TransactionType.TRANSFER) "" else itemName(transcript),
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

    /** Null jika tidak ada kata hari, supaya tanggal yang sudah dipilih pengguna tidak tertimpa. */
    private fun dateOf(text: String, today: LocalDate): LocalDate? = when {
        YESTERDAY.containsMatchIn(text) -> today.minusDays(1)
        TODAY.containsMatchIn(text) -> today
        else -> null
    }

    private fun sourceHint(text: String): String? {
        val keyword = PAID_WITH.find(text) ?: FROM.find(text) ?: return null
        return text.substring(keyword.range.last + 1, hintEnd(text, keyword)).trim().ifEmpty { null }
    }

    private fun hintEnd(text: String, keyword: MatchResult): Int {
        val start = keyword.range.last + 1
        return HINT_END.find(text.substring(start))?.let { start + it.range.first } ?: text.length
    }

    /** Inti ucapan: tanpa nominal, sumber dana, waktu, dan kata pengantar. */
    private fun itemName(text: String): String {
        val keyword = PAID_WITH.find(text) ?: return cleanName(text)
        val name = cleanName(text.removeRange(keyword.range.first, hintEnd(text, keyword)))
        if (name.isNotEmpty()) return name
        // Sumber dana di depan barang ("pakai gopay beli bensin"): buang kata kunci dan satu kata sesudahnya saja.
        val wordEnd = NEXT_WORD.find(text, keyword.range.last + 1)?.range?.last?.plus(1) ?: (keyword.range.last + 1)
        return cleanName(text.removeRange(keyword.range.first, wordEnd))
    }

    private fun cleanName(text: String): String = AmountText.strip(text)
        .replace(FILLER, " ")
        .replace(SPACE_BEFORE_MARK, "$1")
        .replace(SPACES, " ")
        .trim(' ', ',', '.', ';', ':', '!', '?', '-')
        .take(MAX_ITEM_NAME)
        .replaceFirstChar(Char::uppercase)

    private companion object {
        val TRANSFER = wordRegex("pindah|top up|topup")
        val INCOME = wordRegex("gaji|terima|dapat|masuk|cashback|dividen")
        val ENTRANCE_FEE = wordRegex("(?:tiket|biaya) masuk")
        val YESTERDAY = wordRegex("kemarin")
        val TODAY = wordRegex("hari ini|tadi|barusan")
        val PAID_WITH = wordRegex("pakai|lewat|via")
        val FROM = wordRegex("dari")
        val FILLER = wordRegex(
            """(?:tadi|kemarin)(?:\s+(?:pagi|siang|sore|malam))?|hari ini|barusan|aku|saya|gue|tolong|catat|""" +
                "beli|membeli|bayar|habis|abis|udah|sudah|seharga|harganya|sebesar|rupiah",
        )
        val SPACE_BEFORE_MARK = Regex("""\s+([,.;!?])""")
        val SPACES = Regex("""\s+""")
        val NEXT_WORD = Regex("""\s*\S+""")
        val HINT_END = Regex(
            """[,;!?]|[.:](?=\s|$)|(?<![\p{L}\p{N}])""" +
                """(?:(?:kemarin|hari ini|tadi|dari)(?![\p{L}\p{N}])|rp\.?\s*\d|\d+(?:[.,]\d+)*\s*(?:rb|ribu|k|jt|juta)\b)""",
            RegexOption.IGNORE_CASE,
        )
    }
}
