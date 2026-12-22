package com.nucleus.rupiku.ui.transaction

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.nav.KEY_INITIAL_TYPE
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.transactionIdArg
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.FabRadialBloomContainer
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.components.detailZoomEnter
import com.nucleus.rupiku.ui.components.detailZoomPopExit
import com.nucleus.rupiku.ui.components.fabMorphEnter
import com.nucleus.rupiku.ui.components.fabMorphPopExit

fun NavGraphBuilder.transactionFormDestination(navController: NavController) {
    composable(
        route = Routes.TRANSACTION_FORM,
        arguments = listOf(transactionIdArg()),
        enterTransition = {
            if (targetState.arguments?.getLong("transactionId") != Routes.NO_ID) {
                detailZoomEnter()
            } else {
                fabMorphEnter()
            }
        },
        popExitTransition = {
            if (initialState.arguments?.getLong("transactionId") != Routes.NO_ID) {
                detailZoomPopExit()
            } else {
                fabMorphPopExit()
            }
        },
    ) { entry ->
        val id = entry.arguments?.getLong("transactionId")?.takeIf { it != Routes.NO_ID }
        val viewModel = appViewModel { container ->
            val initialType = entry.savedStateHandle.get<String>(KEY_INITIAL_TYPE)
            TransactionViewModel(
                transactionId = id,
                initialType = TransactionType.entries.firstOrNull { it.name == initialType },
                transactions = container.transactions,
                assets = container.assets,
                budgets = container.budgets,
                categories = container.categories,
                today = container.today,
            )
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val today by viewModel.today.collectAsStateWithLifecycle()
        // Form yang sudah ditinggalkan tidak boleh ikut menutup layar di bawahnya.
        val close = { if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack() }
        LaunchedEffect(state.isClosed) { if (state.isClosed) close() }
        ProvideAnimatedVisibilityScope(this) {
            FabRadialBloomContainer(
                animatedVisibilityScope = this,
                enabled = id == null,
            ) { morphMotion ->
                TransactionFormScreen(
                    state = state,
                    today = today,
                    morphMotion = morphMotion,
                    onEvent = { event ->
                        if (event == TransactionFormEvent.Back) close() else viewModel.onEvent(event)
                    },
                )
            }
        }
    }
}
