package com.nucleus.rupiku.ui.more

import com.nucleus.rupiku.ui.model.StreakUi
import com.nucleus.rupiku.ui.model.UserUi
import com.nucleus.rupiku.ui.theme.AppThemeMode

data class MoreUiState(
    val user: UserUi,
    val streak: StreakUi = StreakUi(days = 0, earned = emptySet()),
    val budgetNearAlert: Boolean = true,
    val budgetOverAlert: Boolean = true,
    val dailyReminder: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val confirmDelete: Boolean = false,
    val confirmLogout: Boolean = false,
    val message: String? = null,
    val isSignedOut: Boolean = false,
)

/** Nama tersimpan yang kosong atau tidak dikenal berarti mengikuti sistem. */
fun themeModeOf(name: String?): AppThemeMode =
    AppThemeMode.entries.firstOrNull { it.name == name } ?: AppThemeMode.SYSTEM

sealed interface MoreEvent {
    data object StreakClicked : MoreEvent
    data object AssistantClicked : MoreEvent
    data object SubscriptionClicked : MoreEvent
    data object CategoryClicked : MoreEvent
    data class BudgetNearToggled(val on: Boolean) : MoreEvent
    data class BudgetOverToggled(val on: Boolean) : MoreEvent
    data class ReminderToggled(val on: Boolean) : MoreEvent
    data class ThemeModeSelected(val mode: AppThemeMode) : MoreEvent
    data object ExportClicked : MoreEvent
    data object DeleteAllClicked : MoreEvent
    data object DeleteConfirmed : MoreEvent
    data object DeleteDismissed : MoreEvent
    data object ExportFirstClicked : MoreEvent
    data object LogoutClicked : MoreEvent
    data object LogoutConfirmed : MoreEvent
    data object LogoutDismissed : MoreEvent
    data object MessageShown : MoreEvent
}

fun MoreUiState.reduce(event: MoreEvent): MoreUiState = when (event) {
    MoreEvent.DeleteAllClicked -> copy(confirmDelete = true)
    MoreEvent.DeleteDismissed, MoreEvent.DeleteConfirmed, MoreEvent.ExportFirstClicked -> copy(confirmDelete = false)
    MoreEvent.LogoutClicked -> copy(confirmLogout = true)
    MoreEvent.LogoutDismissed, MoreEvent.LogoutConfirmed -> copy(confirmLogout = false)
    MoreEvent.MessageShown -> copy(message = null)
    // Pengaturan baru berubah setelah tersimpan, lewat aliran preferensi.
    is MoreEvent.BudgetNearToggled, is MoreEvent.BudgetOverToggled, is MoreEvent.ReminderToggled,
    is MoreEvent.ThemeModeSelected, MoreEvent.StreakClicked, MoreEvent.AssistantClicked,
    MoreEvent.SubscriptionClicked, MoreEvent.CategoryClicked, MoreEvent.ExportClicked -> this
}
