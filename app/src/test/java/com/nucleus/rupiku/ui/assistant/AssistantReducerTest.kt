package com.nucleus.rupiku.ui.assistant

import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantReducerTest {
    private val state = AssistantUiState(messages = SampleData.chat, quotaUsed = 17)

    @Test fun `send is enabled only with text and quota`() {
        assertFalse(state.canSend)
        assertFalse(state.copy(input = "   ").canSend)
        assertTrue(state.copy(input = "Beli jaket 300rb?").canSend)
        assertFalse(state.copy(quotaUsed = 20, input = "x").canSend)
        assertFalse(state.copy(pendingQuestion = "y", input = "x").canSend)
    }

    @Test fun `quota label`() {
        assertEquals("17/20", state.quotaLabel)
        assertFalse(state.quotaExhausted)
        assertTrue(state.copy(quotaUsed = 20).quotaExhausted)
    }

    @Test fun `offline follows the last assistant message`() {
        assertFalse(state.isOffline)
        val offline = state.copy(messages = SampleData.chat.map { it.copy(isOffline = true) })
        assertTrue(offline.isOffline)
        assertFalse(offline.copy(messages = offline.messages + SampleData.chat).isOffline)
    }
}
