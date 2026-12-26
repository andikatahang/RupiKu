package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType

data class PurchaseQuery(val price: Long, val category: Category?)

object PurchaseParser {
    /** null jika harga tidak disebut */
    fun parse(text: String): PurchaseQuery? =
        AmountText.parse(text)?.let { PurchaseQuery(it, CategoryKeywords.find(text, TransactionType.EXPENSE)) }

    /** Rencana membeli, bukan cerita atau pertanyaan soal pembelian yang sudah lewat. */
    fun isPurchase(text: String): Boolean =
        PLAN.containsMatchIn(text) ||
            (BUY.containsMatchIn(text) && !PAST.containsMatchIn(text) && AmountText.parse(text) != null)

    private const val BUY_WORDS = "beli|membeli|belikan|beliin|checkout"
    private val BUY = wordRegex(BUY_WORDS)
    private val PAST = wordRegex("udah|sudah|kemarin|tadi|barusan|habis|abis")

    /** Kata niat paling jauh dua kata sebelum "beli": "pengen banget beli", bukan "mau tahu bulan ini beli apa". */
    private val PLAN = wordRegex(
        """(?:mau|ingin|pengen|pengin|pingin|kepengen|kepingin|boleh|rencana|berencana|niat)(?:\s+\S+){0,2}\s+""" +
            "(?:$BUY_WORDS)",
    )
}
