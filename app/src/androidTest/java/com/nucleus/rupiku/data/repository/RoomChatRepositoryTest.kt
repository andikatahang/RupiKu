package com.nucleus.rupiku.data.repository

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.ai.ChatTurn
import com.nucleus.rupiku.ai.FinanceAdvice
import com.nucleus.rupiku.ai.FinanceAssistant
import com.nucleus.rupiku.ai.FinanceSummary
import com.nucleus.rupiku.ai.PurchaseDecision
import com.nucleus.rupiku.ai.PurchaseSimulation
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomChatRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefsFile = File(context.cacheDir, "chat_${UUID.randomUUID()}.preferences_pb")
    private val assistant = FakeAssistant()
    private lateinit var db: RupiKuDatabase
    private lateinit var prefs: UserPreferencesRepository
    private lateinit var subscriptions: SubscriptionRepository
    private lateinit var repo: ChatRepository
    private var bca = 0L
    private var utama = 0L
    private var gopay = 0L

    @Before
    fun setUp() = runTest {
        db = Room.inMemoryDatabaseBuilder(context, RupiKuDatabase::class.java).build()
        prefs = UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = scope) { prefsFile })
        val ledger = BalanceLedger(db)
        val assets = RoomAssetRepository(db, ledger)
        subscriptions = RoomSubscriptionRepository(db, RoomTransactionRepository(db, ledger))
        repo = RoomChatRepository(
            db = db,
            assets = assets,
            budgets = RoomBudgetRepository(db, assets),
            subscriptions = subscriptions,
            prefs = prefs,
            assistant = assistant,
            clock = Clock.fixed(Instant.ofEpochMilli(1234L), ZoneOffset.UTC),
        )
        bca = db.assetDao().insert(
            AssetEntity(name = "BCA", provider = "BCA", source = AssetEntity.SOURCE_BANK, balance = 1_975_000L),
        )
        utama = db.pocketDao().insert(PocketEntity(assetId = bca, name = "Utama", balance = 1_000_000L))
        gopay = db.assetDao().insert(
            AssetEntity(name = "GoPay", provider = "GoPay", source = AssetEntity.SOURCE_EWALLET, balance = 100_000L),
        )
        prefs.setChatAssets(setOf(bca, gopay), changedAt = 0)
        bill(10_000L, FundSource(bca, utama))
        bill(20_000L, FundSource(bca, null))
        bill(5_000L, FundSource(gopay, null))
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        prefsFile.delete()
    }

    @Test
    fun answerStoresRawQuestionAndRowsThenCountsQuota() = runTest {
        budget("Gaya", limit = 430_000L, used = 265_500L)

        assertEquals(ChatResult.ANSWERED, repo.ask("Beli sepatu 100rb", TODAY))

        val (question, reply) = repo.observeMessages().first()
        assertEquals(ChatMessageEntity.ROLE_USER, question.role)
        assertEquals("Beli sepatu 100rb", question.text)
        assertEquals(1234L, question.createdAt)
        assertEquals(ChatMessageEntity.ROLE_ASSISTANT, reply.role)
        val answer = ChatAnswer.fromJson(reply.text)
        assertEquals(
            listOf(
                SimulationRow("Semua aset", "Rp2.075.000 → Rp1.975.000"),
                SimulationRow("Tagihan belum dibayar", "Rp35.000"),
                SimulationRow("Bajet Gaya", "terpakai 85%"),
            ),
            answer.simulation,
        )
        assertEquals(FakeAssistant.ADVICE, answer.advice)
        assertFalse(answer.isOffline)
        assertEquals(1, quota())
        // Bajet Desember: 22..31 = 10 hari.
        assertEquals(16_450L, assistant.simulation!!.budgets.single().dailyBefore)
    }

    @Test
    fun overLimitBudgetRowAndFinishedBudgetIgnored() = runTest {
        budget("Gaya", limit = 400_000L, used = 350_000L)
        budget("Lama", limit = 10_000L, used = 0L, finished = true)

        repo.ask("Beli sepatu 100rb", TODAY)

        assertEquals(
            listOf(SimulationRow("Bajet Gaya", "melebihi batas Rp50.000")),
            lastAnswer().simulation.filter { it.label.startsWith("Bajet") },
        )
    }

    @Test
    fun namedAssetUsesWholeBalanceAndAllItsBills() = runTest {
        budget("Gaya", limit = 430_000L, used = 0L, source = FundSource(gopay, null))

        repo.ask("Beli sepatu 100rb pakai BCA", TODAY)

        assertSource("BCA", "Rp1.975.000 → Rp1.875.000", "Rp30.000")
    }

    @Test
    fun namedPocketUsesPocketBalanceAndBills() = runTest {
        repo.ask("Beli sepatu 100rb pakai BCA Utama", TODAY)

        assertSource("BCA · Utama", "Rp1.000.000 → Rp900.000", "Rp10.000")
    }

    @Test
    fun budgetSourceDoesNotNarrowTheAllowedAssets() = runTest {
        budget("Gaya", limit = 430_000L, used = 0L, source = FundSource(bca, utama))

        repo.ask("Beli sepatu 100rb", TODAY)

        assertSource("Semua aset", "Rp2.075.000 → Rp1.975.000", "Rp35.000")
    }

    @Test
    fun allowedAssetCountsAllItsPocketsAndUnallocatedBalance() = runTest {
        prefs.setChatAssets(setOf(bca), changedAt = 0)

        repo.ask("Beli sepatu 100rb", TODAY)

        assertSource("Aset yang diizinkan", "Rp1.975.000 → Rp1.875.000", "Rp30.000")
    }

    @Test
    fun noBillsMeansNoBillRow() = runTest {
        db.clearAllTables()
        val dompet = db.assetDao().insert(
            AssetEntity(name = "Dompet", provider = "Tunai", source = AssetEntity.SOURCE_CASH, balance = 50_000L),
        )
        prefs.setChatAssets(setOf(dompet), changedAt = 0)

        repo.ask("Beli sepatu 100rb", TODAY)

        assertEquals(listOf(SimulationRow("Semua aset", "Rp50.000 → −Rp50.000")), lastAnswer().simulation)
    }

    @Test
    fun missingPriceAsksBackThenCombinesWithoutLeakingNames() = runTest {
        assertEquals(ChatResult.NEEDS_PRICE, repo.ask("Mau beli sepatu pakai BCA Utama", TODAY))
        val reply = lastAnswer()
        assertTrue(reply.text.isNotBlank())
        assertNull(reply.advice)
        assertEquals(0, quota())
        assertNull(assistant.question)

        assertEquals(ChatResult.ANSWERED, repo.ask("800rb", TODAY))

        assertEquals("Mau beli sepatu pakai sumber dana sumber dana 800rb", assistant.question)
        assertEquals("800rb", db.chatMessageDao().getAll().takeLast(2).first().text)
        assertSource("BCA · Utama", "Rp1.000.000 → Rp200.000", "Rp10.000")
        assertEquals(1, quota())
    }

    @Test
    fun followUpWithOwnPriceAndCategoryIsNewQuestion() = runTest {
        repo.ask("Mau beli sepatu", TODAY)

        repo.ask("Kalau kopi 20rb?", TODAY)

        assertEquals("Kalau kopi 20rb?", assistant.question)
    }

    @Test
    fun answeredQuestionIsNotCombinedAgain() = runTest {
        repo.ask("Mau beli sepatu", TODAY)
        repo.ask("800rb", TODAY)

        repo.ask("50rb", TODAY)

        assertEquals("50rb", assistant.freeQuestion)
    }

    @Test
    fun twentyFirstQuestionIsRejected() = runTest {
        repeat(19) { prefs.incrementChatQuota(TODAY) }

        assertEquals(ChatResult.ANSWERED, repo.ask("Beli sepatu 100rb", TODAY))
        assertEquals(ChatResult.QUOTA_EXHAUSTED, repo.ask("Beli tas 100rb", TODAY))
        assertEquals(ChatResult.QUOTA_EXHAUSTED, repo.ask("Beli tas", TODAY))

        assertEquals(2, db.chatMessageDao().getAll().size)
        assertEquals(20, quota())
    }

    @Test
    fun blankQuestionIsRejected() = runTest {
        val error = runCatching { repo.ask("  ", TODAY) }.exceptionOrNull()

        assertTrue("$error", error is IllegalArgumentException)
        assertTrue(db.chatMessageDao().getAll().isEmpty())
    }

    @Test
    fun assistantFailureStoresNothing() = runTest {
        assistant.behavior = { error("jaringan") }

        assertTrue(runCatching { repo.ask("Beli sepatu 100rb", TODAY) }.isFailure)
        assertTrue(runCatching { repo.ask("Hi?", TODAY) }.isFailure)

        assertTrue(db.chatMessageDao().getAll().isEmpty())
        assertEquals(0, quota())
    }

    @Test
    fun timeoutIsOrdinaryFailure() = runTest {
        assistant.behavior = { delay(20_001) }

        val error = runCatching { repo.ask("Hi?", TODAY) }.exceptionOrNull()

        assertTrue("$error", error is IOException)
        assertTrue(db.chatMessageDao().getAll().isEmpty())
        assertEquals(0, quota())
    }

    @Test
    fun freeQuestionIsMaskedAndAnswerShowsRealNames() = runTest {
        assertEquals(ChatResult.ANSWERED, repo.ask("Saldo BCA Utama berapa?", TODAY))

        assertEquals("Saldo ASET1 ASET1KANTONG1 berapa?", assistant.freeQuestion)
        assertEquals(listOf("ASET1", "ASET2"), assistant.summary!!.assets.map { it.name })
        assertEquals("Isi BCA aman.", lastAnswer().text)
        assertNull(lastAnswer().advice)
        assertEquals(1, quota())

        repo.ask("Hi?", TODAY)
        assertEquals(
            listOf(ChatTurn(true, "Saldo ASET1 ASET1KANTONG1 berapa?"), ChatTurn(false, "Isi ASET1 aman.")),
            assistant.history,
        )
    }

    @Test
    fun priceQuestionDoesNotTrapOtherQuestions() = runTest {
        assertEquals(ChatResult.NEEDS_PRICE, repo.ask("aku pengen beli sepatu", TODAY))

        assertEquals(ChatResult.ANSWERED, repo.ask("kamu siapa", TODAY))

        assertEquals("kamu siapa", assistant.freeQuestion)
    }

    @Test
    fun closedAssetIsNeverSent() = runTest {
        repo.ask("Saldo BCA berapa?", TODAY)
        prefs.setChatAssets(setOf(gopay), changedAt = 1234L)

        repo.ask("Saldo BCA berapa?", TODAY)

        assertEquals("Saldo aset tanpa izin berapa?", assistant.freeQuestion)
        assertTrue(lastAnswer().needsAccess)
        assertEquals(listOf(100_000L), assistant.summary!!.assets.map { it.balance })
        assertEquals(1, assistant.summary!!.closedAssets)
        assertEquals(listOf(5_000L), assistant.summary!!.unpaidBills.map { it.amount })
        assertTrue(assistant.history.isEmpty())
    }

    @Test
    fun purchaseUsesOnlyAllowedAssets() = runTest {
        prefs.setChatAssets(setOf(gopay), changedAt = 0)

        repo.ask("Beli sepatu 10rb", TODAY)
        assertSource("Aset yang diizinkan", "Rp100.000 → Rp90.000", "Rp5.000")

        assertFalse(lastAnswer().needsAccess)

        assertEquals(ChatResult.NEEDS_ACCESS, repo.ask("Beli sepatu 10rb pakai BCA", TODAY))
        assertTrue(lastAnswer().needsAccess)
        prefs.setChatAssets(emptySet(), changedAt = 0)
        assertEquals(ChatResult.NEEDS_ACCESS, repo.ask("Beli sepatu 10rb", TODAY))
        assertEquals(1, quota())
    }

    @Test
    fun budgetFromClosedAssetIsNotCounted() = runTest {
        budget("Gaya", limit = 430_000L, used = 265_500L)
        prefs.setChatAssets(setOf(bca), changedAt = 0)

        repo.ask("Beli sepatu 100rb", TODAY)

        assertTrue(assistant.simulation!!.budgets.isEmpty())
        assertEquals(SimulationRow("1 bajet memakai aset tanpa izin", "tidak dihitung"), lastAnswer().simulation.last())
    }

    @Test
    fun cancellationFromAssistantIsRethrownAndNothingStored() = runTest {
        assistant.behavior = { throw CancellationException("batal") }

        val error = runCatching { repo.ask("Beli sepatu 100rb", TODAY) }.exceptionOrNull()

        assertTrue("$error", error is CancellationException)
        assertTrue(db.chatMessageDao().getAll().isEmpty())
        assertEquals(0, quota())
    }

    @Test
    fun cancellingCallerStoresNothing() = runTest {
        val started = CompletableDeferred<Unit>()
        assistant.behavior = {
            started.complete(Unit)
            awaitCancellation()
        }

        val job = launch { repo.ask("Beli sepatu 100rb", TODAY) }
        started.await()
        job.cancelAndJoin()

        assertTrue(db.chatMessageDao().getAll().isEmpty())
        assertEquals(0, quota())
    }

    @Test
    fun answerSurvivesJsonRoundTrip() {
        val full = ChatAnswer(
            simulation = listOf(SimulationRow("BCA · Utama", "Rp1 → Rp0")),
            advice = FinanceAdvice(PurchaseDecision.RISKY, listOf("a \"b\""), emptyList()),
            isOffline = true,
        )
        val question = ChatAnswer(text = "Harganya berapa?")

        assertEquals(full, ChatAnswer.fromJson(full.toJson()))
        assertEquals(question, ChatAnswer.fromJson(question.toJson()))
    }

    private suspend fun bill(amount: Long, source: FundSource) {
        subscriptions.add("Tagihan", amount, BillingPeriod.MONTHLY, TODAY, "langganan", source)
    }

    private suspend fun budget(
        name: String,
        limit: Long,
        used: Long,
        source: FundSource? = null,
        finished: Boolean = false,
    ) {
        val id = db.budgetDao().insert(
            BudgetEntity(
                name = name,
                category = "belanja",
                sourceAssetId = source?.assetId,
                sourcePocketId = source?.pocketId,
                limitType = LimitType.RUPIAH,
                limitValue = BigDecimal(limit),
                limitAmount = limit,
                period = BudgetPeriodType.MONTHLY,
                repeat = true,
                dailyMode = false,
                finished = finished,
                startDate = TODAY.withDayOfMonth(1),
                endDate = TODAY.withDayOfMonth(31),
            ),
        )
        if (used > 0) {
            db.transactionDao().insert(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = used,
                    date = TODAY,
                    recordedAt = 0,
                    note = "",
                    category = "belanja",
                    assetId = gopay,
                    pocketId = null,
                    budgetId = id,
                ),
            )
        }
    }

    private suspend fun quota() = prefs.getChatQuotaCount(TODAY)

    private suspend fun lastAnswer() = ChatAnswer.fromJson(db.chatMessageDao().getAll().last().text)

    private suspend fun assertSource(label: String, value: String, bills: String) {
        assertEquals(
            listOf(SimulationRow(label, value), SimulationRow("Tagihan belum dibayar", bills)),
            lastAnswer().simulation.filterNot { it.label.startsWith("Bajet") },
        )
    }

    private class FakeAssistant : FinanceAssistant {
        var question: String? = null
        var simulation: PurchaseSimulation? = null
        var behavior: suspend () -> Unit = {}

        override suspend fun advise(question: String, simulation: PurchaseSimulation): FinanceAdvice {
            this.question = question
            this.simulation = simulation
            behavior()
            return ADVICE
        }

        var freeQuestion: String? = null
        var summary: FinanceSummary? = null
        var history: List<ChatTurn> = emptyList()

        override suspend fun answer(question: String, summary: FinanceSummary, history: List<ChatTurn>): String {
            freeQuestion = question
            this.summary = summary
            this.history = history
            behavior()
            return "Isi ASET1 aman."
        }

        companion object {
            val ADVICE = FinanceAdvice(PurchaseDecision.SAFE, listOf("aman"), emptyList())
        }
    }

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 12, 22)
    }
}
