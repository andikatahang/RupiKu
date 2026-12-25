package com.nucleus.rupiku.ai

import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NameMaskTest {
    private fun asset(id: Long, name: String, vararg pockets: String) = AssetWithPockets(
        AssetEntity(id, name, name, AssetEntity.SOURCE_BANK, 0),
        pockets.mapIndexed { index, pocket -> PocketEntity(id * 10 + index, id, pocket, 0) },
    )

    private val mask = NameMask(
        assets = listOf(asset(1, "Jago", "Utama"), asset(2, "BCA", "Utama", "Jajan"), asset(3, "BCA Syariah")),
        allowed = setOf(2L, 3L),
        custom = listOf(Category.custom(7, "Kucing", Category.LAINNYA, TransactionType.EXPENSE)),
    )

    @Test fun `nama diganti kode lalu dikembalikan`() {
        val masked = mask.mask("Saldo BCA Jajan, bca syariahku, dan kucing?")

        assertEquals("Saldo ASET1 ASET1KANTONG2, ASET2ku, dan KATEGORI1?", masked)
        assertEquals("Saldo BCA Jajan, BCA Syariahku, dan Kucing?", mask.unmask(masked))
    }

    @Test fun `aset tanpa izin tidak punya kode`() {
        assertEquals("Saldo aset tanpa izin berapa?", mask.mask("Saldo Jago berapa?"))
        assertEquals("ASET1KANTONG1", mask.mask("Utama"))
        assertTrue(mask.mentionsClosed("Saldo Jago berapa?"))
        assertFalse(mask.mentionsClosed("Saldo BCA Utama berapa?"))
    }

    @Test fun `email disamarkan dan kode asing dibiarkan`() {
        assertEquals("kirim ke email ya", mask.mask("kirim ke andi@contoh.com ya"))
        assertEquals("ASET9", mask.unmask("ASET9"))
    }

    @Test fun `label kategori`() {
        assertEquals("Makanan", mask.category(Category.MAKANAN.key))
        assertEquals("KATEGORI1", mask.category("custom_7"))
        assertEquals("Kategori lain", mask.category("custom_99"))
    }
}
