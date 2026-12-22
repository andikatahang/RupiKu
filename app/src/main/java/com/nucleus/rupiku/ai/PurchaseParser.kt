package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType

data class PurchaseQuery(val price: Long, val category: Category?)

object PurchaseParser {
    /** null jika harga tidak disebut */
    fun parse(text: String): PurchaseQuery? =
        AmountText.parse(text)?.let { PurchaseQuery(it, CategoryKeywords.find(text, TransactionType.EXPENSE)) }
}
