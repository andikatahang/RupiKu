package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType.EXPENSE
import com.nucleus.rupiku.domain.TransactionType.INCOME
import com.nucleus.rupiku.domain.TransactionType.TRANSFER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryKeywordsTest {
    @Test
    fun `finds expense categories`() {
        mapOf(
            "Nasi goreng" to Category.MAKANAN,
            "beli KOPI susu" to Category.MINUMAN,
            "naik gojek" to Category.TRANSPORTASI,
            "sepatu baru" to Category.BELANJA,
            "isi pulsa" to Category.PULSA_INTERNET,
            "beli sabun" to Category.KEBUTUHAN_PRIBADI,
            "tiket bioskop" to Category.HIBURAN,
            "spotify bulanan" to Category.LANGGANAN,
            "token listrik" to Category.LISTRIK,
            "bayar pdam" to Category.AIR,
            "beli obat" to Category.KESEHATAN,
            "bayar ukt" to Category.PENDIDIKAN,
            "bayar kos" to Category.SEWA,
            "kirim ke orang tua" to Category.KELUARGA,
            "kado ulang tahun" to Category.HADIAH,
        ).forEach { (text, category) -> assertEquals(text, category, CategoryKeywords.find(text, EXPENSE)) }
    }

    @Test
    fun `category names and everyday words are recognised`() {
        mapOf(
            "makanan kucing" to Category.MAKANAN,
            "belanja bulanan" to Category.BELANJA,
            "beli roti" to Category.MAKANAN,
            "hiburan akhir pekan" to Category.HIBURAN,
            "naik angkot" to Category.TRANSPORTASI,
        ).forEach { (text, category) -> assertEquals(text, category, CategoryKeywords.find(text, EXPENSE)) }
    }

    @Test
    fun `generic words only count when nothing more specific matches`() {
        mapOf(
            "jajan boba" to Category.MINUMAN,
            "belanja sabun" to Category.KEBUTUHAN_PRIBADI,
            "belanja bulanan" to Category.BELANJA,
            "jajan di kantin" to Category.MAKANAN,
        ).forEach { (text, category) -> assertEquals(text, category, CategoryKeywords.find(text, EXPENSE)) }
    }

    @Test
    fun `custom category is found by its name, longest first`() {
        val cafe = Category.custom(1, "Kafe", Category.MINUMAN, EXPENSE)
        val campusCafe = Category.custom(2, "Kafe Kampus", Category.MINUMAN, EXPENSE)
        val custom = listOf(cafe, campusCafe)
        assertEquals(campusCafe, CategoryKeywords.findCustom("jajan di kafe kampus 20rb", EXPENSE, custom))
        assertEquals(cafe, CategoryKeywords.findCustom("kafe 20rb", EXPENSE, custom))
        assertNull(CategoryKeywords.findCustom("kafe 20rb", INCOME, custom))
        assertNull(CategoryKeywords.findCustom("kopi 20rb", EXPENSE, custom))
    }

    @Test
    fun `finds income categories`() {
        mapOf(
            "honor proyek" to Category.GAJI,
            "dividen saham" to Category.INVESTASI,
            "bunga tabungan" to Category.BUNGA,
            "cashback belanja" to Category.CASHBACK,
        ).forEach { (text, category) -> assertEquals(text, category, CategoryKeywords.find(text, INCOME)) }
    }

    @Test
    fun `matches whole words only`() {
        assertNull(CategoryKeywords.find("pairing kosong tehnik", EXPENSE))
    }

    @Test
    fun `the earliest word wins`() {
        assertEquals(Category.MINUMAN, CategoryKeywords.find("kopi dan nasi", EXPENSE))
    }

    @Test
    fun `transfer type and unknown words have no category`() {
        assertNull(CategoryKeywords.find("pindah buat makan", TRANSFER))
        assertNull(CategoryKeywords.find("terima transfer", INCOME))
    }
}
