package com.nucleus.rupiku.data.repository

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.CustomCategoryEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class CategoryRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefsFile = File(context.cacheDir, "category_${UUID.randomUUID()}.preferences_pb")
    private lateinit var db: RupiKuDatabase
    private lateinit var repo: CategoryRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, RupiKuDatabase::class.java).build()
        val prefs = UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = scope) { prefsFile })
        repo = CategoryRepository(db.customCategoryDao(), prefs, Clock.fixed(Instant.ofEpochMilli(1234L), ZoneOffset.UTC))
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        prefsFile.delete()
    }

    private fun assertRejected(name: String, type: TransactionType = TransactionType.EXPENSE) {
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking { repo.add(name, Category.HADIAH, type) }
        }
    }

    @Test
    fun addStoresTrimmedNameWithChosenIconAndType() = runTest {
        val added = repo.add("  Kopi  ", Category.MINUMAN, TransactionType.EXPENSE)

        assertEquals("Kopi", added.label)
        assertEquals(Category.MINUMAN.iconRes, added.iconRes)
        assertEquals(listOf(added), repo.custom.first())
        val stored = db.customCategoryDao().getAll().single()
        assertEquals("Kopi", stored.name)
        assertEquals("minuman", stored.iconKey)
        assertEquals(1234L, stored.createdAt)
        assertEquals("custom_${stored.id}", added.key)
    }

    @Test
    fun duplicateNameIgnoringCaseIsRejected() = runTest {
        repo.add("Kopi", Category.MINUMAN, TransactionType.EXPENSE)

        assertRejected(" kOPI ", TransactionType.INCOME)
        assertRejected("makanan")
        assertRejected("   ")

        assertEquals(1, repo.custom.first().size)
    }

    @Test
    fun transferTypeIsRejected() = runTest {
        assertRejected("Tabungan", TransactionType.TRANSFER)

        assertTrue(repo.custom.first().isEmpty())
    }

    @Test
    fun unknownIconKeyFallsBackToLainnya() = runTest {
        db.customCategoryDao().insert(
            CustomCategoryEntity(name = "Lama", iconKey = "laundry", type = TransactionType.INCOME, createdAt = 0L),
        )

        val category = repo.custom.first().single()

        assertEquals(Category.LAINNYA.iconRes, category.iconRes)
        assertTrue(category.forIncome)
    }

    @Test
    fun orderIsSavedAndResetClearsIt() = runTest {
        repo.saveOrder(listOf("minuman", "makanan"))
        assertEquals(listOf("minuman", "makanan"), repo.order.first())

        repo.saveOrder(emptyList())
        assertTrue(repo.order.first().isEmpty())
    }
}
