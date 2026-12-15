package com.nucleus.rupiku.ui.home

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.nav.BottomTab
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.navigateToTab
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.homeDestination(navController: NavController) {
    composable(Routes.HOME) {
        val state = HomeUiState(
            user = SampleData.user, today = SampleData.today, assets = SampleData.assets,
            budgets = SampleData.budgets, bills = SampleData.bills,
        )
        ProvideAnimatedVisibilityScope(this) {
            HomeScreen(state, onEvent = { event ->
                when (event) {
                    HomeEvent.AssistantClicked -> navController.navigate(Routes.ASSISTANT)
                    HomeEvent.BudgetClicked -> navController.navigateToTab(BottomTab.BUDGET)
                    HomeEvent.AddAssetClicked -> navController.navigate(Routes.ADD_ASSET)
                    is HomeEvent.AssetClicked -> navController.navigate(Routes.asset(event.assetId))
                    HomeEvent.BillsClicked -> navController.navigate(Routes.activity(ActivityTab.HISTORY))
                }
            })
        }
    }
}
