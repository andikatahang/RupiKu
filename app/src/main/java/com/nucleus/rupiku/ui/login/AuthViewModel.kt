package com.nucleus.rupiku.ui.login

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nucleus.rupiku.data.repository.AuthRepository
import com.nucleus.rupiku.data.repository.SignInResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(private val auth: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun signIn(activity: Activity) {
        if (_uiState.value.isSigningIn) return
        dispatch(LoginEvent.SignInClicked)
        viewModelScope.launch {
            dispatch(
                when (val result = auth.signIn(activity)) {
                    is SignInResult.Success -> LoginEvent.SignInSucceeded
                    SignInResult.Cancelled -> LoginEvent.SignInCancelled
                    is SignInResult.Failed -> LoginEvent.SignInFailed(result.message)
                },
            )
        }
    }

    private fun dispatch(event: LoginEvent) = _uiState.update { it.reduce(event) }
}
