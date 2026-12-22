package com.nucleus.rupiku.ui.asset

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.openTransferForm
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope

fun NavGraphBuilder.addAssetDestination(navController: NavController) {
    composable(Routes.ADD_ASSET) {
        val viewModel = appViewModel { AddAssetViewModel(it.assets) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        ProvideAnimatedVisibilityScope(this) {
            AddAssetScreen(state, onEvent = { event ->
                if (event == AddAssetEvent.Back) {
                    navController.popBackStack()
                } else {
                    val savedId = state.savedAssetId.takeIf { event == AddAssetEvent.SaveSettled }
                    viewModel.onEvent(event)
                    if (savedId != null) {
                        navController.navigate(Routes.asset(savedId)) {
                            popUpTo(Routes.ADD_ASSET) { inclusive = true }
                        }
                    }
                }
            })
        }
    }
}

fun NavGraphBuilder.assetDetailDestination(navController: NavController) {
    composable(Routes.ASSET, arguments = listOf(navArgument("assetId") { type = NavType.LongType })) { entry ->
        val assetId = entry.arguments?.getLong("assetId") ?: Routes.NO_ID
        val viewModel = appViewModel {
            AssetViewModel(assetId, it.assets, it.transactions, it.budgets, it.categories, it.today)
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(state.isMissing) {
            if (state.isMissing) navController.popBackStack()
        }
        ProvideAnimatedVisibilityScope(this) {
            AssetDetailScreen(state, onEvent = { event ->
                when (event) {
                    AssetDetailEvent.Back -> navController.popBackStack()
                    AssetDetailEvent.TransferClicked -> navController.openTransferForm()
                    is AssetDetailEvent.TransactionClicked -> navController.navigate(Routes.transactionForm(event.id))
                    else -> viewModel.onEvent(event)
                }
            })
        }
    }
}
