package com.nucleus.rupiku.ui.login

import android.app.Activity
import com.nucleus.rupiku.data.repository.AuthRepository
import com.nucleus.rupiku.data.repository.SignInResult
import com.nucleus.rupiku.ui.testing.FakeAuthRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository()

    @Test fun `success marks signed in`() {
        val viewModel = AuthViewModel(auth)
        viewModel.signIn(Activity())
        assertTrue(viewModel.uiState.value.isSignedIn)
        assertFalse(viewModel.uiState.value.isSigningIn)
    }

    @Test fun `cancel stops loading without error`() {
        auth.signInResult = SignInResult.Cancelled
        val viewModel = AuthViewModel(auth)
        viewModel.signIn(Activity())
        assertEquals(LoginUiState(), viewModel.uiState.value)
    }

    @Test fun `failure shows message and enables the button again`() {
        auth.signInResult = SignInResult.Failed("x")
        val viewModel = AuthViewModel(auth)
        viewModel.signIn(Activity())
        assertEquals("x", viewModel.uiState.value.errorMessage)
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
        )
        viewModel.signIn(Activity())
        viewModel.signIn(Activity())
        assertEquals(1, calls)
        assertTrue(viewModel.uiState.value.isSigningIn)
        assertNull(viewModel.uiState.value.errorMessage)
        gate.complete(SignInResult.Cancelled)
        assertFalse(viewModel.uiState.value.isSigningIn)
    }
}
