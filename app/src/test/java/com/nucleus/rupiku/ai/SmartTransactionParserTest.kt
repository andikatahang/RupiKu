package com.nucleus.rupiku.ai

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class SmartTransactionParserTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var prefs: UserPreferencesRepository
    private val gemini = FakeParser("gemini")
    private val offline = FakeParser("offline")

    private fun TestScope.parser(): SmartTransactionParser {
        val file = File(tempFolder.newFolder(), "smart.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = TestScope(UnconfinedTestDispatcher(testScheduler)),
            produceFile = { file },
        )
        prefs = UserPreferencesRepository(dataStore)
        return SmartTransactionParser(gemini, offline, prefs)
    }

    @Test
    fun geminiSuccessCountsQuota() = runTest {
        val parser = parser()

        assertEquals("gemini", parser.parseVoice("kopi", TODAY).note)
        assertEquals("gemini", parser.parseReceipt(byteArrayOf(1), TODAY).note)

        assertEquals(2, prefs.getSmartInputCount(TODAY))
        assertEquals(0, offline.calls)
    }

    @Test
    fun exhaustedQuotaSkipsGemini() = runTest {
        val parser = parser()
        repeat(29) { prefs.incrementSmartInput(TODAY) }

        assertEquals("gemini", parser.parseVoice("kopi", TODAY).note)
        assertEquals("offline", parser.parseVoice("kopi", TODAY).note)
        assertEquals("offline", parser.parseReceipt(byteArrayOf(1), TODAY).note)

        assertEquals(1, gemini.calls)
        assertEquals(30, prefs.getSmartInputCount(TODAY))
        assertEquals("gemini", parser.parseVoice("kopi", TODAY.plusDays(1)).note)
    }

    @Test
    fun geminiFailureUsesOfflineWithoutCounting() = runTest {
        val parser = parser()
        gemini.behavior = { error("jaringan") }

        assertEquals("offline", parser.parseVoice("kopi", TODAY).note)
        assertEquals("offline", parser.parseReceipt(byteArrayOf(1), TODAY).note)

        assertEquals(0, prefs.getSmartInputCount(TODAY))
    }

    @Test
    fun geminiSlowerThanTwentySecondsUsesOffline() = runTest {
        val parser = parser()
        gemini.behavior = { delay(20_001) }

        assertEquals("offline", parser.parseVoice("kopi", TODAY).note)

        assertEquals(0, prefs.getSmartInputCount(TODAY))
    }

    @Test
    fun cancellationIsRethrown() = runTest {
        val parser = parser()
        gemini.behavior = { throw CancellationException("batal") }

        val error = runCatching { parser.parseVoice("kopi", TODAY) }.exceptionOrNull()

        assertTrue("$error", error is CancellationException)
        assertEquals(0, offline.calls)
    }

    @Test
    fun cancellingCallerDoesNotFallBack() = runTest {
        val parser = parser()
        val started = CompletableDeferred<Unit>()
        gemini.behavior = {
            started.complete(Unit)
            awaitCancellation()
        }
        var result: TransactionDraft? = null

        val job = launch { result = parser.parseVoice("kopi", TODAY) }
        started.await()
        job.cancelAndJoin()

        assertNull(result)
        assertEquals(0, offline.calls)
        assertEquals(0, prefs.getSmartInputCount(TODAY))
    }

    private class FakeParser(private val name: String) : TransactionDraftParser {
        var calls = 0
        var behavior: suspend () -> Unit = {}

        override suspend fun parseVoice(transcript: String, today: LocalDate) = draft(today)

        override suspend fun parseReceipt(imageBytes: ByteArray, today: LocalDate) = draft(today)

        private suspend fun draft(today: LocalDate): TransactionDraft {
            calls++
            behavior()
            return TransactionDraft(TransactionType.EXPENSE, null, null, name, today, null, null, InputSource.VOICE)
        }
    }

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 12, 22)
    }
}
