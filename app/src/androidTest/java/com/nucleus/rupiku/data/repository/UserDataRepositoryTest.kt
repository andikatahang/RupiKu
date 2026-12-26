package com.nucleus.rupiku.data.repository

import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.prefs.UserPreferences
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.receipt.FileReceiptStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileNotFoundException

@RunWith(AndroidJUnit4::class)
class UserDataRepositoryTest {
    private val app = ApplicationProvider.getApplicationContext<Context>()
    private val root = File(app.cacheDir, "userdata-test-${System.nanoTime()}")

    // Folder "files" khusus test, supaya struk asli aplikasi tidak ikut terhapus.
    private val context = object : ContextWrapper(app) {
        override fun getFilesDir(): File = File(root, "files").apply { mkdirs() }
        override fun getApplicationContext(): Context = this
    }
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var db: RupiKuDatabase
    private lateinit var prefs: UserPreferencesRepository
    private lateinit var receipts: FileReceiptStore
    private lateinit var repository: UserDataRepository
    private var cancelled = 0
    private val receiptDir get() = File(context.filesDir, "receipts")

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(app, RupiKuDatabase::class.java).build()
        prefs = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = scope) { File(root, "test.preferences_pb") },
        )
        receipts = FileReceiptStore(context)
        repository = LocalUserDataRepository(context, db, prefs, receipts) { cancelled++ }
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        root.deleteRecursively()
    }

    private fun fillEveryTable() {
        val sql = db.openHelper.writableDatabase
        listOf(
            "INSERT INTO assets (id, name, provider, source, balance) VALUES (1, 'BCA', 'BCA', 'BANK', 5000000)",
            "INSERT INTO pockets (id, asset_id, name, balance) VALUES (1, 1, 'Utama', 1000000)",
            "INSERT INTO transactions (id, type, amount, date, recorded_at, note, category, asset_id, input_source) " +
                "VALUES (1, 'EXPENSE', 15000, '2026-12-22', 1797900000000, 'Makan \"siang\"', 'makanan', 1, 'MANUAL')",
            "INSERT INTO transaction_items VALUES (1, 1, 'Nasi', 1, 15000)",
            "INSERT INTO budgets (id, name, category, limit_type, limit_value, limit_amount, period, repeat, " +
                "daily_mode, finished, start_date, end_date) VALUES (1, 'Makan', 'makanan', 'VALUE', '0.25', " +
                "500000, 'MONTHLY', 1, 0, 0, '2026-12-01', '2026-12-31')",
            "INSERT INTO subscriptions (id, name, amount, period, due_day, next_due_date, category, asset_id) " +
                "VALUES (1, 'Kos', 800000, 'MONTHLY', 5, '2027-01-05', 'sewa', 1)",
            "INSERT INTO chat_messages (id, role, text, created_at) VALUES (1, 'USER', 'Halo', 1)",
            "INSERT INTO custom_categories (id, name, icon_key, type, created_at) " +
                "VALUES (1, 'Kopi', 'minuman', 'EXPENSE', 1)",
        ).forEach(sql::execSQL)
    }

    /** Dibaca dari sqlite_master agar tabel baru tidak terlupa. */
    private fun tables(): List<String> = db.query(
        "SELECT name FROM sqlite_master WHERE type = 'table' " +
            "AND name NOT IN ('android_metadata', 'room_master_table', 'sqlite_sequence')",
        null,
    ).use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() }

    private fun rowCount(table: String): Int = db.query("SELECT COUNT(*) FROM `$table`", null).use {
        it.moveToFirst()
        it.getInt(0)
    }

    private suspend fun export(): JSONObject {
        val file = File(root, "ekspor.json").apply { writeText("x".repeat(100_000)) }
        repository.exportTo(Uri.fromFile(file))
        return JSONObject(file.readText())
    }

    @Test
    fun eksporMemuatSemuaTabelDanPreferensi() = runBlocking {
        fillEveryTable()
        prefs.setThemeMode("DARK")
        prefs.setBudgetNearAlert(false)
        prefs.addEarnedBadge(3)

        val json = export()

        assertEquals("RupiKu", json.getString("app"))
        assertTrue(json.getString("exportedAt").isNotBlank())
        val exported = json.getJSONObject("tables")
        assertEquals(8, tables().size)
        assertEquals(tables().toSet(), exported.keys().asSequence().toSet())
        tables().forEach { assertEquals(it, 1, exported.getJSONArray(it).length()) }
        val transaction = exported.getJSONArray("transactions").getJSONObject(0)
        assertTrue(transaction.has("pocket_id"))
        assertTrue(transaction.isNull("pocket_id"))
        assertEquals("Makan \"siang\"", transaction.getString("note"))
        assertEquals(15_000L, transaction.getLong("amount"))
        assertEquals("0.25", exported.getJSONArray("budgets").getJSONObject(0).get("limit_value"))
        val preferences = json.getJSONObject("preferences")
        assertEquals("DARK", preferences.getString("theme_mode"))
        assertEquals(false, preferences.getBoolean("budget_near_alert"))
        assertEquals("3", preferences.getJSONArray("earned_badges").getString(0))
    }

    /** Menghapus dokumennya juga gagal (bukan URI dokumen); error aslinya yang harus sampai. */
    @Test
    fun eksporGagalMelemparErrorAsli() = runBlocking {
        val uri = Uri.fromFile(File(root, "tidak-ada/ekspor.json"))

        val failure = runCatching { repository.exportTo(uri) }.exceptionOrNull()

        assertTrue(failure is FileNotFoundException)
    }

    @Test
    fun deleteAllMengosongkanTabelPreferensiDanStruk() = runBlocking {
        fillEveryTable()
        prefs.setThemeMode("DARK")
        receiptDir.mkdirs()
        File(receiptDir, "a.jpg").writeText("struk")
        val outside = File(context.filesDir, "lain.txt").apply { writeText("tetap") }

        repository.deleteAll()

        tables().forEach { assertEquals(it, 0, rowCount(it)) }
        assertEquals(UserPreferences(), prefs.preferences.first())
        assertTrue(receiptDir.listFiles().isNullOrEmpty())
        assertTrue(outside.exists())
        assertEquals(1, cancelled)
    }

    @Test
    fun hapusStrukHanyaDiDalamFolderStruk() = runBlocking {
        receiptDir.mkdirs()
        val inside = File(receiptDir, "a.jpg").apply { writeText("a") }
        val outside = File(context.filesDir, "lain.txt").apply { writeText("tetap") }
        val sibling = File(context.filesDir, "receipts-lain").apply { writeText("tetap") }

        receipts.delete(outside.path)
        receipts.delete(sibling.path)
        receipts.delete("${receiptDir.path}/../lain.txt")
        receipts.delete(receiptDir.path)
        receipts.delete("")
        assertTrue(outside.exists() && sibling.exists() && inside.exists())

        receipts.delete(inside.path)
        assertFalse(inside.exists())
        receipts.delete(inside.path)
    }

    @Test
    fun deleteAllTanpaFolderStrukTidakGagal() = runBlocking {
        receipts.deleteAll()
    }
}
