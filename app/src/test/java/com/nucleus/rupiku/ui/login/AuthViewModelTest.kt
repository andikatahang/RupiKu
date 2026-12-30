package com.nucleus.rupiku.ui.login

import android.app.Activity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.AuthRepository
import com.nucleus.rupiku.data.repository.SignInResult
import com.nucleus.rupiku.ui.testing.FakeAuthRepository
import com.nucleus.rupiku.ui.testing.FakePreferencesStore
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class AuthViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val store = FakePreferencesStore()
    private val prefs = UserPreferencesRepository(store)

    @Test fun `success marks signed in`() {
        val viewModel = AuthViewModel(auth, prefs)
        viewModel.signIn(Activity())
        assertTrue(viewModel.uiState.value.isSignedIn)
        assertFalse(viewModel.uiState.value.isSigningIn)
    }

    @Test fun `cancel stops loading without error`() {
        auth.signInResult = SignInResult.Cancelled
        val viewModel = AuthViewModel(auth, prefs)
        viewModel.signIn(Activity())
        assertEquals(LoginUiState(), viewModel.uiState.value)
    }

    @Test fun `failure shows message and enables the button again`() {
        auth.signInResult = SignInResult.Failed("x")
        val viewModel = AuthViewModel(auth, prefs)
        viewModel.signIn(Activity())
        assertEquals("x", viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.googleFailed)
        assertFalse(viewModel.uiState.value.isSigningIn)
        assertFalse(viewModel.uiState.value.isSignedIn)
    }

    @Test fun `second sign in while running is ignored`() {
        val gate = CompletableDeferred<SignInResult>()
        var calls = 0
        val viewModel = AuthViewModel(
            object : AuthRepository by auth {
                override suspend fun signIn(activity: Activity): SignInResult {
                    calls++
                    return gate.await()
                }
            },
            prefs,
        )
        viewModel.signIn(Activity())
        viewModel.signIn(Activity())
        assertEquals(1, calls)
        assertTrue(viewModel.uiState.value.isSigningIn)
        assertNull(viewModel.uiState.value.errorMessage)
        gate.complete(SignInResult.Cancelled)
        assertFalse(viewModel.uiState.value.isSigningIn)
    }

    @Test fun `guest enters without signing in`() = runBlocking {
        val viewModel = AuthViewModel(auth, prefs)
        viewModel.continueAsGuest()
        assertTrue(viewModel.uiState.value.isSignedIn)
        assertTrue(prefs.preferences.first().guestMode)
        assertEquals(0, auth.signInCount)
    }

    @Test fun `signing in ends guest mode`() = runBlocking {
        prefs.setGuestMode(true)
        AuthViewModel(auth, prefs).signIn(Activity())
        assertFalse(prefs.preferences.first().guestMode)
    }

    @Test fun `guest mode that cannot be saved stays on login`() {
        store.failure = IOException()
        val viewModel = AuthViewModel(auth, prefs)
        viewModel.continueAsGuest()
        assertFalse(viewModel.uiState.value.isSignedIn)
        assertEquals("Belum bisa lanjut. Coba lagi.", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.googleFailed)
    }
}
