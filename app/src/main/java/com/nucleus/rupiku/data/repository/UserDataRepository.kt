package com.nucleus.rupiku.data.repository

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import androidx.room.withTransaction
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.receipt.ReceiptStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.Instant

interface UserDataRepository {
    suspend fun exportTo(uri: Uri)

    suspend fun deleteAll()
}

class LocalUserDataRepository(
    private val context: Context,
    private val db: RupiKuDatabase,
    private val prefs: UserPreferencesRepository,
    private val receipts: ReceiptStore,
    private val cancelWork: () -> Unit,
) : UserDataRepository {
    override suspend fun exportTo(uri: Uri) {
        try {
            write(uri)
        } catch (e: Throwable) {
            // Dokumennya sudah dibuat pemilih lokasi; file kosong atau terpotong bisa dikira cadangan utuh.
            // NonCancellable: tetap dihapus saat coroutine dibatalkan.
            withContext(NonCancellable + Dispatchers.IO) {
                try {
                    DocumentsContract.deleteDocument(context.contentResolver, uri)
                } catch (deleteFailure: Exception) {
                    e.addSuppressed(deleteFailure)
                }
            }
            throw e
        }
    }

    private suspend fun write(uri: Uri) {
        // Satu transaksi agar isi antartabel konsisten.
        val tables = db.withTransaction {
            val names = db.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' " +
                    "AND name NOT IN ('android_metadata', 'room_master_table', 'sqlite_sequence')",
                null,
            ).use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() }
            JSONObject().also { json ->
                names.forEach { name -> json.put(name, db.query("SELECT * FROM `$name`", null).use { it.toJson() }) }
            }
        }
        val preferences = JSONObject()
        prefs.snapshot().forEach { (key, value) ->
            preferences.put(key, if (value is Set<*>) JSONArray(value) else value)
        }
        val content = JSONObject()
            .put("app", "RupiKu")
            .put("exportedAt", Instant.now().toString())
            .put("tables", tables)
            .put("preferences", preferences)
            .toString()
        withContext(Dispatchers.IO) {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Lokasi ekspor tidak bisa dibuka")
            stream.bufferedWriter().use { it.write(content) }
        }
    }

    // Aman diulang: jika satu langkah gagal, memanggil lagi menuntaskan sisanya.
    override suspend fun deleteAll() = withContext(Dispatchers.IO) {
        cancelWork()
        db.clearAllTables()
        receipts.deleteAll()
        prefs.clearAll()
    }
}

private fun Cursor.toJson(): JSONArray = JSONArray().also { rows ->
    while (moveToNext()) {
        val row = JSONObject()
        for (i in 0 until columnCount) {
            row.put(
                getColumnName(i),
                when (getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                    Cursor.FIELD_TYPE_INTEGER -> getLong(i)
                    Cursor.FIELD_TYPE_FLOAT -> getDouble(i)
                    else -> getString(i)
                },
            )
        }
        rows.put(row)
    }
}
