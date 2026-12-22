package com.nucleus.rupiku.ai

import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.time.LocalDate
import java.util.logging.Logger

internal const val GEMINI_TIMEOUT_MS = 20_000L
private const val SMART_INPUT_QUOTA_LIMIT = 30

/** Gemini jika kuota tersisa, selain itu atau saat gagal memakai parser offline. */
class SmartTransactionParser(
    private val gemini: TransactionDraftParser,
    private val offline: TransactionDraftParser,
    private val prefs: UserPreferencesRepository,
) : TransactionDraftParser {
    override suspend fun parseVoice(transcript: String, today: LocalDate): TransactionDraft =
        parse(today) { it.parseVoice(transcript, today) }

    override suspend fun parseReceipt(imageBytes: ByteArray, today: LocalDate): TransactionDraft =
        parse(today) { it.parseReceipt(imageBytes, today) }

    private suspend fun parse(
        today: LocalDate,
        block: suspend (TransactionDraftParser) -> TransactionDraft,
    ): TransactionDraft {
        if (prefs.getSmartInputCount(today) >= SMART_INPUT_QUOTA_LIMIT) return block(offline)
        val draft = try {
            withTimeout(GEMINI_TIMEOUT_MS) { block(gemini) }
        } catch (e: TimeoutCancellationException) {
            return block(offline)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // java.util.logging masuk logcat dan tetap jalan di unit test JVM; hanya jenis errornya (privasi).
            Logger.getLogger("SmartTransactionParser")
                .warning("Gemini gagal (${e.javaClass.simpleName}), memakai parser offline")
            return block(offline)
        }
        prefs.incrementSmartInput(today)
        return draft
    }
}
