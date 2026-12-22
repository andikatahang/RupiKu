package com.nucleus.rupiku.data.repository

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.NoCredentialException
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class SignInErrorTest {
    private val offline = SignInResult.Failed("Tidak ada koneksi. Sambungkan internet lalu coba lagi.")

    @Test
    fun `pengguna menutup pilihan akun dianggap batal`() {
        assertEquals(SignInResult.Cancelled, signInResultFor(GetCredentialCancellationException()))
    }

    @Test
    fun `gagal jaringan meminta sambungkan internet`() {
        assertEquals(offline, signInResultFor(IOException("timeout")))
    }

    @Test
    fun `tanpa akun Google meminta tambah akun`() {
        assertEquals(
            SignInResult.Failed("Belum ada akun Google di HP ini. Tambahkan akun Google lalu coba lagi."),
            signInResultFor(NoCredentialException()),
        )
    }

    @Test
    fun `error lain memakai pesan umum tanpa isi error mentah`() {
        val general = SignInResult.Failed("Gagal masuk dengan Google. Coba lagi.")
        assertEquals(general, signInResultFor(GetCredentialUnknownException("[28444] rahasia")))
        assertEquals(general, signInResultFor(IllegalStateException("rahasia")))
    }

    @Test
    fun `nama kosong diambil dari bagian depan email`() {
        assertEquals(AuthUser("Budi", "budi@contoh.id"), authUserFor("Budi", "budi@contoh.id"))
        assertEquals(AuthUser("budi", "budi@contoh.id"), authUserFor(null, "budi@contoh.id"))
        assertEquals(AuthUser("budi", "budi@contoh.id"), authUserFor("  ", "budi@contoh.id"))
        assertEquals(AuthUser("", ""), authUserFor(null, null))
    }
}
