package com.nucleus.rupiku.data.repository

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.nucleus.rupiku.R
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "FirebaseAuthRepository"
private const val GENERAL_FAILURE = "Gagal masuk dengan Google. Coba lagi."

class FirebaseAuthRepository(
    context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) : AuthRepository {
    private val appContext = context.applicationContext
    private val credentialManager = CredentialManager.create(appContext)

    override val currentUser: AuthUser?
        get() = auth.currentUser?.toAuthUser()

    override val session: Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toAuthUser()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signIn(activity: Activity): SignInResult = try {
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(appContext.getString(R.string.default_web_client_id))
            .setFilterByAuthorizedAccounts(false)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val credential = credentialManager.getCredential(activity, request).credential
        check(
            credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
        ) { "Tipe kredensial tidak dikenal" }
        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
        SignInResult.Success(checkNotNull(result.user) { "Firebase tidak mengembalikan pengguna" }.toAuthUser())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Pesan mentah Firebase bisa memuat data akun; pesan Credential Manager dibutuhkan untuk melacak salah setup.
        Log.w(TAG, "Login gagal: ${e.javaClass.simpleName} ${(e as? GetCredentialException)?.errorMessage ?: ""}")
        signInResultFor(e)
    }

    // Layar pemanggil tertutup begitu sesi berakhir; pembersihan kredensial tidak boleh ikut batal.
    override suspend fun signOut() = withContext(NonCancellable) {
        auth.signOut()
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "Gagal membersihkan kredensial: ${e.javaClass.simpleName}")
        }
        Unit
    }

    private fun FirebaseUser.toAuthUser(): AuthUser = authUserFor(displayName, email)
}

internal fun signInResultFor(error: Exception): SignInResult = when (error) {
    is GetCredentialCancellationException -> SignInResult.Cancelled
    is FirebaseNetworkException, is IOException ->
        SignInResult.Failed("Tidak ada koneksi. Sambungkan internet lalu coba lagi.")
    is NoCredentialException ->
        SignInResult.Failed("Belum ada akun Google di HP ini. Tambahkan akun Google lalu coba lagi.")
    else -> SignInResult.Failed(GENERAL_FAILURE)
}

internal fun authUserFor(displayName: String?, email: String?): AuthUser {
    val address = email.orEmpty()
    return AuthUser(displayName?.takeIf { it.isNotBlank() } ?: address.substringBefore('@'), address)
}
