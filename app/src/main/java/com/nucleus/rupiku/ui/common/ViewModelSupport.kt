package com.nucleus.rupiku.ui.common

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nucleus.rupiku.AppContainer
import com.nucleus.rupiku.RupiKuApplication
import com.nucleus.rupiku.data.balance.InsufficientBalanceException
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.labelOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.util.logging.Logger

/** Durasi loading minimal sebelum transisi morph berhasil/gagal agar animasi terasa mantap; 0L di unit test sinkron. */
internal var minMorphLoadingMs: Long = 1_000L

/** Jeda singkat setelah morph berhasil/gagal pada pop-up suara sebelum menutup atau kembali ke ulangi. */
internal var voiceSuccessHoldMs: Long = 620L
internal var voiceErrorHoldMs: Long = 900L

internal suspend fun awaitMinDuration(startNanos: Long, minDurationMs: Long = minMorphLoadingMs) {
    if (minDurationMs <= 0L) return
    val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L
    val remaining = minDurationMs - elapsedMs
    if (remaining > 0L) delay(remaining)
}

@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer) -> VM): VM =
    viewModel(
        factory = viewModelFactory {
            initializer { create((checkNotNull(this[APPLICATION_KEY]) as RupiKuApplication).container) }
        },
    )

/** Mengamati [flow]; kegagalan baca dicatat jenisnya lalu diteruskan ke [onError]. */
fun <T> ViewModel.collectInto(flow: Flow<T>, onError: () -> Unit, onData: (T) -> Unit): Job =
    viewModelScope.launch {
        // onEach sebelum catch: pemetaan yang melempar di onData juga masuk onError.
        flow.onEach { onData(it) }.catch { e ->
            if (e is CancellationException) throw e
            logFailure(e)
            onError()
        }.collect()
    }

/** LOADING dipasang sebelum launch, jadi ketukan kedua sudah melihat status sibuk. */
fun ViewModel.launchSave(
    errorMessage: (Exception) -> String,
    onStatus: (SaveMorphStatus, String?) -> Unit,
    block: suspend () -> Unit,
): Job {
    onStatus(SaveMorphStatus.LOADING, null)
    val startNanos = System.nanoTime()
    return viewModelScope.launch {
        try {
            block()
            awaitMinDuration(startNanos)
            onStatus(SaveMorphStatus.SUCCESS, null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFailure(e)
            awaitMinDuration(startNanos)
            onStatus(SaveMorphStatus.ERROR, errorMessage(e))
        }
    }
}

/** Hanya jenis errornya: pesan exception bisa memuat data pengguna. */
internal fun logFailure(e: Throwable) =
    Logger.getLogger("RupiKu").warning("Operasi gagal: ${e.javaClass.simpleName}")

/** Saldo kurang menyebut kantong dan kekurangannya; error lain memakai [fallback]. */
fun saveErrorMessage(
    e: Exception,
    assets: List<AssetUi>,
    fallback: String,
    advice: String = "Pilih kantong lain atau pindah dana dulu.",
): String =
    if (e is InsufficientBalanceException) {
        "Saldo ${assets.labelOf(e.source)} kurang ${e.shortfall.toRupiah()}. $advice"
    } else {
        fallback
    }
