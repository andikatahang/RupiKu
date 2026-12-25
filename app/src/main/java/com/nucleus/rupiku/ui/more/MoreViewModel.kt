package com.nucleus.rupiku.ui.more

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.AuthRepository
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.data.repository.UserDataRepository
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.common.logFailure
import com.nucleus.rupiku.ui.model.streakUi
import com.nucleus.rupiku.ui.model.toUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate

class MoreViewModel(
    private val auth: AuthRepository,
    private val prefs: UserPreferencesRepository,
    private val transactions: TransactionRepository,
    private val userData: UserDataRepository,
    private val today: StateFlow<LocalDate>,
    private val assets: AssetRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MoreUiState(user = auth.currentUser.toUi()))
    val uiState: StateFlow<MoreUiState> = _uiState.asStateFlow()

    /** Hapus, ekspor, dan keluar bergantian: ketukan saat salah satunya berjalan diabaikan. */
    private var action: Job? = null

    /** Selama dan setelah hapus, tanggal lama dari Room tidak boleh menulis badge lagi. */
    private var isDataDeleted = false

    init {
        val data = combine(
            prefs.preferences, transactions.observeRecordedDates(), today, assets.observeAssets(),
        ) { saved, recorded, day, assetRows ->
            val streak = streakUi(recorded, saved.earnedBadges, day)
            saveBadges(streak.earned - saved.earnedBadges)
            val apply: (MoreUiState) -> MoreUiState = {
                it.copy(
                    streak = streak,
                    budgetNearAlert = saved.budgetNearAlert,
                    budgetOverAlert = saved.budgetOverAlert,
                    dailyReminder = saved.dailyReminder,
                    themeMode = themeModeOf(saved.themeMode),
                    assets = assetRows.map { row -> row.toUi() },
                    allowedAssets = saved.chatAssetIds,
                )
            }
            apply
        }
        collectInto(data, onError = { show("Data belum bisa dimuat. Coba lagi.") }) { _uiState.update(it) }
    }

    fun onEvent(event: MoreEvent) {
        val accessDraft = _uiState.value.accessDraft
        _uiState.update { it.reduce(event) }
        when (event) {
            is MoreEvent.BudgetNearToggled -> save { prefs.setBudgetNearAlert(event.on) }
            is MoreEvent.BudgetOverToggled -> save { prefs.setBudgetOverAlert(event.on) }
            is MoreEvent.ReminderToggled -> save { prefs.setDailyReminder(event.on) }
            is MoreEvent.ThemeModeSelected -> save { prefs.setThemeMode(event.mode.name) }
            MoreEvent.AccessSaved -> if (accessDraft != null) save { prefs.setChatAssets(accessDraft) }
            MoreEvent.DeleteConfirmed -> deleteAll()
            MoreEvent.LogoutConfirmed -> exclusive { signOut("Belum berhasil keluar. Coba lagi.") }
            else -> Unit
        }
    }

    fun exportFileName(): String = "rupiku-${today.value}.json"

    fun export(uri: Uri) = export { userData.exportTo(uri) }

    /** Terpisah dari [export] ber-Uri agar bisa diuji di JVM. */
    internal fun export(write: suspend () -> Unit) = exclusive {
        if (attempt("Data belum terekspor. Coba lagi.", write)) show("Data berhasil diekspor.")
    }

    private fun deleteAll() = exclusive {
        // Hapus yang sudah mulai tidak boleh berhenti setengah jalan saat layarnya ditutup.
        withContext(NonCancellable) {
            isDataDeleted = true
            if (attempt("Data belum terhapus. Coba lagi.") { userData.deleteAll() }) {
                signOut("Data sudah terhapus, tetapi belum bisa keluar. Coba keluar lagi.")
            } else {
                isDataDeleted = false
            }
        }
    }

    private suspend fun signOut(failureMessage: String) {
        // Pindah ke Login ditangani RupiKuNavHost yang mengamati sesi.
        attempt(failureMessage) { auth.signOut() }
    }

    private fun exclusive(block: suspend () -> Unit) {
        if (action?.isActive == true) return
        action = viewModelScope.launch { block() }
    }

    private fun saveBadges(badges: Set<Int>) {
        if (badges.isEmpty() || isDataDeleted) return
        viewModelScope.launch {
            try {
                badges.forEach { prefs.addEarnedBadge(it) }
            } catch (e: IOException) {
                logFailure(e) // Dicoba lagi saat layar dibuka berikutnya.
            }
        }
    }

    private fun save(write: suspend () -> Unit) {
        viewModelScope.launch { attempt("Pengaturan belum tersimpan. Coba lagi.", write) }
    }

    private suspend fun attempt(failureMessage: String, block: suspend () -> Unit): Boolean = try {
        block()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFailure(e)
        show(failureMessage)
        false
    }

    private fun show(message: String) = _uiState.update { it.copy(message = message) }
}
