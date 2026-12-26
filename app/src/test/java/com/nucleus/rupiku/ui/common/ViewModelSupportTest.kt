package com.nucleus.rupiku.ui.common

import androidx.lifecycle.ViewModel
import com.nucleus.rupiku.data.balance.InsufficientBalanceException
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.PocketUi
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ViewModelSupportTest {
    @get:Rule
    val main = MainDispatcherRule()

    private class TestViewModel : ViewModel()

    private fun statusesOf(block: suspend () -> Unit): List<Pair<SaveMorphStatus, String?>> {
        val seen = mutableListOf<Pair<SaveMorphStatus, String?>>()
        TestViewModel().launchSave({ "Gagal" }, { s, m -> seen += s to m }, block)
        return seen
    }

    @Test
    fun `gagal simpan memberi status error dan pesan`() = runTest {
        val seen = statusesOf { error("rusak") }
        assertEquals(listOf(SaveMorphStatus.LOADING to null, SaveMorphStatus.ERROR to "Gagal"), seen)
    }

    @Test
    fun `sukses simpan memberi status success`() = runTest {
        assertEquals(listOf(SaveMorphStatus.LOADING to null, SaveMorphStatus.SUCCESS to null), statusesOf {})
    }

    @Test
    fun `pembatalan tidak dianggap gagal simpan`() = runTest {
        val seen = statusesOf { throw CancellationException() }
        assertEquals(listOf(SaveMorphStatus.LOADING to null), seen)
    }

    @Test
    fun `collectInto meneruskan data lalu kegagalan`() = runTest {
        val seen = mutableListOf<String>()
        TestViewModel().collectInto(
            flow {
                emit("data")
                error("rusak")
            },
            onError = { seen += "gagal" },
            onData = { seen += it },
        )
        assertEquals(listOf("data", "gagal"), seen)
    }

    @Test
    fun `gagal memetakan data diteruskan ke onError`() = runTest {
        var failures = 0
        TestViewModel().collectInto(flow { emit("data") }, onError = { failures++ }) { error("rusak") }
        assertEquals(1, failures)
    }

    @Test
    fun `pembatalan saat memetakan tidak dianggap gagal`() = runTest {
        var failures = 0
        TestViewModel().collectInto(flow { emit("data") }, onError = { failures++ }) { throw CancellationException() }
        assertEquals(0, failures)
    }

    @Test
    fun `saldo kurang menyebut kantong dan kekurangannya`() {
        val assets = listOf(AssetUi(1, "BCA", AssetSource.BANK, 50_000, listOf(PocketUi(2, "Jajan", 10_000))))
        assertEquals(
            "Saldo BCA · Jajan kurang Rp15.000. Pilih kantong lain atau pindah dana dulu.",
            saveErrorMessage(InsufficientBalanceException(FundSource(1, 2), 15_000), assets, "Gagal"),
        )
        assertEquals("Gagal", saveErrorMessage(IllegalStateException("rahasia"), assets, "Gagal"))
    }
}
