package com.nucleus.rupiku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryTest {
    @Test fun `has seventeen fixed categories ordered by frequency with Lainnya last`() {
        assertEquals(17, Category.entries.size)
        assertEquals(Category.MAKANAN, Category.entries.first())
        assertEquals(Category.TRANSFER, Category.entries[3])
        assertEquals(Category.LAINNYA, Category.entries.last())
    }

    @Test fun `fromKey finds category by key and returns null for unknown`() {
        assertEquals(Category.PULSA_INTERNET, Category.fromKey("pulsa_internet"))
        assertEquals(Category.TRANSFER, Category.fromKey("transfer"))
        assertNull(Category.fromKey("laundry"))
    }

    @Test fun `keys are unique`() {
        assertEquals(17, Category.entries.map { it.key }.toSet().size)
    }
}
