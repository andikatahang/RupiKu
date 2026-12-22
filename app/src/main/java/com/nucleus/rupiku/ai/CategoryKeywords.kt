package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType

/** Regex untuk [pattern] sebagai kata utuh, tanpa membedakan huruf besar. */
internal fun wordRegex(pattern: String): Regex =
    Regex("""(?<![\p{L}\p{N}])(?:$pattern)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)

/** Menebak kategori bawaan dari kata kunci; jika dua cocok, kata yang muncul lebih dulu yang dipakai. */
object CategoryKeywords {
    private val KEYWORDS: List<Pair<Category, Regex>> = listOf(
        Category.MAKANAN to "makan|nasi|ayam|bakso|sarapan",
        Category.MINUMAN to "minum|kopi|teh|jus|boba",
        Category.TRANSPORTASI to "ojek|gojek|grab|bensin|parkir|bus|kereta",
        Category.BELANJA to "sepatu|baju|tas|celana|keyboard|hp|laptop",
        Category.PULSA_INTERNET to "pulsa|kuota|wifi|internet",
        Category.KEBUTUHAN_PRIBADI to "sabun|sampo|skincare",
        Category.HIBURAN to "film|bioskop|game|konser",
        Category.LANGGANAN to "spotify|netflix|langganan",
        Category.LISTRIK to "listrik|token",
        Category.AIR to "pdam|air",
        Category.KESEHATAN to "obat|dokter|vitamin",
        Category.PENDIDIKAN to "buku|kuliah|kursus|ukt",
        Category.SEWA to "kos|kost|sewa",
        Category.KELUARGA to "keluarga|orang tua",
        Category.HADIAH to "hadiah|kado",
        Category.GAJI to "gaji|freelance|honor",
        Category.INVESTASI to "dividen|investasi",
        Category.BUNGA to "bunga",
        Category.CASHBACK to "cashback",
    ).map { (category, words) -> category to wordRegex(words) }

    fun find(text: String, type: TransactionType): Category? = KEYWORDS
        .filter { (category, _) ->
            when (type) {
                TransactionType.EXPENSE -> category.forExpense
                TransactionType.INCOME -> category.forIncome
                TransactionType.TRANSFER -> false
            }
        }
        .mapNotNull { (category, regex) -> regex.find(text)?.let { it.range.first to category } }
        .minByOrNull { it.first }
        ?.second
}
