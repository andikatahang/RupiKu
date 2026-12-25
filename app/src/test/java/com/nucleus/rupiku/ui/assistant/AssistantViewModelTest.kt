package com.nucleus.rupiku.ui.assistant

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.ChatAnswer
import com.nucleus.rupiku.data.repository.ChatRepository
import com.nucleus.rupiku.data.repository.ChatResult
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeChatRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

private const val QUESTION = "Beli sepatu 800rb, oke ga?"

class AssistantViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @get:Rule val tempFolder = TemporaryFolder()

    private val today = MutableStateFlow(LocalDate.of(2026, 12, 22))
    private val fake = FakeChatRepository()
    private val assets = FakeAssetRepository()
    private val online = MutableStateFlow(true)

    private fun TestScope.createPrefs(): UserPreferencesRepository {
        val file = File(tempFolder.newFolder(), "prefs.preferences_pb")
        val scope = TestScope(UnconfinedTestDispatcher(testScheduler))
        return UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }))
    }

    private fun TestScope.viewModel(chat: ChatRepository = fake, prefs: UserPreferencesRepository = createPrefs()) =
        AssistantViewModel(chat, prefs, today, assets, online)

    /** `ask` yang menunggu [gate], untuk memeriksa keadaan selama permintaan berjalan. */
    private fun gatedChat(gate: CompletableDeferred<ChatResult>, calls: MutableList<String>) =
        object : ChatRepository by fake {
            override suspend fun ask(question: String, today: LocalDate): ChatResult {
                calls += question
                return gate.await()
            }
        }

    private fun AssistantViewModel.send(text: String = QUESTION) {
        onEvent(AssistantEvent.InputChanged(text))
        onEvent(AssistantEvent.SendClicked)
    }

    @Test fun `kirim mengosongkan kolom dan hanya bertanya sekali`() = runTest(main.dispatcher) {
        val gate = CompletableDeferred<ChatResult>()
        val calls = mutableListOf<String>()
        val vm = viewModel(gatedChat(gate, calls))

        vm.send()
        vm.onEvent(AssistantEvent.SendClicked)

        assertEquals("", vm.uiState.value.input)
        assertTrue(vm.uiState.value.isSending)
        assertEquals(QUESTION, vm.uiState.value.pendingQuestion)
        assertEquals(listOf(QUESTION), calls)

        gate.complete(ChatResult.ANSWERED)
        assertNull(vm.uiState.value.pendingQuestion)
        assertEquals("", vm.uiState.value.input)
        assertNull(vm.uiState.value.message)
    }

    @Test fun `gagal mengembalikan isian dan menampilkan pop-up`() = runTest(main.dispatcher) {
        fake.failure = IllegalStateException("rusak")
        val vm = viewModel()

        vm.send()

        assertEquals(QUESTION, vm.uiState.value.input)
        assertTrue(vm.uiState.value.sendFailed)
        assertNull(vm.uiState.value.message)
        assertNull(vm.uiState.value.pendingQuestion)

        vm.onEvent(AssistantEvent.SendFailureClosed)
        assertFalse(vm.uiState.value.sendFailed)
        assertEquals(QUESTION, vm.uiState.value.input)
    }

    @Test fun `coba lagi dari pop-up mengirim ulang pertanyaan`() = runTest(main.dispatcher) {
        fake.failure = IllegalStateException("rusak")
        val vm = viewModel()
        vm.send()

        fake.failure = null
        vm.onEvent(AssistantEvent.SendRetried)

        assertFalse(vm.uiState.value.sendFailed)
        assertEquals("", vm.uiState.value.input)
        assertEquals(QUESTION, fake.asked.last().first)
    }

    @Test fun `gagal tidak menimpa ketikan baru`() = runTest(main.dispatcher) {
        val gate = CompletableDeferred<ChatResult>()
        val vm = viewModel(gatedChat(gate, mutableListOf()))

        vm.send()
        vm.onEvent(AssistantEvent.InputChanged("Beli jaket"))
        gate.completeExceptionally(IllegalStateException("rusak"))

        assertEquals("Beli jaket", vm.uiState.value.input)
        assertTrue(vm.uiState.value.sendFailed)
    }

    @Test fun `kuota habis dari repository mengembalikan isian`() = runTest(main.dispatcher) {
        fake.result = ChatResult.QUOTA_EXHAUSTED
        val vm = viewModel()

        vm.send()

        assertEquals(QUESTION, vm.uiState.value.input)
        assertNull(vm.uiState.value.message)
        assertNull(vm.uiState.value.pendingQuestion)
        assertEquals(listOf(QUESTION to today.value), fake.asked)
    }

    @Test fun `kuota mengikuti tanggal hari ini`() = runTest(main.dispatcher) {
        val prefs = createPrefs()
        repeat(AssistantUiState.QUOTA_LIMIT) { prefs.incrementChatQuota(today.value.minusDays(1)) }
        val vm = viewModel(prefs = prefs)
        assertEquals(0, vm.uiState.value.quotaUsed)

        repeat(AssistantUiState.QUOTA_LIMIT) { prefs.incrementChatQuota(today.value) }
        assertTrue(vm.uiState.value.quotaExhausted)

        today.value = today.value.plusDays(1)
        assertEquals(0, vm.uiState.value.quotaUsed)
    }

    @Test fun `pesan berasal dari repository`() = runTest(main.dispatcher) {
        val vm = viewModel()
        assertEquals(DataLoadStatus.CONTENT, vm.uiState.value.loadStatus)
        fake.messages.value = listOf(
            ChatMessageEntity(1, ChatMessageEntity.ROLE_USER, QUESTION, 0),
            ChatMessageEntity(2, ChatMessageEntity.ROLE_ASSISTANT, ChatAnswer(isOffline = true).toJson(), 0),
        )

        assertEquals(listOf(1L, 2L), vm.uiState.value.messages.map { it.id })
    }

    @Test fun `offline mematikan kirim dan ketikan tetap ada`() = runTest(main.dispatcher) {
        val vm = viewModel()
        online.value = false

        vm.send()
        assertFalse(vm.uiState.value.isOnline)
        assertEquals(QUESTION, vm.uiState.value.input)
        assertTrue(fake.asked.isEmpty())

        online.value = true
        vm.onEvent(AssistantEvent.SendClicked)
        assertEquals(listOf(QUESTION to today.value), fake.asked)
    }

    @Test fun `izin aset ditanya dulu dan pilihannya disimpan`() = runTest(main.dispatcher) {
        val prefs = createPrefs()
        val bca = assets.addAsset("BCA", "BCA", "BANK", 100)
        val gopay = assets.addAsset("GoPay", "GoPay", "EWALLET", 50)
        val vm = viewModel(prefs = prefs)
        assertEquals(emptySet<Long>(), vm.uiState.value.accessDraft)

        vm.onEvent(AssistantEvent.AccessClosed)
        vm.send()
        assertEquals(emptySet<Long>(), vm.uiState.value.accessDraft)
        assertEquals(QUESTION, vm.uiState.value.input)
        assertTrue(fake.asked.isEmpty())

        vm.onEvent(AssistantEvent.AccessChanged(setOf(bca, gopay)))
        vm.onEvent(AssistantEvent.AccessChanged(setOf(bca)))
        vm.onEvent(AssistantEvent.AccessSaved)
        assertNull(vm.uiState.value.accessDraft)
        assertEquals(setOf(bca), prefs.preferences.first().chatAssetIds)

        vm.onEvent(AssistantEvent.SendClicked)
        assertEquals(listOf(QUESTION to today.value), fake.asked)
        vm.onEvent(AssistantEvent.AccessClicked)
        assertEquals(setOf(bca), vm.uiState.value.accessDraft)
    }

    @Test fun `tidak memilih aset apa pun tetap dihitung sebagai pilihan`() = runTest(main.dispatcher) {
        assets.addAsset("BCA", "BCA", "BANK", 100)
        val vm = viewModel()

        vm.onEvent(AssistantEvent.AccessSaved)
        vm.send()

        assertEquals(listOf(QUESTION to today.value), fake.asked)
    }

    @Test fun `gagal memuat bisa dicoba lagi`() = runTest(main.dispatcher) {
        var broken = true
        val chat = object : ChatRepository by fake {
            override fun observeMessages() = flow {
                if (broken) error("rusak")
                emit(emptyList<ChatMessageEntity>())
            }
        }
        val vm = viewModel(chat)
        assertEquals(DataLoadStatus.ERROR, vm.uiState.value.loadStatus)

        broken = false
        vm.onEvent(AssistantEvent.RetryClicked)

        assertEquals(DataLoadStatus.CONTENT, vm.uiState.value.loadStatus)
    }
}
