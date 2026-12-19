package com.nucleus.rupiku.ui.more

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.ui.category.CategoryUiState
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoreReducerTest {
    private val state = MoreUiState(user = SampleData.user)

    @Test fun `toggles flip settings`() {
        assertFalse(state.reduce(MoreEvent.BudgetNearToggled(false)).budgetNearAlert)
        assertFalse(state.reduce(MoreEvent.BudgetOverToggled(false)).budgetOverAlert)
        assertFalse(state.reduce(MoreEvent.ReminderToggled(false)).dailyReminder)
    }

    @Test fun `theme mode defaults to system and updates`() {
        assertEquals(AppThemeMode.SYSTEM, state.themeMode)
        val dark = state.reduce(MoreEvent.ThemeModeSelected(AppThemeMode.DARK))
        assertEquals(AppThemeMode.DARK, dark.themeMode)
        assertEquals(AppThemeMode.LIGHT, dark.reduce(MoreEvent.ThemeModeSelected(AppThemeMode.LIGHT)).themeMode)
    }

    @Test fun `delete asks for confirmation`() {
        val s = state.reduce(MoreEvent.DeleteAllClicked)
        assertTrue(s.confirmDelete)
        assertFalse(s.reduce(MoreEvent.DeleteDismissed).confirmDelete)
        assertFalse(s.reduce(MoreEvent.ExportFirstClicked).confirmDelete)
    }

    @Test fun `logout asks for confirmation`() {
        val s = state.reduce(MoreEvent.LogoutClicked)
        assertTrue(s.confirmLogout)
        assertFalse(s.reduce(MoreEvent.LogoutDismissed).confirmLogout)
    }

    @Test fun `unused categories exclude used ones and keep order`() {
        val unused = CategoryUiState(SampleData.categoryUsage).unused
        assertEquals(9, unused.size)
        assertEquals(Category.LAINNYA, unused.last())
    }
}
