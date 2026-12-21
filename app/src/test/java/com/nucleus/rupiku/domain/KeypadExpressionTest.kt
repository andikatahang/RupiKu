package com.nucleus.rupiku.domain

import com.nucleus.rupiku.domain.KeypadKey.Backspace
import com.nucleus.rupiku.domain.KeypadKey.Clear
import com.nucleus.rupiku.domain.KeypadKey.Digit
import com.nucleus.rupiku.domain.KeypadKey.Minus
import com.nucleus.rupiku.domain.KeypadKey.Plus
import com.nucleus.rupiku.domain.KeypadKey.TripleZero
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeypadExpressionTest {
    private fun keys(vararg k: KeypadKey) = k.fold(KeypadExpression()) { e, key -> e.press(key) }

    @Test fun `empty expression has no value`() {
        assertNull(KeypadExpression().value)
        assertEquals("", KeypadExpression().display)
    }

    @Test fun `digits and triple zero build a number`() {
        val e = keys(Digit(2), Digit(0), TripleZero)
        assertEquals("20000", e.raw)
        assertEquals(20_000L, e.value)
        assertEquals("20.000", e.display)
        assertFalse(e.hasOperator)
    }

    @Test fun `plus and minus are evaluated left to right`() {
        val e = keys(Digit(2), Digit(0), TripleZero, Plus, Digit(5), TripleZero)
        assertEquals("20.000 + 5.000", e.display)
        assertEquals(25_000L, e.value)
        assertTrue(e.hasOperator)
        assertEquals(7_500L, keys(Digit(1), Digit(0), TripleZero, Minus, Digit(2), Digit(5), Digit(0), Digit(0)).value)
    }

    @Test fun `minus is displayed with unicode minus`() {
        assertEquals("10 $MINUS 2", keys(Digit(1), Digit(0), Minus, Digit(2)).display)
    }

    @Test fun `operator first and triple zero first are ignored`() {
        assertEquals("", keys(Plus, Minus, TripleZero).raw)
    }

    @Test fun `second operator replaces the first`() {
        assertEquals("5-", keys(Digit(5), Plus, Minus).raw)
    }

    @Test fun `trailing operator does not change value`() {
        assertEquals(5L, keys(Digit(5), Plus).value)
    }

    @Test fun `leading zero is replaced`() {
        assertEquals("5", keys(Digit(0), Digit(5)).raw)
        assertEquals("0", keys(Digit(0), Digit(0)).raw)
        assertEquals("0", keys(Digit(0), TripleZero).raw)
    }

    @Test fun `backspace and clear`() {
        assertEquals("12", keys(Digit(1), Digit(2), Digit(3), Backspace).raw)
        assertEquals("", keys(Digit(1), Clear).raw)
    }

    @Test fun `each number is limited to twelve digits`() {
        val e = (1..13).fold(KeypadExpression()) { acc, _ -> acc.press(Digit(9)) }
        assertEquals(12, e.raw.length)
    }

    @Test fun `of creates expression from amount`() {
        assertEquals("25000", KeypadExpression.of(25_000).raw)
        assertEquals("", KeypadExpression.of(0).raw)
    }
}
