package com.nucleus.rupiku.ui.more

import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.AuthRepository
import com.nucleus.rupiku.data.repository.AuthUser
import com.nucleus.rupiku.data.repository.UserDataRepository
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.assistant.accessLabel
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeAuthRepository
import com.nucleus.rupiku.ui.testing.FakeTransactionRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import com.nucleus.rupiku.ui.theme.AppThemeMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId

class MoreViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val today = MutableStateFlow(LocalDate.of(2026, 12, 22))
    private val auth = FakeAuthRepository().apply { user.value = AuthUser("Budi", "budi@example.com") }
    private val transactions = FakeTransactionRepository()
    private val assets = FakeAssetRepository()

    private val store = object : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        var failure: Exception? = null

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            failure?.let { throw it }
            return transform(data.value).also { data.value = it }
        }
    }
    private val prefs = UserPreferencesRepository(store)

    private val userData = object : UserDataRepository {
        val calls = mutableListOf<String>()
        var failure: Exception? = null
        var gate: CompletableDeferred<Unit>? = null
        var onDelete: suspend () -> Unit = {}

        override suspend fun exportTo(uri: Uri) = error("diuji di instrumented test")

        override suspend fun deleteAll() {
            calls += "deleteAll, signOut=${auth.signOutCount}"
            gate?.await()
            failure?.let { throw it }
            onDelete()
        }
    }

    private fun viewModel(repo: AuthRepository = auth) = MoreViewModel(repo, prefs, transactions, userData, today, assets)

    private fun MoreViewModel.state() = uiState.value

    @Test
    fun `profil diambil dari akun yang login`() {
        assertEquals("budi@example.com", viewModel().state().user.email)
    }

    @Test
    fun `toggle dan tema tersimpan lalu terbaca kembali`() {
        val vm = viewModel()

        vm.onEvent(MoreEvent.BudgetNearToggled(false))
        vm.onEvent(MoreEvent.BudgetOverToggled(false))
        vm.onEvent(MoreEvent.ReminderToggled(false))
        vm.onEvent(MoreEvent.ThemeModeSelected(AppThemeMode.DARK))

        val saved = runBlocking { prefs.preferences.first() }
        assertFalse(saved.budgetNearAlert)
        assertFalse(saved.budgetOverAlert)
        assertFalse(saved.dailyReminder)
        assertEquals("DARK", saved.themeMode)

        val reread = viewModel().state()
        assertFalse(reread.budgetNearAlert)
        assertFalse(reread.budgetOverAlert)
        assertFalse(reread.dailyReminder)
        assertEquals(AppThemeMode.DARK, reread.themeMode)
    }

    @Test
    fun `izin HP ditolak menampilkan petunjuk tanpa mengubah pilihan`() {
        val vm = viewModel()

        vm.onEvent(MoreEvent.NotificationsChecked(false))
        vm.onEvent(MoreEvent.NotificationsDenied)

        assertFalse(vm.state().notificationsAllowed)
        assertEquals("Nyalakan notifikasi RupiKu di Pengaturan HP dulu.", vm.state().message)
        assertTrue(runBlocking { prefs.preferences.first() }.dailyReminder)
    }

    @Test
    fun `izin aset Tanya RupiKu bisa diubah dari Lainnya`() {
        val bca = runBlocking { assets.addAsset("BCA", "BCA", "BANK", 100) }
        val gopay = runBlocking { assets.addAsset("GoPay", "GoPay", "EWALLET", 50) }
        val vm = viewModel()
        assertEquals("Belum diatur", accessLabel(vm.state().assets, vm.state().allowedAssets))

        vm.onEvent(MoreEvent.AccessClicked)
        vm.onEvent(MoreEvent.AccessChanged(setOf(bca, gopay)))
        vm.onEvent(MoreEvent.AccessClosed)
        assertNull(vm.state().accessDraft)
        assertNull(runBlocking { prefs.preferences.first() }.chatAssetIds)

        vm.onEvent(MoreEvent.AccessClicked)
        vm.onEvent(MoreEvent.AccessChanged(setOf(bca)))
        vm.onEvent(MoreEvent.AccessSaved)

        assertNull(vm.state().accessDraft)
        assertEquals(setOf(bca), runBlocking { prefs.preferences.first() }.chatAssetIds)
        assertEquals("1 dari 2 aset diizinkan", accessLabel(vm.state().assets, vm.state().allowedAssets))
    }

    @Test
    fun `gagal menyimpan izin aset menampilkan pesan dan izin lama tetap`() {
        val vm = viewModel()
        store.failure = IOException()

        vm.onEvent(MoreEvent.AccessClicked)
        vm.onEvent(MoreEvent.AccessSaved)

        assertNull(vm.state().allowedAssets)
        assertEquals("Pengaturan belum tersimpan. Coba lagi.", vm.state().message)
    }

    @Test
    fun `tema tidak dikenal menjadi sistem`() {
        assertEquals(AppThemeMode.SYSTEM, themeModeOf("UNGU"))
        assertEquals(AppThemeMode.SYSTEM, themeModeOf(null))
        assertEquals(AppThemeMode.LIGHT, themeModeOf("LIGHT"))
    }

    @Test
    fun `gagal menyimpan pengaturan menampilkan pesan dan nilai lama tetap`() {
        val vm = viewModel()
        store.failure = IOException()

        vm.onEvent(MoreEvent.ReminderToggled(false))

        assertTrue(vm.state().dailyReminder)
        assertEquals("Pengaturan belum tersimpan. Coba lagi.", vm.state().message)
        vm.onEvent(MoreEvent.MessageShown)
        assertNull(vm.state().message)
    }

    @Test
    fun `streak mengikuti tanggal pencatatan`() {
        val vm = viewModel()
        assertEquals(0, vm.state().streak.days)

        transactions.transactions.value = listOf(recordedOn(1, today.value.minusDays(1)), recordedOn(2, today.value))

        assertEquals(1, vm.state().streak.days)
        assertTrue(vm.state().streak.recordedToday)
    }

    @Test
    fun `badge baru disimpan agar tidak hilang saat transaksi dihapus`() {
        transactions.transactions.value = (0L..3L).map { offset ->
            val recordedAt = today.value.minusDays(offset).atTime(12, 0).atZone(ZoneId.systemDefault())
            TransactionEntity(
                id = offset + 1,
                type = TransactionType.EXPENSE,
                amount = 1_000,
                date = today.value,
                recordedAt = recordedAt.toInstant().toEpochMilli(),
                note = "",
                category = "makanan",
                assetId = 1,
            )
        }

        viewModel()

        assertEquals(setOf(3), runBlocking { prefs.preferences.first() }.earnedBadges)
    }

    @Test
    fun `badge tidak ditulis ulang saat semua data dihapus`() {
        // Transaksi masih ada: meniru Room yang belum memancarkan daftar kosong.
        transactions.transactions.value = (0L..3L).map { recordedOn(it + 1, today.value.minusDays(it)) }
        userData.onDelete = { prefs.clearAll() }
        val vm = viewModel()

        vm.onEvent(MoreEvent.DeleteConfirmed)

        assertEquals(emptySet<Int>(), runBlocking { prefs.preferences.first() }.earnedBadges)
    }

    @Test
    fun `hapus data memanggil deleteAll lalu signOut`() {
        val vm = viewModel()
        vm.onEvent(MoreEvent.DeleteAllClicked)

        vm.onEvent(MoreEvent.DeleteConfirmed)

        assertEquals(listOf("deleteAll, signOut=0"), userData.calls)
        assertEquals(1, auth.signOutCount)
        assertFalse(vm.state().confirmDelete)
    }

    @Test
    fun `hapus gagal membuat pengguna tetap login`() {
        val vm = viewModel()
        userData.failure = IOException()

        vm.onEvent(MoreEvent.DeleteConfirmed)

        assertEquals(0, auth.signOutCount)
        assertEquals("Data belum terhapus. Coba lagi.", vm.state().message)
    }

    @Test
    fun `keluar gagal setelah data terhapus bisa dicoba lagi`() {
        val vm = viewModel()
        auth.failure = IOException()

        vm.onEvent(MoreEvent.DeleteConfirmed)

        assertEquals("Data sudah terhapus, tetapi belum bisa keluar. Coba keluar lagi.", vm.state().message)

        auth.failure = null
        vm.onEvent(MoreEvent.LogoutConfirmed)

        assertEquals(1, auth.signOutCount)
        assertEquals(1, userData.calls.size)
    }

    @Test
    fun `ketukan kedua selama hapus diabaikan`() {
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>().also { userData.gate = it }
        var exported = false

        vm.onEvent(MoreEvent.DeleteConfirmed)
        vm.onEvent(MoreEvent.DeleteConfirmed)
        vm.onEvent(MoreEvent.LogoutConfirmed)
        vm.export { exported = true }

        assertEquals(1, userData.calls.size)
        assertEquals(0, auth.signOutCount)
        assertFalse(exported)

        gate.complete(Unit)
        assertEquals(1, auth.signOutCount)
    }

    @Test
    fun `keluar tidak menghapus data`() {
        val vm = viewModel()
        vm.onEvent(MoreEvent.LogoutClicked)

        vm.onEvent(MoreEvent.LogoutConfirmed)

        assertEquals(1, auth.signOutCount)
        assertTrue(userData.calls.isEmpty())
        assertFalse(vm.state().confirmLogout)
    }

    @Test
    fun `keluar gagal menampilkan pesan`() {
        val vm = viewModel()
        auth.failure = IOException()

        vm.onEvent(MoreEvent.LogoutConfirmed)

        assertEquals(0, auth.signOutCount)
        assertEquals("Belum berhasil keluar. Coba lagi.", vm.state().message)
    }

    @Test
    fun `ekspor berhasil dan gagal memberi pesan`() {
        val vm = viewModel()

        vm.export {}
        assertEquals("Data berhasil diekspor.", vm.state().message)

        vm.export { throw IOException() }
        assertEquals("Data belum terekspor. Coba lagi.", vm.state().message)
    }

    @Test
    fun `nama file ekspor memakai tanggal hari ini`() {
        assertEquals("rupiku-2026-12-22.json", viewModel().exportFileName())
    }

    private fun recordedOn(id: Long, date: LocalDate) = TransactionEntity(
        id = id,
        type = TransactionType.EXPENSE,
        amount = 1,
        date = date,
        recordedAt = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        note = "",
        category = "makanan",
        assetId = 1,
    )
}
