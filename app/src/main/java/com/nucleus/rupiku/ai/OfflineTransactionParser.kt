package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import java.time.LocalDate

/** Parser tanpa internet, berbasis kata kunci. Hasilnya tetap diperiksa pengguna sebelum disimpan. */
class OfflineTransactionParser : TransactionDraftParser {

    override suspend fun parseVoice(transcript: String, today: LocalDate): TransactionDraft {
        val type = typeOf(transcript)
        val (item, purpose) = if (type == TransactionType.TRANSFER) "" to "" else describe(itemName(transcript))
        return TransactionDraft(
            type = type,
            category = CategoryKeywords.find(transcript, type),
            amount = AmountText.parse(transcript),
            note = clampNoteWords(purpose).trim(),
            date = dateOf(transcript, today),
            sourceHint = sourceHint(transcript),
            receiptUri = null,
            inputSource = InputSource.VOICE,
            itemName = item,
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

    /** Nama barang yang singkat, dan tujuannya ("buat nugas") sebagai keterangan. */
    private fun describe(core: String): Pair<String, String> {
        val purpose = PURPOSE.find(core)
        // Tanpa barang di depannya, "untuk kos" adalah barangnya.
        val item = when {
            purpose == null -> core
            purpose.range.first == 0 -> core.substring(purpose.range.last + 1)
            else -> core.substring(0, purpose.range.first)
        }
        val note = if (purpose != null && purpose.range.first > 0) core.substring(purpose.range.first) else ""
        return item.trim(*EDGES).split(" ").take(MAX_ITEM_WORDS).joinToString(" ").capitalized() to note.trim(*EDGES).capitalized()
    }

    private fun String.capitalized() = replaceFirstChar(Char::uppercase)

    private fun cleanName(text: String): String = AmountText.strip(text)
        .replace(FILLER, " ")
        .replace(SPACE_BEFORE_MARK, "$1")
        .replace(SPACES, " ")
        .trim(*EDGES)
        .take(MAX_ITEM_NAME)

    private companion object {
        const val MAX_ITEM_WORDS = 5
        val EDGES = charArrayOf(' ', ',', '.', ';', ':', '!', '?', '-')
        val PURPOSE = wordRegex("buat|untuk|bareng")
        val TRANSFER = wordRegex("pindah|top up|topup")
        val INCOME = wordRegex("gaji|terima|dapat|masuk|cashback|dividen")
        val ENTRANCE_FEE = wordRegex("(?:tiket|biaya) masuk")
        val YESTERDAY = wordRegex("kemarin")
        val TODAY = wordRegex("hari ini|tadi|barusan")
        val PAID_WITH = wordRegex("pakai|lewat|via")
        val FROM = wordRegex("dari")
        val FILLER = wordRegex(
            """(?:tadi|kemarin)(?:\s+(?:pagi|siang|sore|malam))?|hari ini|barusan|aku|saya|gue|gua|tolong|catat|catatkan|""" +
                "jadi|terus|trus|nih|dong|tuh|sih|deh|kan|kayaknya|kayak|gitu|eh|em|hmm|ini|itu|lagi|mau|" +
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
