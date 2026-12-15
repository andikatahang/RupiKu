package com.nucleus.rupiku.ui.activity

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.nav.tabArg
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.activityDestination(navController: NavController) {
    composable(Routes.ACTIVITY, arguments = listOf(tabArg())) { entry ->
        val tab = ActivityTab.fromRoute(entry.arguments?.getString("tab"))
        val (state, dispatch) = rememberSampleState(
            {
                ActivityUiState(
                    tab = tab, today = SampleData.today, assets = SampleData.assets,
                    transactions = SampleData.transactions, bills = SampleData.bills,
                    monthlyReport = SampleData.reportMonthly, weeklyReport = SampleData.reportWeekly,
                    streak = SampleData.streak, billsExpanded = tab == ActivityTab.HISTORY,
                )
            },
            ActivityUiState::reduce,
        )
        ProvideAnimatedVisibilityScope(this) {
            ActivityScreen(state, onEvent = { event ->
                when (event) {
                    ActivityEvent.ManageSubscriptionsClicked -> navController.navigate(Routes.SUBSCRIPTION)
                    ActivityEvent.PayTransferFirstClicked -> {
                        dispatch(event)
                        navController.navigate(Routes.transactionForm())
                    }
                    is ActivityEvent.TransactionClicked -> navController.navigate(Routes.transactionForm(event.id))
                    else -> dispatch(event)
                }
            })
        }
    }
}
