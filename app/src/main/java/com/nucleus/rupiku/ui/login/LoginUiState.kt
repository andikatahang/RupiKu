package com.nucleus.rupiku.ui.login

import com.nucleus.rupiku.ui.model.UserUi

enum class LoginStep { SIGN_IN, CONSENT }

data class LoginUiState(
    val step: LoginStep = LoginStep.SIGN_IN,
    val user: UserUi? = null,
    val ageConfirmed: Boolean = false,
    val dataConsent: Boolean = false,
    val showConsentError: Boolean = false,
    val isSigningIn: Boolean = false,
    val errorMessage: String? = null,
) {
    val canStart: Boolean get() = ageConfirmed && dataConsent
}

sealed interface LoginEvent {
    data object SignInClicked : LoginEvent
    data class AgeChecked(val checked: Boolean) : LoginEvent
    data class DataConsentChecked(val checked: Boolean) : LoginEvent
    data object StartClicked : LoginEvent
}

/** Bagian murni dari logika layar login. Masuk Google dan membuka Beranda adalah efek samping di luar reducer. */
fun LoginUiState.reduce(event: LoginEvent): LoginUiState = when (event) {
    LoginEvent.SignInClicked -> this
    is LoginEvent.AgeChecked -> copy(ageConfirmed = event.checked, showConsentError = false)
    is LoginEvent.DataConsentChecked -> copy(dataConsent = event.checked, showConsentError = false)
    LoginEvent.StartClicked -> if (canStart) this else copy(showConsentError = true)
}
