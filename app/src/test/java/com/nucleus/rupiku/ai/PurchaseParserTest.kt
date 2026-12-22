package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PurchaseParserTest {
    @Test
    fun `reads price and category`() {
        assertEquals(PurchaseQuery(800_000, Category.BELANJA), PurchaseParser.parse("Boleh beli sepatu 800rb?"))
        assertEquals(PurchaseQuery(800_000, null), PurchaseParser.parse("800rb"))
    }

    @Test
    fun `returns null without a price`() {
        assertNull(PurchaseParser.parse("Boleh beli sepatu?"))
    }
}
