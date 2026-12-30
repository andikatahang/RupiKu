package com.nucleus.rupiku.ui.more

import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.StreakUi
import com.nucleus.rupiku.ui.model.UserUi
import com.nucleus.rupiku.ui.theme.AppThemeMode

data class MoreUiState(
    val user: UserUi,
    val streak: StreakUi = StreakUi(days = 0, earned = emptySet()),
    val budgetNearAlert: Boolean = true,
    val budgetOverAlert: Boolean = true,
    val dailyReminder: Boolean = true,
    /** Izin dari HP; false membuat semua toggle notifikasi tampil mati. */
    val notificationsAllowed: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val assets: List<AssetUi> = emptyList(),
    /** Null berarti pengguna belum pernah memilih aset yang boleh dibaca Tanya RupiKu. */
    val allowedAssets: Set<Long>? = null,
    /** Pilihan sementara selama pop-up izin terbuka. */
    val accessDraft: Set<Long>? = null,
    val confirmDelete: Boolean = false,
    val confirmLogout: Boolean = false,
    val message: String? = null,
) {
    val isGuest: Boolean get() = user.email.isEmpty()
}

/** Nama tersimpan yang kosong atau tidak dikenal berarti mengikuti sistem. */
fun themeModeOf(name: String?): AppThemeMode =
    AppThemeMode.entries.firstOrNull { it.name == name } ?: AppThemeMode.SYSTEM

sealed interface MoreEvent {
    data object StreakClicked : MoreEvent
    data object AssistantClicked : MoreEvent
    data object AccessClicked : MoreEvent
    data class AccessChanged(val assetIds: Set<Long>) : MoreEvent
    data object AccessSaved : MoreEvent
    data object AccessClosed : MoreEvent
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
    data object SignInClicked : MoreEvent
    data object LogoutConfirmed : MoreEvent
    data object LogoutDismissed : MoreEvent
    data class NotificationsChecked(val allowed: Boolean) : MoreEvent
    data object NotificationsDenied : MoreEvent
    data object MessageShown : MoreEvent
}

fun MoreUiState.reduce(event: MoreEvent): MoreUiState = when (event) {
    MoreEvent.DeleteAllClicked -> copy(confirmDelete = true)
    MoreEvent.DeleteDismissed, MoreEvent.DeleteConfirmed, MoreEvent.ExportFirstClicked -> copy(confirmDelete = false)
    MoreEvent.LogoutClicked -> copy(confirmLogout = true)
    MoreEvent.LogoutDismissed, MoreEvent.LogoutConfirmed -> copy(confirmLogout = false)
    MoreEvent.AccessClicked -> copy(accessDraft = allowedAssets.orEmpty())
    is MoreEvent.AccessChanged -> copy(accessDraft = event.assetIds)
    MoreEvent.AccessClosed, MoreEvent.AccessSaved -> copy(accessDraft = null)
    MoreEvent.MessageShown -> copy(message = null)
    is MoreEvent.NotificationsChecked -> copy(notificationsAllowed = event.allowed)
    MoreEvent.NotificationsDenied -> copy(message = "Nyalakan notifikasi RupiKu di Pengaturan HP dulu.")
    // Pengaturan baru berubah setelah tersimpan, lewat aliran preferensi.
    is MoreEvent.BudgetNearToggled, is MoreEvent.BudgetOverToggled, is MoreEvent.ReminderToggled,
    is MoreEvent.ThemeModeSelected, MoreEvent.StreakClicked, MoreEvent.AssistantClicked,
    MoreEvent.SubscriptionClicked, MoreEvent.CategoryClicked, MoreEvent.ExportClicked, MoreEvent.SignInClicked -> this
}
