package com.nucleus.rupiku.notification

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DailyReminderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefsFile = File(context.cacheDir, "reminder_${UUID.randomUUID()}.preferences_pb")
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val prefs = UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = scope) { prefsFile })
    private val today = LocalDate.of(2026, 12, 14)
    private val zone = ZoneId.of("Asia/Jakarta")

    @After
    fun tearDown() {
        scope.cancel()
        prefsFile.delete()
    }

    /** [daysAgo]: hari-hari pencatatan, dihitung mundur dari hari ini. */
    private fun sentWhen(vararg daysAgo: Long, hour: Int = 19): List<String> = runBlocking {
        val sent = mutableListOf<String>()
        val clock = Clock.fixed(today.atTime(hour, 5).atZone(zone).toInstant(), zone)
        val dates = daysAgo.map { today.minusDays(it) }
        DailyReminderCheck(flowOf(dates), prefs, clock) { _, _, title, text -> sent.add("$title|$text") }.run()
        sent
    }

    @Test
    fun streakMenyalaDanBelumMencatatDiingatkan() = assertEquals(
        listOf("Belum ada catatan hari ini|Catat satu transaksi agar streak 2 harimu tidak padam."),
        sentWhen(3, 2, 1),
    )

    @Test
    fun hariToleransiTetapDiingatkan() = assertEquals(1, sentWhen(4, 3, 2).size)

    @Test
    fun sudahMencatatAtauStreakPadamTidakDiingatkan() {
        assertEquals(emptyList<String>(), sentWhen(2, 1, 0))
        assertEquals(emptyList<String>(), sentWhen(5, 4, 3))
        assertEquals(emptyList<String>(), sentWhen(1))
    }

    @Test
    fun workerYangTertundaLewatTengahMalamTidakMengirim() =
        assertEquals(emptyList<String>(), sentWhen(3, 2, 1, hour = 1))

    @Test
    fun toggleMatiTidakMengirim() {
        runBlocking { prefs.setDailyReminder(false) }
        assertEquals(emptyList<String>(), sentWhen(3, 2, 1))
    }
}
