package com.nucleus.rupiku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryTest {
    @Test fun `has sixteen fixed categories with Lainnya last`() {
        assertEquals(16, Category.entries.size)
        assertEquals(Category.LAINNYA, Category.entries.last())
    }

    @Test fun `fromKey finds category by key and returns null for unknown`() {
        assertEquals(Category.PULSA_INTERNET, Category.fromKey("pulsa_internet"))
        assertNull(Category.fromKey("laundry"))
    }

    @Test fun `keys are unique`() {
        assertEquals(16, Category.entries.map { it.key }.toSet().size)
    }
}
