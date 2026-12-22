package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Di layar dengan navigasi bawah, [modifier] perlu menambah jarak setinggi bilahnya. */
@Composable
fun MessageSnackbar(message: String?, onShown: () -> Unit, modifier: Modifier = Modifier) {
    val host = remember { SnackbarHostState() }
    val latestOnShown by rememberUpdatedState(onShown)
    LaunchedEffect(message) {
        if (message != null) {
            host.showSnackbar(message)
            latestOnShown()
        }
    }
    SnackbarHost(host, modifier.navigationBarsPadding().padding(RupiKuTokens.Space.Lg))
}
