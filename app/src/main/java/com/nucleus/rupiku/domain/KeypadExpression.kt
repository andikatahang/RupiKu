package com.nucleus.rupiku.domain

sealed interface KeypadKey {
    data class Digit(val digit: Int) : KeypadKey {
        init {
            require(digit in 0..9) { "digit harus 0–9" }
        }
    }
    data object TripleZero : KeypadKey
    data object Plus : KeypadKey
    data object Minus : KeypadKey
    data object Backspace : KeypadKey
    data object Clear : KeypadKey
}

/**
 * Ekspresi keypad kalkulator, disimpan mentah seperti "20000+5000".
 * Immutable: [press] selalu mengembalikan salinan baru.
 */
data class KeypadExpression(val raw: String = "") {

    fun press(key: KeypadKey): KeypadExpression = when (key) {
        is KeypadKey.Digit -> appendDigits(key.digit.toString())
        KeypadKey.TripleZero -> if (lastNumber().let { it.isEmpty() || it == "0" }) this else appendDigits("000")
        KeypadKey.Plus -> appendOperator('+')
        KeypadKey.Minus -> appendOperator('-')
        KeypadKey.Backspace -> copy(raw = raw.dropLast(1))
        KeypadKey.Clear -> KeypadExpression()
    }

    /** Hasil hitungan kiri ke kanan; operator di akhir diabaikan; null jika kosong. */
    val value: Long?
        get() {
            if (raw.isEmpty()) return null
            var total = 0L
            var sign = 1L
            var current = ""
            for (c in raw) {
                if (c.isDigit()) {
                    current += c
                } else {
                    total += sign * (current.toLongOrNull() ?: 0L)
                    sign = if (c == '+') 1L else -1L
                    current = ""
                }
            }
            return total + sign * (current.toLongOrNull() ?: 0L)
        }

    val hasOperator: Boolean get() = raw.any { it == '+' || it == '-' }

    val display: String
        get() = buildString {
            var current = ""
            for (c in raw) {
                if (c.isDigit()) {
                    current += c
                } else {
                    append(current.toLong().toGrouped())
                    append(if (c == '+') " + " else " $MINUS ")
                    current = ""
                }
            }
            if (current.isNotEmpty()) append(current.toLong().toGrouped())
        }

    private fun lastNumber(): String = raw.takeLastWhile { it.isDigit() }

    private fun appendDigits(digits: String): KeypadExpression {
        val next = if (lastNumber() == "0") raw.dropLast(1) + digits else raw + digits
        return if (next.takeLastWhile { it.isDigit() }.length > MAX_DIGITS) this else copy(raw = next)
    }

    private fun appendOperator(op: Char): KeypadExpression = when {
        raw.isEmpty() -> this
        raw.last() == '+' || raw.last() == '-' -> copy(raw = raw.dropLast(1) + op)
        else -> copy(raw = raw + op)
    }

    companion object {
        const val MAX_DIGITS = 12

        fun of(amount: Long): KeypadExpression = KeypadExpression(if (amount > 0) amount.toString() else "")
    }
}
