package com.nucleus.rupiku.data.receipt

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

interface ReceiptStore {
    suspend fun delete(path: String)

    suspend fun deleteAll()
}

/** Foto struk di `filesDir/receipts`. */
class FileReceiptStore(context: Context) : ReceiptStore {
    private val folder = File(context.filesDir, "receipts")

    override suspend fun delete(path: String) = withContext(Dispatchers.IO) {
        // Path kanonik: `..` dan symlink tidak boleh membawa penghapusan keluar folder struk.
        val file = File(path).canonicalFile
        val inside = file.path.startsWith(folder.canonicalPath + File.separator)
        if (inside && file.isFile && !file.delete()) throw IOException("Struk tidak terhapus")
    }

    override suspend fun deleteAll() = withContext(Dispatchers.IO) {
        if (folder.exists() && !folder.deleteRecursively()) throw IOException("Folder struk tidak terhapus")
    }
}
