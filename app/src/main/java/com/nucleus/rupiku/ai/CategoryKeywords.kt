package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType

/** Regex untuk [pattern] sebagai kata utuh, tanpa membedakan huruf besar. */
internal fun wordRegex(pattern: String): Regex =
    Regex("""(?<![\p{L}\p{N}])(?:$pattern)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)

/** Menebak kategori bawaan dari kata kunci; jika dua cocok, kata yang muncul lebih dulu yang dipakai. */
object CategoryKeywords {
    private val KEYWORDS: List<Pair<Category, Regex>> = listOf(
        Category.MAKANAN to "makan|makanan|nasi|ayam|bakso|sarapan|mie|roti|snack|gorengan|sate|soto|martabak|seblak",
        Category.MINUMAN to "minum|minuman|kopi|teh|jus|boba|susu",
        Category.TRANSPORTASI to "transportasi|ojek|gojek|grab|bensin|parkir|bus|kereta|angkot|taksi|tol|krl|mrt",
        Category.BELANJA to "sepatu|sandal|baju|kaos|jaket|tas|celana|keyboard|hp|laptop",
        Category.PULSA_INTERNET to "pulsa|kuota|wifi|internet",
        Category.KEBUTUHAN_PRIBADI to "sabun|sampo|skincare",
        Category.HIBURAN to "hiburan|film|bioskop|game|konser",
        Category.LANGGANAN to "spotify|netflix|langganan",
        Category.LISTRIK to "listrik|token",
        Category.AIR to "pdam|air",
        Category.KESEHATAN to "kesehatan|obat|dokter|vitamin",
        Category.PENDIDIKAN to "pendidikan|buku|kuliah|kursus|ukt",
        Category.SEWA to "kos|kost|sewa",
        Category.KELUARGA to "keluarga|orang tua",
        Category.HADIAH to "hadiah|kado",
        Category.GAJI to "gaji|freelance|honor",
        Category.INVESTASI to "dividen|investasi",
        Category.BUNGA to "bunga",
        Category.CASHBACK to "cashback",
    ).map { (category, words) -> category to wordRegex(words) }

    // Kata umum hanya dipakai jika tidak ada kata yang lebih spesifik ("jajan boba" tetap minuman).
    private val GENERIC_KEYWORDS: List<Pair<Category, Regex>> = listOf(
        Category.MAKANAN to "jajan",
        Category.BELANJA to "belanja",
    ).map { (category, words) -> category to wordRegex(words) }

    fun find(text: String, type: TransactionType): Category? =
        earliest(KEYWORDS, text, type) ?: earliest(GENERIC_KEYWORDS, text, type)

    private fun earliest(keywords: List<Pair<Category, Regex>>, text: String, type: TransactionType): Category? = keywords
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

    /** Kategori kustom yang namanya disebut; nama terpanjang menang. Dicocokkan di HP, tidak dikirim ke Gemini. */
    fun findCustom(text: String, type: TransactionType, custom: List<Category>): Category? = custom
        .filter {
            when (type) {
                TransactionType.EXPENSE -> it.forExpense
                TransactionType.INCOME -> it.forIncome
                TransactionType.TRANSFER -> false
            }
        }
        .filter { wordRegex(Regex.escape(it.label)).containsMatchIn(text) }
        .maxByOrNull { it.label.length }
}
