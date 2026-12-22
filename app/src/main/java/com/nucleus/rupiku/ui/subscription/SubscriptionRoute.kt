package com.nucleus.rupiku.ui.subscription

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.closeScreen
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope

fun NavGraphBuilder.subscriptionDestination(navController: NavController) {
    composable(Routes.SUBSCRIPTION) { entry ->
        val viewModel = appViewModel { SubscriptionViewModel(it.subscriptions, it.assets, it.categories, it.today) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        ProvideAnimatedVisibilityScope(this) {
            SubscriptionScreen(state, onEvent = { event ->
                if (event == SubscriptionEvent.Back && state.form == null) {
                    navController.closeScreen(entry)
                } else {
                    viewModel.onEvent(event)
                }
            })
        }
    }
}
