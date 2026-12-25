package com.nucleus.rupiku.data.repository

import com.nucleus.rupiku.ai.FinanceAdvice
import com.nucleus.rupiku.ai.PurchaseDecision
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Batas pertanyaan Tanya RupiKu per hari (FR-018). */
const val CHAT_QUOTA_LIMIT = 20

data class SimulationRow(val label: String, val value: String)

/** Isi pesan asisten: [advice] dan [simulation] untuk rencana pembelian, [text] untuk jawaban lain. */
data class ChatAnswer(
    val text: String = "",
    val simulation: List<SimulationRow> = emptyList(),
    val advice: FinanceAdvice? = null,
    /** Hanya ada di pesan lama; sejak PRD v2.16 semua jawaban dibuat online. */
    val isOffline: Boolean = false,
    /** Pertanyaannya memakai aset tanpa izin; chat menampilkan tombol untuk mengaturnya. */
    val needsAccess: Boolean = false,
) {
    fun toJson(): String = JSONObject()
        .put("text", text)
        .put("simulation", JSONArray(simulation.map { JSONObject().put("label", it.label).put("value", it.value) }))
        // put dengan null tidak menulis apa pun.
        .put(
            "advice",
            advice?.let {
                JSONObject()
                    .put("decision", it.decision.name)
                    .put("reasons", JSONArray(it.reasons))
                    .put("alternatives", JSONArray(it.alternatives))
            },
        )
        .put("isOffline", isOffline)
        .put("needsAccess", needsAccess)
        .toString()

    companion object {
        fun fromJson(json: String): ChatAnswer {
            val root = JSONObject(json)
            val rows = root.getJSONArray("simulation")
            return ChatAnswer(
                text = root.getString("text"),
                simulation = (0 until rows.length()).map {
                    val row = rows.getJSONObject(it)
                    SimulationRow(row.getString("label"), row.getString("value"))
                },
                advice = root.optJSONObject("advice")?.let {
                    FinanceAdvice(
                        decision = PurchaseDecision.valueOf(it.getString("decision")),
                        reasons = it.getJSONArray("reasons").strings(),
                        alternatives = it.getJSONArray("alternatives").strings(),
                    )
                },
                isOffline = root.getBoolean("isOffline"),
                // Pesan lama belum punya kunci ini.
                needsAccess = root.optBoolean("needsAccess"),
            )
        }

        private fun JSONArray.strings(): List<String> = (0 until length()).map(::getString)
    }
}

enum class ChatResult { ANSWERED, NEEDS_PRICE, NEEDS_ACCESS, QUOTA_EXHAUSTED }

interface ChatRepository {
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    /** Melempar exception jika AI tidak bisa dihubungi; pertanyaan tidak disimpan dan kuota tidak berkurang. */
    suspend fun ask(question: String, today: LocalDate): ChatResult
}
