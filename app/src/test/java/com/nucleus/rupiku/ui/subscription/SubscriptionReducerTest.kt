package com.nucleus.rupiku.ui.subscription

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionReducerTest {
    private val list = SubscriptionUiState(today = SampleData.today, bills = SampleData.bills, assets = SampleData.assets)

    @Test fun `month totals`() {
        assertEquals(394_000L, list.monthTotal)
        assertEquals(379_000L, list.unpaidTotal)
    }

    @Test fun `add flow goes category, details, source`() {
        val form = list.reduce(SubscriptionEvent.AddClicked)
        assertEquals(SubscriptionForm(dueDate = SampleData.today), form.form)
        val details = form.reduce(SubscriptionEvent.CategorySelected(Category.HIBURAN))
        assertEquals(SubSheet.DETAILS, details.form?.sheet)
        val filled = details.reduce(SubscriptionEvent.NameChanged("Netflix")).reduce(SubscriptionEvent.KeypadPressed(KeypadKey.Digit(5)))
        assertTrue(filled.form!!.canContinue)
        val source = filled.reduce(SubscriptionEvent.DetailsDone)
        assertEquals(SubSheet.SOURCE, source.form?.sheet)
        assertFalse(source.form!!.canSave)
        assertTrue(source.reduce(SubscriptionEvent.SourceSelected(SampleData.bcaUtama)).form!!.canSave)
    }

    @Test fun `back from form returns to list`() {
        assertNull(list.reduce(SubscriptionEvent.AddClicked).reduce(SubscriptionEvent.Back).form)
    }
}
