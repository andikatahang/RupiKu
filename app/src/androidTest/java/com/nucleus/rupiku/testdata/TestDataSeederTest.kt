package com.nucleus.rupiku.testdata

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nucleus.rupiku.RupiKuApplication
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.domain.TransactionType
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TestDataSeederTest {
    /** Awal, akhir, dan awal tahun: saat periode bajet baru mulai atau hampir habis. */
    @Test
    fun seedsValidDataWithoutTouchingExistingAssets() = runTest {
        listOf("2026-12-28", "2027-01-01", "2026-03-31", "2026-06-01").map(LocalDate::parse).forEach { today ->
            val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RupiKuDatabase::class.java).build()
            try {
                val own = AssetEntity(name = "BCA", provider = "BCA", source = AssetEntity.SOURCE_BANK, balance = 3_000_000)
                val ownId = db.assetDao().insert(own)

                val count = TestDataSeeder(db).seed(today)

                val all = db.transactionDao().getAll()
                assertEquals(count, all.size)
                assertTrue("$today: $count", count in 40..120)
                assertEquals(TransactionType.entries.toSet(), all.map { it.type }.toSet())
                assertTrue(all.none { it.date > today || it.assetId == ownId || it.toAssetId == ownId })
                assertEquals(own.copy(id = ownId), db.assetDao().getById(ownId))

                val usage = db.budgetDao().observeWithUsage().first()
                val percent = usage.associate { it.budget.name to it.used * 100.0 / it.budget.limitAmount }
                assertTrue("$today: $percent", percent.getValue("Makan harian") < 80)
                assertTrue("$today: $percent", percent.getValue("Jajan minuman") in 80.0..100.0)
                assertTrue("$today: $percent", percent.getValue("Belanja bulanan") > 100)
                assertTrue(usage.filter { it.budget.name in listOf("Gojek", "Gocar") }.all { it.used > 0 })
                assertTrue("$today: $usage", usage.all { !it.budget.finished && today in it.budget.startDate..it.budget.endDate })

                assertEquals(1, db.subscriptionDao().getAll().size)

                val again = runCatching { TestDataSeeder(db).seed(today) }
                assertTrue(again.isFailure)
                assertEquals(count, db.transactionDao().getAll().size)
            } finally {
                db.close()
            }
        }
    }

    /** Mengisi database aplikasi di perangkat; dilewati kecuali dijalankan dengan `-e isiData true`. */
    @Test
    fun fillAppDatabase() = runTest {
        assumeTrue(InstrumentationRegistry.getArguments().getString("isiData") == "true")
        TestDataSeeder(ApplicationProvider.getApplicationContext<RupiKuApplication>().container.database).seed(LocalDate.now())
    }
}
