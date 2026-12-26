package com.nucleus.rupiku

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.nucleus.rupiku.ai.GeminiFinanceAssistant
import com.nucleus.rupiku.ai.GeminiTransactionParser
import com.nucleus.rupiku.ai.OfflineTransactionParser
import com.nucleus.rupiku.ai.SmartTransactionParser
import com.nucleus.rupiku.ai.TransactionDraftParser
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.network.observeOnline
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.prefs.saveStreakBadges
import com.nucleus.rupiku.data.receipt.FileReceiptStore
import com.nucleus.rupiku.data.receipt.ReceiptStore
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.AuthRepository
import com.nucleus.rupiku.data.repository.BudgetRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.ChatRepository
import com.nucleus.rupiku.data.repository.FirebaseAuthRepository
import com.nucleus.rupiku.data.repository.LocalUserDataRepository
import com.nucleus.rupiku.data.repository.RoomAssetRepository
import com.nucleus.rupiku.data.repository.RoomBudgetRepository
import com.nucleus.rupiku.data.repository.RoomChatRepository
import com.nucleus.rupiku.data.repository.RoomSubscriptionRepository
import com.nucleus.rupiku.data.repository.RoomTransactionRepository
import com.nucleus.rupiku.data.repository.SubscriptionRepository
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.data.repository.UserDataRepository
import com.nucleus.rupiku.domain.DeviceClock
import com.nucleus.rupiku.notification.BudgetAlertCheck
import com.nucleus.rupiku.notification.DailyReminderCheck
import com.nucleus.rupiku.notification.Notifier
import com.nucleus.rupiku.notification.SystemNotifier
import com.nucleus.rupiku.notification.WorkScheduler
import com.nucleus.rupiku.ui.common.logFailure
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val Context.rupikuDataStore: DataStore<Preferences> by preferencesDataStore(name = "rupiku_prefs")

/**
 * Container DI manual untuk dependensi tingkat aplikasi: database, preferensi, repository, login, dan AI.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Untuk pekerjaan yang harus selesai walau layarnya sudah ditutup, mis. menghapus foto struk. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: RupiKuDatabase by lazy {
        RupiKuDatabase.build(appContext)
    }

    val userPreferences: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext.rupikuDataStore)
    }

    private val ledger by lazy { BalanceLedger(database) }
    private val clock = DeviceClock()

    val assets: AssetRepository by lazy { RoomAssetRepository(database, ledger, ::cleanUpAfterAsset) }
    val scheduler: WorkScheduler by lazy { WorkScheduler(appContext) }
    private val notifier: Notifier by lazy { SystemNotifier(appContext) }

    val transactions: TransactionRepository by lazy {
        RoomTransactionRepository(database, ledger, clock, onExpenseSaved = scheduler::checkBudget)
    }
    val budgetAlertCheck: BudgetAlertCheck by lazy {
        BudgetAlertCheck(database, budgets, userPreferences, clock, notifier = notifier)
    }
    val dailyReminderCheck: DailyReminderCheck by lazy {
        DailyReminderCheck(transactions.observeRecordedDates(), userPreferences, clock, notifier = notifier)
    }
    val budgets: BudgetRepository by lazy { RoomBudgetRepository(database, assets) }
    val subscriptions: SubscriptionRepository by lazy { RoomSubscriptionRepository(database, transactions) }
    val categories: CategoryRepository by lazy { CategoryRepository(database.customCategoryDao(), userPreferences, clock) }
    val auth: AuthRepository by lazy { FirebaseAuthRepository(appContext) }

    val online: Flow<Boolean> by lazy { observeOnline(appContext) }

    val receipts: ReceiptStore by lazy { FileReceiptStore(appContext) }
    val userData: UserDataRepository by lazy {
        LocalUserDataRepository(appContext, database, userPreferences, receipts, scheduler::cancelAll)
    }

    /** Asetnya sudah terhapus: kegagalan di sini hanya menyisakan file atau id yang tidak terpakai. */
    private fun cleanUpAfterAsset(assetId: Long, photos: List<String>) {
        appScope.launch {
            try {
                userPreferences.removeChatAsset(assetId)
            } catch (e: IOException) {
                logFailure(e)
            }
            photos.forEach {
                try {
                    receipts.delete(it)
                } catch (e: IOException) {
                    logFailure(e)
                }
            }
        }
    }

    val chat: ChatRepository by lazy {
        RoomChatRepository(database, assets, budgets, subscriptions, userPreferences, GeminiFinanceAssistant(), clock)
    }

    val transactionParser: TransactionDraftParser by lazy {
        SmartTransactionParser(GeminiTransactionParser(), OfflineTransactionParser(), userPreferences)
    }

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    private var badgeJob: Job? = null

    /** Berjalan selama proses hidup; jika gagal, dimulai lagi saat aplikasi dibuka berikutnya. */
    private fun keepBadges() {
        if (badgeJob?.isActive == true) return
        badgeJob = appScope.launch {
            try {
                saveStreakBadges(transactions.observeRecordedDates(), userPreferences, clock)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logFailure(e)
            }
        }
    }

    // shortcut: tanggal baru berganti saat aplikasi dibuka lagi, bukan tepat tengah malam.
    suspend fun onAppResumed() {
        scheduler.scheduleReminder()
        keepBadges()
        val now = LocalDate.now()
        _today.value = now
        try {
            budgets.refreshPeriods(now)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFailure(e)
        }
    }
}
