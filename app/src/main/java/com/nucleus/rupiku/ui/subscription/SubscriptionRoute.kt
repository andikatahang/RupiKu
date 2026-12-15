package com.nucleus.rupiku.ui.subscription

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.subscriptionDestination(navController: NavController) {
    composable(Routes.SUBSCRIPTION) {
        val (state, dispatch) = rememberSampleState(
            { SubscriptionUiState(today = SampleData.today, bills = SampleData.bills, assets = SampleData.assets) },
            SubscriptionUiState::reduce,
        )
        ProvideAnimatedVisibilityScope(this) {
            SubscriptionScreen(state, onEvent = { event ->
                if (event == SubscriptionEvent.Back && state.form == null) navController.popBackStack() else dispatch(event)
            })
        }
    }
}
