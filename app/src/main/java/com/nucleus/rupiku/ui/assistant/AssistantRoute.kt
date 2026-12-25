package com.nucleus.rupiku.ui.assistant

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.closeScreen
import com.nucleus.rupiku.nav.openTransferForm
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope

fun NavGraphBuilder.assistantDestination(navController: NavController) {
    composable(Routes.ASSISTANT) { entry ->
        val viewModel = appViewModel { AssistantViewModel(it.chat, it.userPreferences, it.today, it.assets, it.online) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        ProvideAnimatedVisibilityScope(this) {
            AssistantScreen(state, onEvent = { event ->
                when (event) {
                    AssistantEvent.Back -> navController.closeScreen(entry)
                    AssistantEvent.RecordPurchaseClicked -> navController.navigate(Routes.transactionForm())
                    AssistantEvent.TransferFirstClicked -> navController.openTransferForm()
                    else -> viewModel.onEvent(event)
                }
            })
        }
    }
}
