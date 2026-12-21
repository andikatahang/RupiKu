package com.nucleus.rupiku.ui.assistant

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.assistantDestination(navController: NavController) {
    composable(Routes.ASSISTANT) {
        val (state, dispatch) = rememberSampleState(
            { AssistantUiState(messages = SampleData.chat, quotaUsed = 17) },
            AssistantUiState::reduce,
        )
        ProvideAnimatedVisibilityScope(this) {
            AssistantScreen(state, onEvent = { event ->
                when (event) {
                    AssistantEvent.Back -> navController.popBackStack()
                    AssistantEvent.RecordPurchaseClicked, AssistantEvent.TransferFirstClicked -> navController.navigate(Routes.transactionForm())
                    else -> dispatch(event)
                }
            })
        }
    }
}
