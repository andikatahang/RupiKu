package com.nucleus.rupiku.ai

/** Diurutkan dari yang paling longgar; urutannya dibandingkan di parseAdvice. */
enum class PurchaseDecision(val label: String) {
    SAFE("Aman"), CAUTION("Aman dengan catatan"), RISKY("Bisa, tapi berisiko"), NOT_ENOUGH("Saldo belum cukup")
}

data class FinanceAdvice(val decision: PurchaseDecision, val reasons: List<String>, val alternatives: List<String>)

data class ChatTurn(val fromUser: Boolean, val text: String)

interface FinanceAssistant {
    /** [question] sudah disamarkan lewat SourceMatcher.redact. */
    suspend fun advise(question: String, simulation: PurchaseSimulation): FinanceAdvice

    /** Pertanyaan bebas soal keuangan pengguna atau RupiKu; semua teks sudah disamarkan lewat NameMask.mask. */
    suspend fun answer(question: String, summary: FinanceSummary, history: List<ChatTurn>): String
}
