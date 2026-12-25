package com.nucleus.rupiku.data.prefs

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class UserPreferencesRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepository(scope: TestScope): UserPreferencesRepository {
        val file = File(tempFolder.newFolder(), "test_rupiku_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        return UserPreferencesRepository(dataStore)
    }

    @Test
    fun defaultsMatchSpec() = runTest {
        val repo = createRepository(TestScope(UnconfinedTestDispatcher(testScheduler)))
        val prefs = repo.preferences.first()
        assertNull(prefs.chatQuotaDate)
        assertEquals(0, prefs.chatQuotaCount)
        assertEquals(0, prefs.streakDays)
        assertNull(prefs.streakLastDate)
        assertTrue(prefs.earnedBadges.isEmpty())
        assertTrue(prefs.budgetNearAlert)
        assertTrue(prefs.budgetOverAlert)
        assertTrue(prefs.dailyReminder)
        assertNull(prefs.smartInputDate)
        assertEquals(0, prefs.smartInputCount)
        assertTrue(prefs.categoryOrder.isEmpty())
        assertEquals(0, repo.getBudgetAlertLevel(1L, LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun chatQuotaIncrementsSameDayAndResetsOnNextDay() = runTest {
        val repo = createRepository(TestScope(UnconfinedTestDispatcher(testScheduler)))
        val day1 = LocalDate.of(2026, 12, 21)
        val day2 = LocalDate.of(2026, 12, 22)

        assertEquals(0, repo.getChatQuotaCount(day1))
        assertEquals(1, repo.incrementChatQuota(day1))
        assertEquals(2, repo.incrementChatQuota(day1))
        assertEquals(2, repo.getChatQuotaCount(day1))

        assertEquals(0, repo.getChatQuotaCount(day2))
        assertEquals(1, repo.incrementChatQuota(day2))
        assertEquals(day2, repo.preferences.first().chatQuotaDate)
    }

    @Test
    fun smartInputQuotaResetsOnNextDayAndIsSeparateFromChatQuota() = runTest {
        val repo = createRepository(TestScope(UnconfinedTestDispatcher(testScheduler)))
        val day1 = LocalDate.of(2026, 12, 21)
        val day2 = LocalDate.of(2026, 12, 22)

        assertEquals(1, repo.incrementSmartInput(day1))
        assertEquals(2, repo.incrementSmartInput(day1))
        assertEquals(2, repo.getSmartInputCount(day1))
        assertEquals(0, repo.getChatQuotaCount(day1))

        assertEquals(0, repo.getSmartInputCount(day2))
        assertEquals(1, repo.incrementSmartInput(day2))
        assertEquals(day2, repo.preferences.first().smartInputDate)
    }

    @Test
    fun categoryOrderIsKeptAndEmptyListRestoresDefault() = runTest {
        val repo = createRepository(TestScope(UnconfinedTestDispatcher(testScheduler)))
        val order = listOf("minuman", "custom_1", "makanan")

        repo.setCategoryOrder(order)
        assertEquals(order, repo.preferences.first().categoryOrder)

        repo.setCategoryOrder(emptyList())
        assertTrue(repo.preferences.first().categoryOrder.isEmpty())
    }

    @Test
    fun streakAndBadgesPersistIdempotently() = runTest {
        val repo = createRepository(TestScope(UnconfinedTestDispatcher(testScheduler)))
        val date = LocalDate.of(2026, 12, 21)

        repo.setStreak(7, date)
        repo.addEarnedBadge(3)
        repo.addEarnedBadge(7)
        repo.addEarnedBadge(7)

        val prefs = repo.preferences.first()
        assertEquals(7, prefs.streakDays)
        assertEquals(date, prefs.streakLastDate)
        assertEquals(setOf(3, 7), prefs.earnedBadges)
    }

    @Test
    fun notificationTogglesAreIndependent() = runTest {
        val repo = createRepository(TestScope(UnconfinedTestDispatcher(testScheduler)))

        repo.setBudgetNearAlert(false)
        repo.setDailyReminder(false)

        val prefs = repo.preferences.first()
        assertFalse(prefs.budgetNearAlert)
        assertTrue(prefs.budgetOverAlert)
        assertFalse(prefs.dailyReminder)
    }

    @Test
    fun budgetAlertLevelsAreScopedByBudgetIdAndStartDate() = runTest {
        val repo = createRepository(TestScope(UnconfinedTestDispatcher(testScheduler)))
        val dec = LocalDate.of(2026, 12, 1)
        val jan = LocalDate.of(2027, 1, 1)

        repo.setBudgetAlertLevel(1L, dec, 80)
        repo.setBudgetAlertLevel(2L, dec, 100)
        repo.setBudgetAlertLevel(1L, jan, 80)

        assertEquals(80, repo.getBudgetAlertLevel(1L, dec))
        assertEquals(100, repo.getBudgetAlertLevel(2L, dec))
        assertEquals(80, repo.getBudgetAlertLevel(1L, jan))
        assertEquals(0, repo.getBudgetAlertLevel(2L, jan))
    }

    @Test
    fun clearAllResetsEverythingToDefault() = runTest {
        val repo = createRepository(TestScope(UnconfinedTestDispatcher(testScheduler)))
        val today = LocalDate.of(2026, 12, 21)

        repo.incrementChatQuota(today)
        repo.setStreak(5, today)
        repo.addEarnedBadge(3)
        repo.setBudgetNearAlert(false)
        repo.setBudgetAlertLevel(1L, today, 100)

        repo.incrementSmartInput(today)
        repo.setCategoryOrder(listOf("minuman"))

        repo.clearAll()

        val prefs = repo.preferences.first()
        assertNull(prefs.chatQuotaDate)
        assertEquals(0, prefs.chatQuotaCount)
        assertEquals(0, prefs.streakDays)
        assertNull(prefs.streakLastDate)
        assertTrue(prefs.earnedBadges.isEmpty())
        assertTrue(prefs.budgetNearAlert)
        assertEquals(0, prefs.smartInputCount)
        assertTrue(prefs.categoryOrder.isEmpty())
        assertEquals(0, repo.getBudgetAlertLevel(1L, today))
    }

    @Test
    fun `permintaan izin notifikasi tercatat`() = runTest {
        val repo = createRepository(TestScope(UnconfinedTestDispatcher(testScheduler)))
        assertFalse(repo.preferences.first().notificationAsked)
        repo.setNotificationAsked()
        assertTrue(repo.preferences.first().notificationAsked)
    }

    @Test
    fun `mode tema tersimpan dan hilang setelah clearAll`() = runTest {
        val repository = createRepository(TestScope(UnconfinedTestDispatcher(testScheduler)))
        repository.setThemeMode("DARK")
        assertEquals("DARK", repository.preferences.first().themeMode)
        repository.clearAll()
        assertNull(repository.preferences.first().themeMode)
    }
}
