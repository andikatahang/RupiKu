package com.nucleus.rupiku.data.repository

import androidx.room.withTransaction
import com.nucleus.rupiku.ai.ChatTurn
import com.nucleus.rupiku.ai.FinanceAssistant
import com.nucleus.rupiku.ai.GEMINI_TIMEOUT_MS
import com.nucleus.rupiku.ai.NameMask
import com.nucleus.rupiku.ai.NamedSource
import com.nucleus.rupiku.ai.PurchaseContext
import com.nucleus.rupiku.ai.PurchaseParser
import com.nucleus.rupiku.ai.PurchaseQuery
import com.nucleus.rupiku.ai.PurchaseSimulation
import com.nucleus.rupiku.ai.PurchaseSimulator
import com.nucleus.rupiku.ai.SourceMatcher
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.time.Clock
import java.time.LocalDate

private const val PRICE_QUESTION =
    "Harganya berapa? Tulis nominalnya, misalnya 800rb, biar bisa aku hitung."
private const val ACCESS_NEEDED =
    "Aku belum boleh membaca aset itu. Izinkan dulu, lalu tanya lagi."

/** Tiga tanya jawab terakhir, cukup untuk pertanyaan lanjutan. */
private const val HISTORY_LIMIT = 6

class RoomChatRepository(
    private val db: RupiKuDatabase,
    private val assets: AssetRepository,
    private val budgets: BudgetRepository,
    private val subscriptions: SubscriptionRepository,
    private val prefs: UserPreferencesRepository,
    private val assistant: FinanceAssistant,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ChatRepository {
    private val dao = db.chatMessageDao()

    override fun observeMessages() = dao.observeAll()

    override suspend fun ask(question: String, today: LocalDate): ChatResult {
        require(question.isNotBlank()) { "Pertanyaan kosong" }
        if (prefs.getChatQuotaCount(today) >= CHAT_QUOTA_LIMIT) return ChatResult.QUOTA_EXHAUSTED

        val history = dao.getAll()
        val query = purchaseText(question, history)
        return if (query == null) answer(question, history, today) else advise(question, query, today)
    }

    private suspend fun answer(question: String, history: List<ChatMessageEntity>, today: LocalDate): ChatResult {
        val assetList = assets.observeAssets().first()
        val saved = prefs.preferences.first()
        val allowed = saved.chatAssetIds.orEmpty()
        val custom = db.customCategoryDao().getAll()
            .map { Category.custom(it.id, it.name, Category.fromKey(it.iconKey) ?: Category.LAINNYA, it.type) }
        val mask = NameMask(assetList, allowed, custom)
        val active = activeBudgets()
        val summary = buildFinanceSummary(
            today = today,
            assets = assetList,
            allowed = allowed,
            transactions = transactionsFor(active, today),
            activeBudgets = active,
            unpaidBills = subscriptions.observeUnpaid(today).first(),
            mask = mask,
        )
        val turns = history.filter { it.createdAt > saved.chatAssetsChangedAt }.takeLast(HISTORY_LIMIT)
            .map { ChatTurn(it.role == ChatMessageEntity.ROLE_USER, mask.mask(it.plainText())) }
        val reply = askGemini { assistant.answer(mask.mask(question), summary, turns) }
        val chatAnswer = ChatAnswer(text = mask.unmask(reply), needsAccess = mask.mentionsClosed(question))
        return saveAnswer(question, chatAnswer, today)
    }

    /** [text]: pertanyaan yang sudah digabung dengan harga susulannya. */
    private suspend fun advise(question: String, text: String, today: LocalDate): ChatResult {
        val query = PurchaseParser.parse(text)
        if (query == null) {
            save(question, ChatAnswer(text = PRICE_QUESTION))
            return ChatResult.NEEDS_PRICE
        }
        val allowed = prefs.preferences.first().chatAssetIds.orEmpty()
        val assetList = assets.observeAssets().first()
        val sources = namedSources(assetList)
        val named = SourceMatcher.find(text, sources)
        if (assetList.none { it.asset.id in allowed } || (named != null && named.source.assetId !in allowed)) {
            save(question, ChatAnswer(text = ACCESS_NEEDED, needsAccess = true))
            return ChatResult.NEEDS_ACCESS
        }

        val data = purchaseData(named, query, assetList, allowed, today)
        val simulation = PurchaseSimulator.simulate(query.price, data.context)
        val advice = askGemini { assistant.advise(SourceMatcher.redact(text, sources), simulation) }
        return saveAnswer(question, ChatAnswer(simulation = simulationRows(data, simulation), advice = advice), today)
    }

    /** Batas waktu diubah jadi kegagalan biasa: TimeoutCancellationException akan dikira pembatalan oleh pemanggil. */
    private suspend fun <T> askGemini(block: suspend () -> T): T = try {
        withTimeout(GEMINI_TIMEOUT_MS) { block() }
    } catch (e: TimeoutCancellationException) {
        throw IOException("Gemini melewati batas waktu", e)
    }

    private suspend fun saveAnswer(question: String, answer: ChatAnswer, today: LocalDate): ChatResult {
        save(question, answer)
        prefs.incrementChatQuota(today)
        return ChatResult.ANSWERED
    }

    /** Null jika bukan rencana membeli. Harga yang menyusul digabung dengan pertanyaan yang menunggunya. */
    private fun purchaseText(question: String, history: List<ChatMessageEntity>): String? {
        val price = PurchaseParser.parse(question)
        val waiting = history.takeLast(2).takeIf { it.size == 2 && it[1].isPriceQuestion() }?.first()?.text
        return when {
            waiting != null && price != null -> if (price.category == null) "$waiting $question" else question
            PurchaseParser.isPurchase(question) -> question
            else -> null
        }
    }

    private fun ChatMessageEntity.isPriceQuestion(): Boolean =
        role == ChatMessageEntity.ROLE_ASSISTANT && ChatAnswer.fromJson(text).text == PRICE_QUESTION

    private fun ChatMessageEntity.plainText(): String {
        if (role == ChatMessageEntity.ROLE_USER) return text
        val answer = ChatAnswer.fromJson(text)
        val advice = answer.advice ?: return answer.text
        return (listOf(advice.decision.label + ".") + advice.reasons + advice.alternatives).joinToString(" ")
    }

    private suspend fun activeBudgets() = budgets.observeBudgets().first().filter { !it.budget.finished }

    private suspend fun transactionsFor(active: List<BudgetWithUsage>, today: LocalDate): List<TransactionEntity> {
        val start = (active.map { it.budget.startDate } + today.minusMonths(1).withDayOfMonth(1)).min()
        val end = (active.map { it.budget.endDate } + today.withDayOfMonth(today.lengthOfMonth())).max()
        return db.transactionDao().observeByMonth(start, end).first()
    }

    private fun namedSources(assetList: List<AssetWithPockets>): List<NamedSource> = assetList.flatMap { item ->
        val asset = item.asset
        listOf(NamedSource(FundSource(asset.id, null), asset.name, null)) +
            item.pockets.map { NamedSource(FundSource(asset.id, it.id), asset.name, it.name) }
    }

    private data class PurchaseData(
        val context: PurchaseContext,
        val sourceLabel: String,
        val budgets: List<BudgetWithUsage>,
        val closedBudgets: Int,
    )

    /** Sumber: disebut di pertanyaan, lalu sumber bajet kategori, lalu semua aset yang diizinkan. */
    private suspend fun purchaseData(
        named: NamedSource?,
        query: PurchaseQuery,
        assetList: List<AssetWithPockets>,
        allowed: Set<Long>,
        today: LocalDate,
    ): PurchaseData {
        val open = assetList.filter { it.asset.id in allowed }
        val source = named?.source
            ?: query.category?.let { budgets.sourceForCategory(it.key) }?.takeIf { it.assetId in allowed }
        // Nama aset saja berarti seluruh aset; sumber bajet tanpa kantong berarti Tak dialokasikan.
        val wholeAsset = named != null && named.pocketName == null
        val unpaid = subscriptions.observeUnpaid(today).first().filter {
            if (source == null) {
                it.assetId in allowed
            } else {
                it.assetId == source.assetId && (wholeAsset || it.pocketId == source.pocketId)
            }
        }
        val item = source?.let { wanted -> open.first { it.asset.id == wanted.assetId } }
        val balance = when {
            source == null -> open.sumOf { it.asset.balance }
            wholeAsset -> item!!.asset.balance
            else -> assets.balanceOf(source)
        }
        val label = when {
            item == null -> if (open.size == assetList.size) "Semua aset" else "Aset yang diizinkan"
            wholeAsset -> item.asset.name
            else -> {
                val pocket = item.pockets.firstOrNull { it.id == source.pocketId }?.name
                "${item.asset.name} · ${pocket ?: "Tak dialokasikan"}"
            }
        }
        val active = activeBudgets().filter { it.budget.category == query.category?.key }
        val readable = active.readable(allowed, transactionsFor(active, today))
        val context = PurchaseContext(balance, unpaid.sumOf { it.amount }, readable.map { it.snapshot(today) })
        return PurchaseData(context, label, readable, active.size - readable.size)
    }

    /** Baris ini hanya disimpan di HP, jadi boleh memuat nama. */
    private fun simulationRows(data: PurchaseData, simulation: PurchaseSimulation): List<SimulationRow> = buildList {
        with(simulation) {
            add(SimulationRow(data.sourceLabel, "${balanceBefore.toRupiah()} → ${balanceAfter.toRupiah()}"))
            if (unpaidBills > 0) add(SimulationRow("Tagihan belum dibayar", unpaidBills.toRupiah()))
        }
        data.budgets.zip(simulation.budgets).forEach { (item, impact) ->
            val value = if (impact.remainingAfter < 0) {
                "melebihi batas ${(-impact.remainingAfter).toRupiah()}"
            } else {
                "terpakai ${formatPercent(impact.percentAfter)}"
            }
            add(SimulationRow("Bajet ${item.budget.name}", value))
        }
        if (data.closedBudgets > 0) add(SimulationRow("${data.closedBudgets} bajet memakai aset tanpa izin", "tidak dihitung"))
    }

    /** Disimpan bersamaan setelah jawaban ada, supaya pembatalan tidak meninggalkan pertanyaan yatim. */
    private suspend fun save(question: String, answer: ChatAnswer) = db.withTransaction {
        val now = clock.millis()
        dao.insert(ChatMessageEntity(role = ChatMessageEntity.ROLE_USER, text = question, createdAt = now))
        dao.insert(ChatMessageEntity(role = ChatMessageEntity.ROLE_ASSISTANT, text = answer.toJson(), createdAt = now))
    }
}
