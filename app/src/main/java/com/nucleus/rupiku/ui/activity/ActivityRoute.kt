package com.nucleus.rupiku.ui.activity

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.tabArg
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.components.SHARED_PANEL_DURATION_MS
import com.nucleus.rupiku.ui.components.fabMorphUnderlyingExit
import com.nucleus.rupiku.ui.components.fabMorphUnderlyingPopEnter
import com.nucleus.rupiku.ui.components.isAddingTransactionRoute
import com.nucleus.rupiku.ui.components.listZoomInPopEnter
import com.nucleus.rupiku.ui.components.listZoomOutExit

fun NavGraphBuilder.activityDestination(
    navController: NavController,
    onReportOpenChange: (Boolean) -> Unit = {},
) {
    composable(
        route = Routes.ACTIVITY,
        arguments = listOf(tabArg()),
        exitTransition = {
            when {
                targetState.isAddingTransactionRoute() -> fabMorphUnderlyingExit()
                targetState.destination.route == Routes.TRANSACTION_FORM &&
                    targetState.arguments?.getLong("transactionId") != Routes.NO_ID -> listZoomOutExit()
                else -> fadeOut(tween(SHARED_PANEL_DURATION_MS))
            }
        },
        popEnterTransition = {
            when {
                initialState.isAddingTransactionRoute() -> fabMorphUnderlyingPopEnter()
                initialState.destination.route == Routes.TRANSACTION_FORM &&
                    initialState.arguments?.getLong("transactionId") != Routes.NO_ID -> listZoomInPopEnter()
                else -> fadeIn(tween(SHARED_PANEL_DURATION_MS))
            }
        },
    ) { entry ->
        val tab = ActivityTab.fromRoute(entry.arguments?.getString("tab"))
        val viewModel = appViewModel {
            ActivityViewModel(tab, it.transactions, it.assets, it.categories, it.today)
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(state.tab) {
            onReportOpenChange(state.tab == ActivityTab.REPORT)
        }
        DisposableEffect(Unit) {
            onDispose { onReportOpenChange(false) }
        }
        ProvideAnimatedVisibilityScope(this) {
            ActivityScreen(state, onEvent = { event ->
                when (event) {
                    is ActivityEvent.TransactionClicked -> navController.navigate(Routes.transactionForm(event.id))
                    else -> viewModel.onEvent(event)
                }
            })
        }
    }
}
