package com.nucleus.rupiku.ui.more

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope

/** Dipakai juga oleh route detail streak. */
@Composable
fun moreViewModel(): MoreViewModel = appViewModel {
    MoreViewModel(it.auth, it.userPreferences, it.transactions, it.userData, it.today)
}

fun NavGraphBuilder.moreDestination(navController: NavController) {
    composable(Routes.MORE) {
        val viewModel = moreViewModel()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        // Uri null berarti pengguna batal memilih lokasi.
        val exportLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri -> if (uri != null) viewModel.export(uri) }
        LaunchedEffect(state.isSignedOut) {
            if (state.isSignedOut) {
                navController.navigate(Routes.LOGIN) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
        ProvideAnimatedVisibilityScope(this) {
            MoreScreen(state, onEvent = { event ->
                when (event) {
                    MoreEvent.StreakClicked -> navController.navigate(Routes.STREAK_DETAIL)
                    MoreEvent.AssistantClicked -> navController.navigate(Routes.ASSISTANT)
                    MoreEvent.SubscriptionClicked -> navController.navigate(Routes.SUBSCRIPTION)
                    MoreEvent.CategoryClicked -> navController.navigate(Routes.CATEGORY)
                    MoreEvent.ExportClicked, MoreEvent.ExportFirstClicked -> {
                        viewModel.onEvent(event)
                        exportLauncher.launch(viewModel.exportFileName())
                    }
                    else -> viewModel.onEvent(event)
                }
            })
        }
    }
}
