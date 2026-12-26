package com.nucleus.rupiku.ui.login

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.AuthRepository
import com.nucleus.rupiku.data.repository.SignInResult
import com.nucleus.rupiku.ui.common.logFailure
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

class AuthViewModel(
    private val auth: AuthRepository,
    private val prefs: UserPreferencesRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun signIn(activity: Activity) {
        if (_uiState.value.isSigningIn) return
        dispatch(LoginEvent.SignInClicked)
        viewModelScope.launch {
            val result = auth.signIn(activity)
            // Gagal menghapus tanda tamu tidak membatalkan login yang sudah berhasil.
            if (result is SignInResult.Success) saveGuestMode(false)
            dispatch(
                when (result) {
                    is SignInResult.Success -> LoginEvent.SignInSucceeded
                    SignInResult.Cancelled -> LoginEvent.SignInCancelled
                    is SignInResult.Failed -> LoginEvent.SignInFailed(result.message)
                },
            )
        }
    }

    fun continueAsGuest() {
        if (_uiState.value.isSigningIn) return
        viewModelScope.launch {
            dispatch(
                if (saveGuestMode(true)) LoginEvent.SignInSucceeded
                else LoginEvent.SignInFailed("Belum bisa lanjut. Coba lagi."),
            )
        }
    }

    private suspend fun saveGuestMode(on: Boolean): Boolean = try {
        prefs.setGuestMode(on)
        true
    } catch (e: IOException) {
        logFailure(e)
        false
    }

    private fun dispatch(event: LoginEvent) = _uiState.update { it.reduce(event) }
}
