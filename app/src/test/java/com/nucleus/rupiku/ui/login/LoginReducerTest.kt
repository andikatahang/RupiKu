package com.nucleus.rupiku.ui.login

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginReducerTest {
    private val consent = LoginUiState(step = LoginStep.CONSENT)

    @Test fun `start without both consents shows error`() {
        val s = consent.reduce(LoginEvent.AgeChecked(true)).reduce(LoginEvent.StartClicked)
        assertTrue(s.showConsentError)
        assertFalse(s.canStart)
    }

    @Test fun `checking a box clears the error`() {
        val s = consent.copy(showConsentError = true).reduce(LoginEvent.DataConsentChecked(true))
        assertFalse(s.showConsentError)
    }

    @Test fun `both consents allow start`() {
        val s = consent.reduce(LoginEvent.AgeChecked(true)).reduce(LoginEvent.DataConsentChecked(true))
        assertTrue(s.canStart)
        assertFalse(s.reduce(LoginEvent.StartClicked).showConsentError)
    }
}
