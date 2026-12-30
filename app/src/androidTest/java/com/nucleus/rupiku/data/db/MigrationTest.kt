package com.nucleus.rupiku.data.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nucleus.rupiku.data.balance.BalanceLedger
import com.nucleus.rupiku.data.repository.RoomAssetRepository
import com.nucleus.rupiku.data.repository.RoomBudgetRepository
import com.nucleus.rupiku.domain.budget.LimitType
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Tanpa MigrationTestHelper: versi kotlinx.serialization-nya bentrok dengan Firebase. Room sendiri memvalidasi skema saat dibuka. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @After
    fun tearDown() {
        context.deleteDatabase(NAME)
    }

    @Test
    fun migration1To2KeepsDataAndLinksOnlyUnambiguousBudgets() {
        createDatabase(version = 1) { db ->
            db.execSQL("INSERT INTO assets VALUES (1, 'BCA', 'BCA', 'BANK', 900000)")
            db.budget(1, "Gocar", "transportasi")
            db.budget(2, "Gojek", "transportasi")
            db.budget(3, "Makan", "makanan")
            db.expense(1, "transportasi", "2026-12-05")
            db.expense(2, "makanan", "2026-12-05")
            db.expense(3, "makanan", "2026-11-30")
            db.expense(4, "hiburan", "2026-12-05")
            db.expense(5, "makanan", "2026-12-05", type = "INCOME")
        }

        val room = Room.databaseBuilder(context, RupiKuDatabase::class.java, NAME).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
        try {
            val db = room.openHelper.writableDatabase
            val links = db.query("SELECT id, budget_id, amount FROM transactions ORDER BY id").use { c ->
                buildList { while (c.moveToNext()) add(Triple(c.getLong(0), if (c.isNull(1)) null else c.getLong(1), c.getLong(2))) }
            }
            assertEquals(listOf(null, 3L, null, null, null), links.map { it.second })
            assertEquals(List(5) { 20_000L }, links.map { it.third })
            db.query("SELECT balance FROM assets").use { c ->
                c.moveToFirst()
                assertEquals(900_000L, c.getLong(0))
            }
        } finally {
            room.close()
        }
    }

    @Test
    fun migration2To3DetachesSourcesAndRevivesFinishedBudgets() {
        createDatabase(version = 2) { db ->
            db.execSQL("INSERT INTO assets VALUES (1, 'BCA', 'BCA', 'BANK', 900000)")
            db.execSQL("INSERT INTO pockets (id, asset_id, name, balance) VALUES (1, 1, 'Utama', 500000)")
            db.budget(1, "Lama", "makanan")
            db.budget(2, "Persen", "minuman")
            db.execSQL("UPDATE budgets SET finished = 1, repeat = 0, start_date = '2026-11-01', end_date = '2026-11-30' WHERE id = 1")
            db.execSQL("UPDATE budgets SET source_asset_id = 1, source_pocket_id = 1, limit_type = 'VALUE', limit_value = '0.25' WHERE id = 2")
        }

        val room = Room.databaseBuilder(context, RupiKuDatabase::class.java, NAME).addMigrations(MIGRATION_2_3).build()
        try {
            val budgets = runBlocking {
                RoomBudgetRepository(room, RoomAssetRepository(room, BalanceLedger(room))).refreshPeriods(LocalDate.of(2026, 12, 30))
                room.budgetDao().getAll()
            }
            assertEquals(listOf("Lama", "Persen"), budgets.map { it.name })
            budgets.forEach {
                assertEquals(listOf(null, null, LimitType.RUPIAH, 100_000L), listOf(it.sourceAssetId, it.sourcePocketId, it.limitType, it.limitValue.toLong()))
                assertEquals(listOf(true, false), listOf(it.repeat, it.finished))
                assertEquals(LocalDate.of(2026, 12, 1)..LocalDate.of(2026, 12, 31), it.startDate..it.endDate)
            }
        } finally {
            room.close()
        }
    }

    /** Membuat database dari `schemas/<version>.json`, sama seperti yang terpasang di HP pengguna. */
    private fun createDatabase(version: Int, fill: (SupportSQLiteDatabase) -> Unit) {
        context.deleteDatabase(NAME)
        val schema = InstrumentationRegistry.getInstrumentation().context.assets
            .open("${RupiKuDatabase::class.java.name}/$version.json").bufferedReader().use { JSONObject(it.readText()) }
            .getJSONObject("database")
        val callback = object : SupportSQLiteOpenHelper.Callback(version) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                val entities = schema.getJSONArray("entities")
                for (i in 0 until entities.length()) {
                    val entity = entities.getJSONObject(i)
                    val table = entity.getString("tableName")
                    db.execSQL(entity.getString("createSql").replace(TABLE_NAME, table))
                    val indices = entity.optJSONArray("indices") ?: continue
                    for (j in 0 until indices.length()) {
                        db.execSQL(indices.getJSONObject(j).getString("createSql").replace(TABLE_NAME, table))
                    }
                }
                val setup = schema.getJSONArray("setupQueries")
                for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context).name(NAME).callback(callback).build()
        FrameworkSQLiteOpenHelperFactory().create(config).use { fill(it.writableDatabase) }
    }

    private fun SupportSQLiteDatabase.budget(id: Int, name: String, category: String) = execSQL(
        "INSERT INTO budgets (id, name, category, limit_type, limit_value, limit_amount, period, repeat, daily_mode, " +
            "finished, start_date, end_date) VALUES ($id, '$name', '$category', 'RUPIAH', '100000', 100000, 'MONTHLY', " +
            "1, 0, 0, '2026-12-01', '2026-12-31')",
    )

    private fun SupportSQLiteDatabase.expense(id: Int, category: String, date: String, type: String = "EXPENSE") = execSQL(
        "INSERT INTO transactions (id, type, amount, date, recorded_at, note, category, asset_id, input_source) " +
            "VALUES ($id, '$type', 20000, '$date', 0, '', '$category', 1, 'MANUAL')",
    )

    private companion object {
        const val NAME = "migration-test.db"
        const val TABLE_NAME = "\${TABLE_NAME}"
    }
}
