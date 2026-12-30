package com.nucleus.rupiku.domain.budget

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import java.time.LocalDate

/** Bajet yang bisa dipilih untuk sebuah pengeluaran. */
data class BudgetChoice(
    val id: Long,
    val name: String,
    val category: Category,
    val source: FundSource?,
    val start: LocalDate,
    val end: LocalDate,
    val remaining: Long,
    val limit: Long = 0L,
)

/** Mencari bajet yang disebut di ucapan atau struk. Berjalan di HP; nama bajet tidak dikirim ke Gemini (FR-034). */
object BudgetMatcher {
    private val SEPARATOR = Regex("""[^\p{L}\p{N}]+""")
    private const val MIN_WORD = 3

    /**
     * Nama utuh mengalahkan [detected] dan nama terpanjang menang. Tanpa nama utuh, satu kata khas sudah cukup
     * untuk bajet di kategori [detected] ("Gojek harian"). Null jika tidak ada atau masih ada dua yang sama kuat.
     */
    fun find(text: String, detected: Category?, budgets: List<BudgetChoice>): BudgetChoice? {
        val words = wordsOf(text)
        val named = budgets.filter { words.mention(it.name) }
        val longest = named.maxOfOrNull { keyOf(it.name).length }
        val best = named.filter { keyOf(it.name).length == longest }
        if (best.isNotEmpty()) return best.singleOrNull() ?: best.singleOrNull { it.category == detected }

        val siblings = budgets.filter { it.category == detected }
        return siblings.singleOrNull { budget ->
            val others = siblings.filter { it != budget }.flatMap { wordsOf(it.name) }
            wordsOf(budget.name).any { it.length >= MIN_WORD && it !in others && it in words }
        }
    }

    /** Pengenal suara kadang memisah nama ("go jek"), jadi beberapa kata berurutan dibandingkan tanpa spasi. */
    private fun List<String>.mention(name: String): Boolean {
        val key = keyOf(name)
        return key.isNotEmpty() && indices.any { start ->
            var joined = ""
            for (i in start until size) {
                joined += this[i]
                if (joined.length >= key.length) break
            }
            joined == key
        }
    }

    private fun wordsOf(text: String): List<String> = text.lowercase().split(SEPARATOR).filter { it.isNotEmpty() }

    private fun keyOf(name: String): String = wordsOf(name).joinToString("")
}
