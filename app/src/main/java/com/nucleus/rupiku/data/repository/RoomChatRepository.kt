package com.nucleus.rupiku.data.repository

import android.util.Log
import androidx.room.withTransaction
import com.nucleus.rupiku.ai.BudgetSnapshot
import com.nucleus.rupiku.ai.FinanceAssistant
import com.nucleus.rupiku.ai.GEMINI_TIMEOUT_MS
import com.nucleus.rupiku.ai.NamedSource
import com.nucleus.rupiku.ai.OfflineFinanceAssistant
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
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import java.time.Clock
import java.time.LocalDate

private const val TAG = "ChatRepository"
private const val PRICE_QUESTION =
    "Harganya berapa? Tulis nominalnya, misalnya 800rb, biar bisa aku hitung."

class RoomChatRepository(
    private val db: RupiKuDatabase,
    private val assets: AssetRepository,
    private val budgets: BudgetRepository,
    private val subscriptions: SubscriptionRepository,
    private val prefs: UserPreferencesRepository,
    private val assistant: FinanceAssistant,
    private val offline: FinanceAssistant = OfflineFinanceAssistant(),
    private val clock: Clock = Clock.systemDefaultZone(),
) : ChatRepository {
    private val dao = db.chatMessageDao()

    override fun observeMessages() = dao.observeAll()

    override suspend fun ask(question: String, today: LocalDate): ChatResult {
        require(question.isNotBlank()) { "Pertanyaan kosong" }
        if (prefs.getChatQuotaCount(today) >= CHAT_QUOTA_LIMIT) return ChatResult.QUOTA_EXHAUSTED

        val text = withPendingQuestions(question)
        val query = PurchaseParser.parse(text)
        if (query == null) {
            save(question, ChatAnswer(text = PRICE_QUESTION))
            return ChatResult.NEEDS_PRICE
        }

        val assetList = assets.observeAssets().first()
        val sources = namedSources(assetList)
        val (context, sourceLabel, usedBudgets) = purchaseContext(text, query, assetList, sources, today)
        val simulation = PurchaseSimulator.simulate(query.price, context)
        val safeQuestion = SourceMatcher.redact(text, sources)

        val (advice, isOffline) = try {
            withTimeout(GEMINI_TIMEOUT_MS) { assistant.advise(safeQuestion, simulation) } to false
        } catch (e: TimeoutCancellationException) {
            offline.advise(safeQuestion, simulation) to true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Hanya jenisnya: pesan exception bisa memuat isi pertanyaan.
            Log.w(TAG, "Gemini gagal (${e.javaClass.simpleName}), memakai jawaban offline")
            offline.advise(safeQuestion, simulation) to true
        }

        val rows = simulationRows(sourceLabel, simulation, usedBudgets)
        save(question, ChatAnswer(simulation = rows, advice = advice, isOffline = isOffline))
        prefs.incrementChatQuota(today)
        return ChatResult.ANSWERED
    }

    /** Menggabungkan pertanyaan yang belum terjawab karena harganya belum disebut. */
    private suspend fun withPendingQuestions(question: String): String {
        // Punya harga dan kategori sendiri berarti pertanyaan baru.
        if (PurchaseParser.parse(question)?.category != null) return question
        val history = dao.getAll()
        var index = history.lastIndex
        var text = question
        while (index > 0 && history[index].isPriceQuestion()) {
            text = "${history[index - 1].text} $text"
            index -= 2
        }
        return text
    }

    private fun ChatMessageEntity.isPriceQuestion(): Boolean {
        if (role != ChatMessageEntity.ROLE_ASSISTANT) return false
        val answer = ChatAnswer.fromJson(this.text)
        return answer.advice == null && answer.text.isNotEmpty()
    }

    private fun namedSources(assetList: List<AssetWithPockets>): List<NamedSource> = assetList.flatMap { item ->
        val asset = item.asset
        listOf(NamedSource(FundSource(asset.id, null), asset.name, null)) +
            item.pockets.map { NamedSource(FundSource(asset.id, it.id), asset.name, it.name) }
    }

    /** Sumber: disebut di pertanyaan, lalu sumber bajet kategori, lalu semua aset. */
    private suspend fun purchaseContext(
        text: String,
        query: PurchaseQuery,
        assetList: List<AssetWithPockets>,
        sources: List<NamedSource>,
        today: LocalDate,
    ): Triple<PurchaseContext, String, List<BudgetWithUsage>> {
        val named = SourceMatcher.find(text, sources)
        val source = named?.source ?: query.category?.let { budgets.sourceForCategory(it.key) }
        // Nama aset saja berarti seluruh aset; sumber bajet tanpa kantong berarti Tak dialokasikan.
        val wholeAsset = named != null && named.pocketName == null
        val unpaid = subscriptions.observeUnpaid(today).first().filter {
            source == null ||
                (it.assetId == source.assetId && (wholeAsset || it.pocketId == source.pocketId))
        }
        val item = source?.let { wanted -> assetList.first { it.asset.id == wanted.assetId } }
        val balance = when {
            source == null -> assetList.sumOf { it.asset.balance }
            wholeAsset -> item!!.asset.balance
            else -> assets.balanceOf(source)
        }
        val label = when {
            item == null -> "Semua aset"
            wholeAsset -> item.asset.name
            else -> {
                val pocket = item.pockets.firstOrNull { it.id == source.pocketId }?.name
                "${item.asset.name} · ${pocket ?: "Tak dialokasikan"}"
            }
        }
        val active = budgets.observeBudgets().first()
            .filter { !it.budget.finished && it.budget.category == query.category?.key }
        val snapshots = active.map { (budget, used) ->
            BudgetSnapshot(
                limit = budget.limitAmount,
                used = used,
                remainingDays = budget.period.toPeriod().remainingDays(today, budget.endDate),
            )
        }
        return Triple(PurchaseContext(balance, unpaid.sumOf { it.amount }, snapshots), label, active)
    }

    /** Baris ini hanya disimpan di HP, jadi boleh memuat nama. */
    private fun simulationRows(
        sourceLabel: String,
        simulation: PurchaseSimulation,
        usedBudgets: List<BudgetWithUsage>,
    ): List<SimulationRow> = buildList {
        with(simulation) {
            add(SimulationRow(sourceLabel, "${balanceBefore.toRupiah()} → ${balanceAfter.toRupiah()}"))
            if (unpaidBills > 0) add(SimulationRow("Tagihan belum dibayar", unpaidBills.toRupiah()))
        }
        usedBudgets.zip(simulation.budgets).forEach { (item, impact) ->
            val value = if (impact.remainingAfter < 0) {
                "melebihi batas ${(-impact.remainingAfter).toRupiah()}"
            } else {
                "terpakai ${formatPercent(impact.percentAfter)}"
            }
            add(SimulationRow("Bajet ${item.budget.name}", value))
        }
    }

    /** Disimpan bersamaan setelah jawaban ada, supaya pembatalan tidak meninggalkan pertanyaan yatim. */
    private suspend fun save(question: String, answer: ChatAnswer) = db.withTransaction {
        val now = clock.millis()
        dao.insert(ChatMessageEntity(role = ChatMessageEntity.ROLE_USER, text = question, createdAt = now))
        dao.insert(ChatMessageEntity(role = ChatMessageEntity.ROLE_ASSISTANT, text = answer.toJson(), createdAt = now))
    }
}
