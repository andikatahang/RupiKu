package com.nucleus.rupiku.ui.assistant

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.ChatAnswer
import com.nucleus.rupiku.data.repository.ChatRepository
import com.nucleus.rupiku.data.repository.ChatResult
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.testing.FakeChatRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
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
private const val FAILED = "Pertanyaan belum terkirim. Coba lagi."

class AssistantViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @get:Rule val tempFolder = TemporaryFolder()

    private val today = MutableStateFlow(LocalDate.of(2026, 12, 22))
    private val fake = FakeChatRepository()

    private fun TestScope.createPrefs(): UserPreferencesRepository {
        val file = File(tempFolder.newFolder(), "prefs.preferences_pb")
        val scope = TestScope(UnconfinedTestDispatcher(testScheduler))
        return UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }))
    }

    private fun TestScope.viewModel(chat: ChatRepository = fake) = AssistantViewModel(chat, createPrefs(), today)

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

    @Test fun `gagal mengembalikan isian dan menampilkan pesan`() = runTest(main.dispatcher) {
        fake.failure = IllegalStateException("rusak")
        val vm = viewModel()

        vm.send()

        assertEquals(QUESTION, vm.uiState.value.input)
        assertEquals(FAILED, vm.uiState.value.message)
        assertNull(vm.uiState.value.pendingQuestion)

        vm.onEvent(AssistantEvent.MessageShown)
        assertNull(vm.uiState.value.message)
    }

    @Test fun `gagal tidak menimpa ketikan baru`() = runTest(main.dispatcher) {
        val gate = CompletableDeferred<ChatResult>()
        val vm = viewModel(gatedChat(gate, mutableListOf()))

        vm.send()
        vm.onEvent(AssistantEvent.InputChanged("Beli jaket"))
        gate.completeExceptionally(IllegalStateException("rusak"))

        assertEquals("Beli jaket", vm.uiState.value.input)
        assertEquals(FAILED, vm.uiState.value.message)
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
        val vm = AssistantViewModel(fake, prefs, today)
        assertEquals(0, vm.uiState.value.quotaUsed)

        repeat(AssistantUiState.QUOTA_LIMIT) { prefs.incrementChatQuota(today.value) }
        assertTrue(vm.uiState.value.quotaExhausted)

        today.value = today.value.plusDays(1)
        assertEquals(0, vm.uiState.value.quotaUsed)
    }

    @Test fun `pesan berasal dari repository dan banner mengikuti jawaban terakhir`() = runTest(main.dispatcher) {
        val vm = viewModel()
        assertEquals(DataLoadStatus.CONTENT, vm.uiState.value.loadStatus)
        assertFalse(vm.uiState.value.isOffline)

        fake.messages.value = listOf(
            ChatMessageEntity(1, ChatMessageEntity.ROLE_USER, QUESTION, 0),
            ChatMessageEntity(2, ChatMessageEntity.ROLE_ASSISTANT, ChatAnswer(isOffline = true).toJson(), 0),
        )

        assertEquals(listOf(1L, 2L), vm.uiState.value.messages.map { it.id })
        assertTrue(vm.uiState.value.isOffline)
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
