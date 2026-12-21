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
        assertFalse(state.reduce(AssistantEvent.InputChanged("   ")).canSend)
        assertTrue(state.reduce(AssistantEvent.InputChanged("Beli jaket 300rb?")).canSend)
        assertFalse(state.copy(quotaUsed = 20).reduce(AssistantEvent.InputChanged("x")).canSend)
        assertFalse(state.copy(isSending = true).reduce(AssistantEvent.InputChanged("x")).canSend)
    }

    @Test fun `quota label`() {
        assertEquals("17/20", state.quotaLabel)
        assertFalse(state.quotaExhausted)
        assertTrue(state.copy(quotaUsed = 20).quotaExhausted)
    }

    @Test fun `send clears input when allowed`() {
        val typed = state.reduce(AssistantEvent.InputChanged("Beli jaket 300rb?"))
        assertEquals("", typed.reduce(AssistantEvent.SendClicked).input)

        val exhausted = state.copy(quotaUsed = 20).reduce(AssistantEvent.InputChanged("x"))
        assertEquals("x", exhausted.reduce(AssistantEvent.SendClicked).input)
    }
}
