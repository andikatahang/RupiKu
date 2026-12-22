package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.FundSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceMatcherTest {
    private val bca = NamedSource(FundSource(1, null), "BCA", null)
    private val bcaJajan = NamedSource(FundSource(1, 10), "BCA", "Jajan")
    private val goPay = NamedSource(FundSource(2, null), "GoPay", null)
    private val goPayUkt = NamedSource(FundSource(2, 20), "GoPay", "Tabungan (UKT)")
    private val goPayMakan = NamedSource(FundSource(2, 21), "GoPay", "Makan")
    private val cashMakan = NamedSource(FundSource(3, 30), "Cash", "Makan")
    private val sources = listOf(bca, bcaJajan, goPay, goPayUkt, goPayMakan, cashMakan)

    private fun named(asset: String, pocket: String? = null) = NamedSource(FundSource(9, null), asset, pocket)

    @Test
    fun `asset and pocket beats asset only`() {
        assertEquals(bcaJajan, SourceMatcher.find("pakai bca jajan", sources))
        assertEquals(cashMakan, SourceMatcher.find("Makan dari Cash", sources))
    }

    @Test
    fun `asset alone means its unallocated part`() {
        assertEquals(goPay, SourceMatcher.find("pakai gopay", sources))
        assertEquals(bca, SourceMatcher.find("saldo BCAku", sources))
    }

    @Test
    fun `pocket alone counts only when unique`() {
        assertEquals(goPayUkt, SourceMatcher.find("dari tabungan (ukt)", sources))
        assertNull(SourceMatcher.find("uang makan", sources))
    }

    @Test
    fun `doubt means null`() {
        assertNull(SourceMatcher.find("BCA atau GoPay", sources))
        assertNull(SourceMatcher.find("BCAX", sources))
        assertNull(SourceMatcher.find("apa saja", listOf(named(""), named(" ", " "))))
    }

    @Test
    fun `longer name beats the shorter name inside it`() {
        val syariah = named("BCA Syariah")
        assertEquals(syariah, SourceMatcher.find("pakai BCA Syariah", sources + syariah))
        assertEquals(bca, SourceMatcher.find("pakai BCA", sources + syariah))
    }

    @Test
    fun `redacts every name regardless of case`() {
        assertEquals(
            "dari sumber dana sumber dana, atau sumber dana?",
            SourceMatcher.redact("dari bca JAJAN, atau tabungan (ukt)?", sources),
        )
    }

    @Test
    fun `redacts names with regex characters and punctuation edges`() {
        val tricky = listOf(named("C++", "(Darurat)"), named("a.b", "[x]*"), named("\\E$1"))
        val redacted = SourceMatcher.redact("C++ (darurat) a.b [x]* \\E$1.", tricky)

        assertEquals("sumber dana sumber dana sumber dana sumber dana sumber dana.", redacted)
        assertEquals("aXb", SourceMatcher.redact("aXb", tricky))
    }

    @Test
    fun `longer and overlapping names leave no fragment`() {
        assertEquals(
            "cek sumber dana",
            SourceMatcher.redact("cek BCA Syariah", listOf(named("BCA"), named("BCA Syariah"))),
        )
        assertEquals(
            "cek sumber dana",
            SourceMatcher.redact("cek Tabungan BCA  Utama", listOf(named("Tabungan BCA", "BCA Utama "))),
        )
    }

    @Test
    fun `redacts names carrying a possessive suffix`() {
        assertEquals("sumber dananya dan sumber danaku", SourceMatcher.redact("BCAnya dan gopayku", sources))
    }

    @Test
    fun `replacement text is not redacted again`() {
        assertEquals("sumber dana", SourceMatcher.redact("BCA", listOf(named("BCA"), named("DANA"))))
    }

    @Test
    fun `keeps partial words and ignores blank names`() {
        assertEquals("BCAX pairing", SourceMatcher.redact("BCAX pairing", listOf(named("BCA", "air"))))
        assertEquals("beli kopi", SourceMatcher.redact("beli kopi", listOf(named("", "  "))))
        assertEquals("beli kopi", SourceMatcher.redact("beli kopi", emptyList()))
    }
}
