package com.nucleus.rupiku.ui.home

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.nav.BottomTab
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.navigateToTab
import com.nucleus.rupiku.nav.openTransferForm
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope

fun NavGraphBuilder.homeDestination(navController: NavController) {
    composable(Routes.HOME) {
        val viewModel = appViewModel {
            HomeViewModel(it.auth, it.assets, it.budgets, it.subscriptions, it.transactions, it.categories, it.today)
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        ProvideAnimatedVisibilityScope(this) {
            HomeScreen(state, onEvent = { event ->
                when (event) {
                    HomeEvent.AssistantClicked -> navController.navigate(Routes.ASSISTANT)
                    HomeEvent.BudgetClicked -> navController.navigateToTab(BottomTab.BUDGET)
                    HomeEvent.AddAssetClicked -> navController.navigate(Routes.ADD_ASSET)
                    is HomeEvent.AssetClicked -> navController.navigate(Routes.asset(event.assetId))
                    HomeEvent.ManageSubscriptionsClicked -> navController.navigate(Routes.SUBSCRIPTION)
                    HomeEvent.ReportClicked -> navController.navigate(Routes.activity(ActivityTab.REPORT)) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                    }
                    HomeEvent.PayTransferFirstClicked -> {
                        viewModel.onEvent(event)
                        navController.openTransferForm()
                    }
                    else -> viewModel.onEvent(event)
                }
            })
        }
    }
}
