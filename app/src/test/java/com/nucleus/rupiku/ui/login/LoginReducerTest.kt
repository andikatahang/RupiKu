package com.nucleus.rupiku.ui.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginReducerTest {
    @Test fun `sign in click sets loading and clears previous error`() {
        val s = LoginUiState(errorMessage = "Gagal masuk").reduce(LoginEvent.SignInClicked)
        assertTrue(s.isSigningIn)
        assertNull(s.errorMessage)
    }

    @Test fun `sign in failure stops loading and exposes error`() {
        val s = LoginUiState(isSigningIn = true).reduce(LoginEvent.SignInFailed("Koneksi terputus"))
        assertFalse(s.isSigningIn)
        assertEquals("Koneksi terputus", s.errorMessage)
    }

    @Test fun `sign in success clears loading and error`() {
        val s = LoginUiState(isSigningIn = true, errorMessage = "Gagal").reduce(LoginEvent.SignInSucceeded)
        assertFalse(s.isSigningIn)
        assertNull(s.errorMessage)
        assertTrue(s.isSignedIn)
    }

    @Test fun `sign in cancel stops loading without error`() {
        val s = LoginUiState(isSigningIn = true).reduce(LoginEvent.SignInCancelled)
        assertEquals(LoginUiState(), s)
    }
}
