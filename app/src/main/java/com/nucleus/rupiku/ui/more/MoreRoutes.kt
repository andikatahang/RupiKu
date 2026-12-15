package com.nucleus.rupiku.ui.more

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.category.CategoryScreen
import com.nucleus.rupiku.ui.category.CategoryUiState
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.moreDestination(navController: NavController) {
    composable(Routes.MORE) {
        val (state, dispatch) = rememberSampleState({ MoreUiState(user = SampleData.user) }, MoreUiState::reduce)
        ProvideAnimatedVisibilityScope(this) {
            MoreScreen(state, onEvent = { event ->
                when (event) {
                    MoreEvent.AssistantClicked -> navController.navigate(Routes.ASSISTANT)
                    MoreEvent.SubscriptionClicked -> navController.navigate(Routes.SUBSCRIPTION)
                    MoreEvent.CategoryClicked -> navController.navigate(Routes.CATEGORY)
                    // Fase 1: keluar dan hapus data kembali ke login; data sungguhan di Fase 4.
                    MoreEvent.LogoutClicked, MoreEvent.DeleteConfirmed -> navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                    else -> dispatch(event)
                }
            })
        }
    }
}

fun NavGraphBuilder.categoryDestination(navController: NavController) {
    composable(Routes.CATEGORY) {
        ProvideAnimatedVisibilityScope(this) {
            CategoryScreen(CategoryUiState(SampleData.categoryUsage), onBack = { navController.popBackStack() })
        }
    }
}
