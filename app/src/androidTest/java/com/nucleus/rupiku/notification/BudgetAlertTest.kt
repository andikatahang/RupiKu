package com.nucleus.rupiku.notification

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.BudgetInput
import com.nucleus.rupiku.data.repository.RoomAssetRepository
import com.nucleus.rupiku.data.repository.RoomBudgetRepository
import com.nucleus.rupiku.data.repository.RoomTransactionRepository
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class BudgetAlertTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefsFile = File(context.cacheDir, "alert_${UUID.randomUUID()}.preferences_pb")
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val today = LocalDate.of(2026, 12, 14)
    private val zone = ZoneId.of("Asia/Jakarta")
    private val clock = Clock.fixed(today.atTime(12, 0).atZone(zone).toInstant(), zone)
    private val sent = mutableListOf<String>()
    private var allowed = true

    private lateinit var db: RupiKuDatabase
    private lateinit var prefs: UserPreferencesRepository
    private lateinit var transactions: RoomTransactionRepository
    private lateinit var check: BudgetAlertCheck
    private var bca = 0L
    private var budget = 0L

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, RupiKuDatabase::class.java).build()
        prefs = UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = scope) { prefsFile })
        val ledger = BalanceLedger(db)
        val assets = RoomAssetRepository(db, ledger)
        val budgets = RoomBudgetRepository(db, assets)
        transactions = RoomTransactionRepository(db, ledger, clock)
        bca = assets.addAsset("BCA", "BCA", AssetEntity.SOURCE_BANK, 5_000_000)
        budget = budgets.add(
            BudgetInput(
                name = "Makan",
                category = "makanan",
                source = null,
                limitType = LimitType.RUPIAH,
                limitValue = BigDecimal(200_000),
                period = BudgetPeriodType.MONTHLY,
                repeat = true,
                dailyMode = false,
            ),
            today,
        )
        check = BudgetAlertCheck(db, budgets, prefs, clock) { _, _, title, text ->
            if (allowed) sent += "$title|$text"
            allowed
        }
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        prefsFile.delete()
    }

    private suspend fun save(amount: Long, category: String = "makanan") {
        transactions.add(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = amount,
                date = today,
                recordedAt = 0,
                note = "",
                category = category,
                assetId = bca,
                budgetId = budget.takeIf { category == "makanan" },
            ),
        )
    }

    private suspend fun spend(amount: Long, category: String = "makanan") {
        save(amount, category)
        check.run(category)
    }

    @Test
    fun setiapLevelDikirimSekaliPerPeriode() = runBlocking {
        spend(100_000)
        assertEquals(emptyList<String>(), sent)

        spend(70_000)
        spend(10_000)
        assertEquals(listOf("Bajet Makan hampir habis|Terpakai 85%, sisa Rp30.000."), sent)

        spend(40_000)
        spend(10_000)
        assertEquals("Bajet Makan terlampaui|Terpakai 110%, lebih Rp20.000.", sent.last())
        assertEquals(2, sent.size)
    }

    @Test
    fun kategoriLainTidakMemicu() = runBlocking {
        spend(190_000, category = "belanja")
        assertEquals(emptyList<String>(), sent)
    }

    @Test
    fun toggleMatiTidakMengirimDanBisaMenyusul() = runBlocking {
        prefs.setBudgetNearAlert(false)
        spend(170_000)
        assertEquals(emptyList<String>(), sent)

        prefs.setBudgetNearAlert(true)
        spend(1_000)
        assertEquals(1, sent.size)
    }

    @Test
    fun izinDitolakTidakDianggapTerkirim() = runBlocking {
        allowed = false
        spend(170_000)
        allowed = true
        spend(1_000)
        assertEquals(1, sent.size)
    }

    @Test
    fun workerMemeriksaKategoriDariInput() = runBlocking {
        save(170_000)
        val worker = TestListenableWorkerBuilder<BudgetAlertWorker>(context)
            .setInputData(workDataOf(BudgetAlertWorker.CATEGORY to "makanan"))
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker = BudgetAlertWorker(appContext, workerParameters, check)
            })
            .build()

        assertEquals(ListenableWorker.Result.success(), worker.doWork())
        assertEquals(1, sent.size)
    }
}
