package com.nucleus.rupiku.data.prefs

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class StreakBadgesTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 25)
    private val clock = Clock.fixed(today.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)

    private fun lastDays(count: Long) = (0 until count).map { today.minusDays(it) }

    private fun badgesAfterEach(vararg recorded: List<LocalDate>, onStep: suspend (UserPreferencesRepository) -> Unit = {}) =
        mutableListOf<Set<Int>>().also { seen ->
            runTest {
                val scope = TestScope(UnconfinedTestDispatcher(testScheduler))
                val file = File(tempFolder.newFolder(), "badges.preferences_pb")
                val prefs = UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = scope) { file })
                val dates = MutableStateFlow(emptyList<LocalDate>())
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { saveStreakBadges(dates, prefs, clock) }
                recorded.forEach {
                    dates.value = it
                    testScheduler.advanceUntilIdle()
                    seen += prefs.preferences.first().earnedBadges
                    onStep(prefs)
                }
            }
        }

    @Test
    fun `badge tersimpan begitu streak mencapai batas dan tetap ada saat transaksi dihapus`() {
        // Hari pertama belum menyala, jadi streak 3 butuh 4 hari pencatatan.
        assertEquals(
            listOf(emptySet(), setOf(3), setOf(3, 7), setOf(3, 7)),
            badgesAfterEach(lastDays(3), lastDays(4), lastDays(8), emptyList()),
        )
    }

    @Test
    fun `badge tidak kembali setelah semua data dihapus`() {
        val seen = badgesAfterEach(lastDays(4), emptyList(), lastDays(1)) { it.clearAll() }

        assertEquals(listOf(setOf(3), emptySet(), emptySet()), seen)
    }
}
