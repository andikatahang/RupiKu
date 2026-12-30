package com.nucleus.rupiku.ui.login

data class LoginUiState(
    val isSigningIn: Boolean = false,
    val errorMessage: String? = null,
    val isSignedIn: Boolean = false,
    /** Hanya kegagalan masuk Google yang membuat tombolnya berganti menjadi "Coba lagi". */
    val googleFailed: Boolean = false,
)

sealed interface LoginEvent {
    data object SignInClicked : LoginEvent
    data object GuestClicked : LoginEvent
    data object SignInSucceeded : LoginEvent
    data object SignInCancelled : LoginEvent
    data object GuestFailed : LoginEvent
    data class SignInFailed(val message: String) : LoginEvent
}

/** Bagian murni dari logika layar login. Pop-up masuk Google dan navigasi ke Beranda adalah efek samping di luar reducer. */
fun LoginUiState.reduce(event: LoginEvent): LoginUiState = when (event) {
    LoginEvent.SignInClicked -> copy(isSigningIn = true, errorMessage = null, googleFailed = false)
    LoginEvent.GuestClicked -> this
    LoginEvent.SignInSucceeded -> copy(isSigningIn = false, errorMessage = null, isSignedIn = true)
    LoginEvent.SignInCancelled -> copy(isSigningIn = false)
    is LoginEvent.SignInFailed -> copy(isSigningIn = false, errorMessage = event.message, googleFailed = true)
    LoginEvent.GuestFailed -> copy(errorMessage = "Belum bisa lanjut. Coba lagi.", googleFailed = false)
}
