package com.nucleus.rupiku.data.repository

import android.app.Activity
import kotlinx.coroutines.flow.Flow

data class AuthUser(val name: String, val email: String)

sealed interface SignInResult {
    data class Success(val user: AuthUser) : SignInResult
    data object Cancelled : SignInResult
    data class Failed(val message: String) : SignInResult
}

interface AuthRepository {
    val currentUser: AuthUser?

    /** [currentUser] saat ini dan setiap kali berubah. */
    val session: Flow<AuthUser?>

    /** [activity] dibutuhkan Credential Manager untuk menampilkan pilihan akun. */
    suspend fun signIn(activity: Activity): SignInResult

    suspend fun signOut()
}
