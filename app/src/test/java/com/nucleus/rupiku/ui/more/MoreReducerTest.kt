package com.nucleus.rupiku.ui.more

import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoreReducerTest {
    private val state = MoreUiState(user = SampleData.user)

    @Test fun `delete asks for confirmation`() {
        val s = state.reduce(MoreEvent.DeleteAllClicked)
        assertTrue(s.confirmDelete)
        assertFalse(s.reduce(MoreEvent.DeleteDismissed).confirmDelete)
        assertFalse(s.reduce(MoreEvent.ExportFirstClicked).confirmDelete)
        assertFalse(s.reduce(MoreEvent.DeleteConfirmed).confirmDelete)
    }

    @Test fun `logout asks for confirmation`() {
        val s = state.reduce(MoreEvent.LogoutClicked)
        assertTrue(s.confirmLogout)
        assertFalse(s.reduce(MoreEvent.LogoutDismissed).confirmLogout)
        assertFalse(s.reduce(MoreEvent.LogoutConfirmed).confirmLogout)
    }
}
