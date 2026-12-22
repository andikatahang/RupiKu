package com.nucleus.rupiku.data.receipt

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

interface ReceiptStore {
    /** Path relatif untuk foto baru, "receipts/struk_<millis>.jpg". */
    fun newReceipt(): String

    /** Alamat FileProvider yang bisa ditulisi aplikasi kamera. */
    fun uriFor(path: String): Uri

    /** Menyalin gambar galeri dan mengembalikan path-nya. */
    suspend fun importFrom(uri: Uri): String

    suspend fun read(path: String): ByteArray

    suspend fun delete(path: String)

    suspend fun deleteAll()
}

/** Foto struk di `filesDir/receipts`. */
class FileReceiptStore(private val context: Context) : ReceiptStore {
    private val folder = File(context.filesDir, "receipts")

    override fun newReceipt(): String {
        folder.mkdirs()
        return "receipts/struk_${System.currentTimeMillis()}.jpg"
    }

    override fun uriFor(path: String): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", requireInside(path))

    override suspend fun importFrom(uri: Uri): String {
        val path = newReceipt()
        try {
            withContext(Dispatchers.IO) {
                val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Gambar tidak bisa dibuka")
                input.use { source -> requireInside(path).outputStream().use { source.copyTo(it) } }
            }
        } catch (e: Throwable) {
            // Termasuk batal: salinan setengah jadi tidak punya pemilik.
            File(context.filesDir, path).delete()
            throw e
        }
        return path
    }

    override suspend fun read(path: String): ByteArray = withContext(Dispatchers.IO) { requireInside(path).readBytes() }

    override suspend fun delete(path: String) = withContext(Dispatchers.IO) {
        val file = resolve(path) ?: return@withContext
        if (file.isFile && !file.delete()) throw IOException("Struk tidak terhapus")
    }

    override suspend fun deleteAll() = withContext(Dispatchers.IO) {
        if (folder.exists() && !folder.deleteRecursively()) throw IOException("Folder struk tidak terhapus")
    }

    /** Null jika di luar folder struk. Path kanonik: `..` dan symlink tidak boleh membawa keluar. */
    private fun resolve(path: String): File? {
        val given = File(path)
        val file = (if (given.isAbsolute) given else File(context.filesDir, path)).canonicalFile
        return file.takeIf { it.path.startsWith(folder.canonicalPath + File.separator) }
    }

    private fun requireInside(path: String): File = requireNotNull(resolve(path)) { "Di luar folder struk" }
}
