package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType.EXPENSE
import com.nucleus.rupiku.domain.TransactionType.INCOME
import com.nucleus.rupiku.domain.TransactionType.TRANSFER
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class OfflineTransactionParserTest {
    private val today = LocalDate.of(2026, 12, 22)

    private fun voice(text: String) = runBlocking { OfflineTransactionParser().parseVoice(text, today) }

    @Test
    fun `parses an expense with its source`() {
        val text = "Beli kopi susu 28 ribu pakai GoPay"

        assertEquals(
            TransactionDraft(
                EXPENSE, Category.MINUMAN, 28_000, "", null, "GoPay", null, InputSource.VOICE,
                itemName = "Kopi susu",
            ),
            voice(text),
        )
    }

    @Test
    fun `purpose moves from the item name to the note`() {
        mapOf(
            "jadi tadi tuh aku beli kopi susu 20 ribu buat nugas" to ("Kopi susu" to "Buat nugas"),
            "hadiah untuk ibu, 100rb via Dana" to ("Hadiah" to "Untuk ibu"),
        ).forEach { (text, expected) -> assertEquals(text, expected, voice(text).let { it.itemName to it.note }) }
        assertEquals(20_000L, voice("jadi tadi tuh aku beli kopi susu 20 ribu buat nugas").amount)
    }

    @Test
    fun `item name keeps the gist and the note stays empty`() {
        mapOf(
            "tadi siang aku beli nasi goreng 2 porsi seharga Rp30.000 pakai BCA Utama" to "Nasi goreng 2 porsi",
            "gaji 2 juta dari kantor pakai BCA" to "Gaji dari kantor",
            "bayar kos 1 juta 500 ribu lewat BCA kemarin" to "Kos",
            "makan malam 20rb" to "Makan malam",
            "buat beli kopi 20rb" to "Kopi",
            "eh jadi tuh tadi aku beli batagor nih dong 15rb" to "Batagor",
            "nasi ayam geprek sambal matah level lima 20rb" to "Nasi ayam geprek sambal matah",
            "15rb" to "",
            "pindah 500rb dari BCA" to "",
            "pakai gopay beli bensin 20rb" to "Bensin",
            "bayar pakai BCA nasi goreng 20rb" to "Nasi goreng",
            "makan pakai" to "Makan",
        ).forEach { (text, name) ->
            assertEquals(text, name, voice(text).itemName)
            assertEquals(text, "", voice(text).note)
        }
    }

    @Test
    fun `detects income and prefers pakai over dari`() {
        val draft = voice("gaji 2 juta dari kantor pakai BCA")

        assertEquals(INCOME, draft.type)
        assertEquals(Category.GAJI, draft.category)
        assertEquals("BCA", draft.sourceHint)
        assertEquals("kantor", voice("terima 50rb dari kantor").sourceHint)
    }

    @Test
    fun `transfer has no category`() {
        listOf("pindah 500rb dari BCA", "top up GoPay 50rb", "topup 50rb", "pindah gaji 1jt").forEach {
            assertEquals(it, TRANSFER, voice(it).type)
            assertNull(it, voice(it).category)
        }
    }

    @Test
    fun `ambiguous words stay expenses`() {
        assertEquals(EXPENSE, voice("tiket masuk 20rb").type)
        assertEquals(EXPENSE, voice("transfer ke teman 20rb").type)
        assertEquals(Category.LISTRIK, voice("token listrik 100rb").category)
    }

    @Test
    fun `kemarin means yesterday`() {
        assertEquals(today.minusDays(1), voice("makan 15rb kemarin").date)
    }

    @Test
    fun `date stays empty unless a day word is said`() {
        assertNull(voice("makan 15rb").date)
        listOf("hari ini", "tadi", "barusan").forEach { assertEquals(it, today, voice("makan 15rb $it").date) }
    }

    @Test
    fun `source hint stops at punctuation, time words, and amounts`() {
        mapOf(
            "makan pakai BCA Utama kemarin" to "BCA Utama",
            "makan via Jago, 15rb" to "Jago",
            "makan lewat GoPay hari ini" to "GoPay",
            "makan pakai OVO tadi pagi" to "OVO",
            "makan pakai GoPay 15 ribu" to "GoPay",
            "makan pakai Dana Rp15.000" to "Dana",
        ).forEach { (text, hint) -> assertEquals(text, hint, voice(text).sourceHint) }
        assertNull(voice("makan 15rb").sourceHint)
        assertNull(voice("makan pakai").sourceHint)
    }

    @Test
    fun `receipt draft leaves the amount empty`() = runBlocking {
        val draft = OfflineTransactionParser().parseReceipt(ByteArray(0), today)

        assertEquals(InputSource.RECEIPT, draft.inputSource)
        assertNull(draft.amount)
    }
}
