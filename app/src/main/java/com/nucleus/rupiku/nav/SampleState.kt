package com.nucleus.rupiku.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Pemegang state contoh untuk Fase 1–3: menyimpan UiState dan menerapkan reducer murni layar.
 * shortcut: state hilang saat proses mati; diganti ViewModel di Fase 4.
 */
@Composable
fun <S, E> rememberSampleState(initial: () -> S, reduce: S.(E) -> S): Pair<S, (E) -> Unit> {
    var state by remember { mutableStateOf(initial()) }
    return state to { event: E -> state = state.reduce(event) }
}
