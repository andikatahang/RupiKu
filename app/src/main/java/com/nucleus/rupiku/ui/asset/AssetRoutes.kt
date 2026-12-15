package com.nucleus.rupiku.ui.asset

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleData

/** Fase 1: aset contoh BCA (id 1) dipakai sebagai hasil simpan. */
private fun NavController.openSavedAsset() =
    navigate(Routes.asset(1)) { popUpTo(Routes.ADD_ASSET) { inclusive = true } }

fun NavGraphBuilder.addAssetDestination(navController: NavController) {
    composable(Routes.ADD_ASSET) {
        val (state, dispatch) = rememberSampleState({ AddAssetUiState() }, AddAssetUiState::reduce)
        ProvideAnimatedVisibilityScope(this) {
            AddAssetScreen(state, onEvent = { event ->
                when {
                    event == AddAssetEvent.Back -> navController.popBackStack()
                    event == AddAssetEvent.SkipPocketsClicked -> navController.openSavedAsset()
                    event == AddAssetEvent.SavePocketsClicked && state.canSavePockets -> navController.openSavedAsset()
                    event == AddAssetEvent.CloseSheet && state.step == AddAssetStep.POCKETS -> navController.openSavedAsset()
                    else -> dispatch(event)
                }
            })
        }
    }
}

fun NavGraphBuilder.assetDetailDestination(navController: NavController) {
    composable(Routes.ASSET, arguments = listOf(navArgument("assetId") { type = NavType.LongType })) { entry ->
        val assetId = entry.arguments?.getLong("assetId") ?: Routes.NO_ID
        val asset = SampleData.assets.firstOrNull { it.id == assetId } ?: SampleData.assets.first()
        val (state, dispatch) = rememberSampleState(
            {
                AssetDetailUiState(
                    asset = asset,
                    allAssets = SampleData.assets,
                    recent = SampleData.transactions.filter { it.source.assetId == asset.id || it.target?.assetId == asset.id },
                    pocketNotes = SampleData.budgets.mapNotNull { b ->
                        val src = b.source
                        val pocketId = src?.pocketId
                        if (src != null && pocketId != null && src.assetId == asset.id) pocketId to "Sumber dana bajet ${b.category.label}" else null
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
                    else -> dispatch(event)
                }
            })
        }
    }
}
