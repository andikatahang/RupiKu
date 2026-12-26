package com.nucleus.rupiku.ai

import java.math.BigDecimal

/** Membaca nominal Rupiah dari teks bebas, misalnya "800rb" atau "1 juta 500 ribu". */
object AmountText {
    private const val MIN_WITHOUT_UNIT = 1_000L
    private const val MAX_AMOUNT = 999_999_999_999L
    private val COMPOUND = Regex("""(\d+(?:[.,]\d+)?)\s*(?:jt|juta)\s+(\d{1,3})\s*(?:rb|ribu)\b""", RegexOption.IGNORE_CASE)
    private val AMOUNT = Regex("""(rp\.?\s*)?(\d+(?:[.,]\d+)*)\s*(rb|ribu|k|jt|juta)?\b""", RegexOption.IGNORE_CASE)
    private val CENTS = Regex(""",\d{1,2}$""")

    fun parse(text: String): Long? {
        COMPOUND.find(text)?.let { m ->
            return valid(scaled(m.groupValues[1], 1_000_000) + scaled(m.groupValues[2], 1_000))
        }
        val found = AMOUNT.findAll(text).mapNotNull { m ->
            val (prefix, number, unit) = m.destructured
            val value = when (unit.lowercase()) {
                "rb", "ribu", "k" -> scaled(number, 1_000)
                "jt", "juta" -> scaled(number, 1_000_000)
                // Sen dibuang dulu, supaya "Rp800.000,00" tidak terbaca 80 juta.
                else -> number.replace(CENTS, "").filter(Char::isDigit).toBigDecimal()
            }
            valid(value)?.let { (prefix.isNotEmpty() || unit.isNotEmpty()) to it }
        }.toList()
        return found.filter { it.first }.maxOfOrNull { it.second }
            ?: found.map { it.second }.filter { it >= MIN_WITHOUT_UNIT }.maxOrNull()
    }

    /** Membuang nominal uang dari teks; jumlah barang seperti "2 porsi" tetap ada. */
    fun strip(text: String): String = AMOUNT.replace(COMPOUND.replace(text, " ")) { m ->
        val (prefix, number, unit) = m.destructured
        val isMoney = prefix.isNotEmpty() || unit.isNotEmpty() || number.count(Char::isDigit) >= 4
        if (isMoney) " " else m.value
    }

    private fun scaled(number: String, factor: Int): BigDecimal =
        number.replace(',', '.').toBigDecimalOrNull()?.multiply(factor.toBigDecimal()) ?: BigDecimal.ZERO

    private fun valid(value: BigDecimal): Long? =
        value.takeIf { it > BigDecimal.ZERO && it <= MAX_AMOUNT.toBigDecimal() }?.toLong()
}
