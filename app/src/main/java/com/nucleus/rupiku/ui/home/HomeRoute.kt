package com.nucleus.rupiku.ui.home

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.nav.BottomTab
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.navigateToTab
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleAssetStore
import com.nucleus.rupiku.ui.sample.SampleBudgetStore
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.homeDestination(navController: NavController) {
    composable(Routes.HOME) {
        val liveAssets = SampleAssetStore.assets.toList()
        val liveBudgets = SampleBudgetStore.active.toList()
        val (rawState, dispatch) = rememberSampleState(
            {
                HomeUiState(
                    user = SampleData.user, today = SampleData.today, assets = liveAssets,
                    budgets = liveBudgets, bills = SampleData.bills,
                )
            },
            HomeUiState::reduce,
        )
        val state = rawState.copy(assets = liveAssets, budgets = liveBudgets)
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
                        dispatch(event)
                        navController.navigate(Routes.transactionForm())
                    }
                    else -> dispatch(event)
                }
            })
        }
    }
}
