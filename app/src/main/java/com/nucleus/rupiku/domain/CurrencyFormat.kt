package com.nucleus.rupiku.domain

import java.math.RoundingMode

/** Tanda minus tipografis (U+2212) seperti di papan desain. */
const val MINUS = '−'

private fun groupDigits(digits: String): String = digits.reversed().chunked(3).joinToString(".").reversed()

fun Long.toGrouped(): String {
    val grouped = groupDigits(toString().removePrefix("-"))
    return if (this < 0) "$MINUS$grouped" else grouped
}

fun Long.toRupiah(): String {
    val grouped = groupDigits(toString().removePrefix("-"))
    return if (this < 0) "${MINUS}Rp$grouped" else "Rp$grouped"
}

fun formatPercent(value: Double, decimals: Int = 0): String =
    value.toBigDecimal().setScale(decimals, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + "%"
