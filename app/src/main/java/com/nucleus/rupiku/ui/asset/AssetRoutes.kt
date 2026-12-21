package com.nucleus.rupiku.ui.asset

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleAssetStore
import com.nucleus.rupiku.ui.sample.SampleBudgetStore
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.addAssetDestination(navController: NavController) {
    composable(Routes.ADD_ASSET) {
        val (state, dispatch) = rememberSampleState({ AddAssetUiState() }, AddAssetUiState::reduce)
        ProvideAnimatedVisibilityScope(this) {
            AddAssetScreen(state, onEvent = { event ->
                when {
                    event == AddAssetEvent.Back -> navController.popBackStack()
                    event == AddAssetEvent.SaveAssetClicked && state.canSaveAsset -> {
                        val source = state.source ?: return@AddAssetScreen
                        val saved = SampleAssetStore.addAsset(
                            name = state.name,
                            source = source,
                            balance = state.balanceValue,
                        )
                        navController.navigate(Routes.asset(saved.id)) {
                            popUpTo(Routes.ADD_ASSET) { inclusive = true }
                        }
                    }
                    else -> dispatch(event)
                }
            })
        }
    }
}

fun NavGraphBuilder.assetDetailDestination(navController: NavController) {
    composable(Routes.ASSET, arguments = listOf(navArgument("assetId") { type = NavType.LongType })) { entry ->
        val assetId = entry.arguments?.getLong("assetId") ?: Routes.NO_ID
        val asset = SampleAssetStore.find(assetId) ?: SampleAssetStore.assets.first()
        val (state, dispatch) = rememberSampleState(
            {
                AssetDetailUiState(
                    asset = asset,
                    allAssets = SampleAssetStore.assets.toList(),
                    recent = SampleData.transactions.filter { it.source.assetId == asset.id || it.target?.assetId == asset.id },
                    pocketNotes = SampleBudgetStore.active.mapNotNull { b ->
                        val src = b.source
                        val pocketId = src?.pocketId
                        if (src != null && pocketId != null && src.assetId == asset.id) pocketId to "Sumber dana bajet ${b.name}" else null
                    }.toMap(),
                )
            },
            AssetDetailUiState::reduce,
        )
        ProvideAnimatedVisibilityScope(this) {
            AssetDetailScreen(state, onEvent = { event ->
                when (event) {
                    AssetDetailEvent.Back -> navController.popBackStack()
                    AssetDetailEvent.TransferClicked -> navController.navigate(Routes.transactionForm())
                    is AssetDetailEvent.TransactionClicked -> navController.navigate(Routes.transactionForm(event.id))
                    AssetDetailEvent.SavePocketsClicked -> {
                        if (state.canSaveEditor && state.editor != null) {
                            SampleAssetStore.updatePockets(state.asset.id, state.editor)
                        }
                        dispatch(event)
                    }
                    else -> dispatch(event)
                }
            })
        }
    }
}
