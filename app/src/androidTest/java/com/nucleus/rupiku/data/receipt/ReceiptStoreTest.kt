package com.nucleus.rupiku.data.receipt

import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class ReceiptStoreTest {
    private val app = ApplicationProvider.getApplicationContext<Context>()
    private val root = File(app.cacheDir, "receipt-test-${System.nanoTime()}")
    private val context = object : ContextWrapper(app) {
        override fun getFilesDir(): File = File(root, "files").apply { mkdirs() }
        override fun getApplicationContext(): Context = this
    }
    private val store = FileReceiptStore(context)
    private val folder get() = File(context.filesDir, "receipts")
    private val bytes = ByteArray(20_000) { it.toByte() }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    private fun source(): Uri = Uri.fromFile(File(root.apply { mkdirs() }, "galeri.jpg").apply { writeBytes(bytes) })

    @Test
    fun importMenyalinByteYangSama() = runBlocking {
        val path = store.importFrom(source())

        assertTrue(path, Regex("""receipts/struk_\d+\.jpg""").matches(path))
        assertArrayEquals(bytes, File(context.filesDir, path).readBytes())
        assertArrayEquals(bytes, store.read(path))
    }

    @Test
    fun importGagalTidakMeninggalkanFile() {
        assertThrows(IOException::class.java) {
            runBlocking { store.importFrom(Uri.fromFile(File(root, "tidak-ada.jpg"))) }
        }
        assertTrue(folder.listFiles().isNullOrEmpty())
    }

    @Test
    fun hanyaFileDiDalamFolderStrukYangBisaDiakses() = runBlocking {
        val outside = File(context.filesDir, "lain.txt").apply { writeText("tetap") }
        val path = store.importFrom(source())

        store.delete("receipts/../lain.txt")
        assertTrue(outside.exists())
        assertThrows(IllegalArgumentException::class.java) { runBlocking { store.read("receipts/../lain.txt") } }
        assertThrows(IllegalArgumentException::class.java) { store.uriFor("../lain.txt") }

        store.delete(path)
        assertFalse(File(context.filesDir, path).exists())
    }

    @Test
    fun deleteAllMengosongkanFolder() = runBlocking {
        store.importFrom(source())
        store.deleteAll()
        assertTrue(folder.listFiles().isNullOrEmpty())
    }

    /** Memakai filesDir asli: FileProvider menyimpan cache akar per authority. */
    @Test
    fun uriForMemakaiFileProvider() = runBlocking {
        val real = FileReceiptStore(app)
        val path = real.newReceipt()
        val uri = real.uriFor(path)
        try {
            assertEquals("${app.packageName}.fileprovider", uri.authority)
            app.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) }
            assertArrayEquals(bytes, real.read(path))
        } finally {
            real.delete(path)
        }
    }
}
