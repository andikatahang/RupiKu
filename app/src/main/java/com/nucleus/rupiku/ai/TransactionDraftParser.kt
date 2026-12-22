package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import java.time.LocalDate

data class TransactionDraft(
    val type: TransactionType,
    val category: Category?,
    val amount: Long?,
    val note: String,
    val date: LocalDate?,
    val sourceHint: String?,
    val receiptUri: String?,
    val inputSource: InputSource,
)

interface TransactionDraftParser {
    suspend fun parseVoice(transcript: String, today: LocalDate): TransactionDraft
    suspend fun parseReceipt(imageBytes: ByteArray, today: LocalDate): TransactionDraft
}
