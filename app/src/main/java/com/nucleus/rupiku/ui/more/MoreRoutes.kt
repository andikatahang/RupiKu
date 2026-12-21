package com.nucleus.rupiku.ui.more

import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.category.CategoryScreen
import com.nucleus.rupiku.ui.category.CategoryUiState
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleCategoryStore
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.sample.SampleSessionStore
import com.nucleus.rupiku.ui.sample.SampleThemeStore
import com.nucleus.rupiku.ui.theme.RupiKuThemeState

fun NavGraphBuilder.moreDestination(navController: NavController) {
    composable(Routes.MORE) {
        val context = LocalContext.current
        val (state, dispatch) = rememberSampleState(
            { MoreUiState(user = SampleData.user, streak = SampleData.streak, themeMode = RupiKuThemeState.mode) },
            MoreUiState::reduce,
        )
        ProvideAnimatedVisibilityScope(this) {
            MoreScreen(state, onEvent = { event ->
                when (event) {
                    MoreEvent.StreakClicked -> navController.navigate(Routes.STREAK_DETAIL)
                    MoreEvent.AssistantClicked -> navController.navigate(Routes.ASSISTANT)
                    MoreEvent.SubscriptionClicked -> navController.navigate(Routes.SUBSCRIPTION)
                    MoreEvent.CategoryClicked -> navController.navigate(Routes.CATEGORY)
                    // Fase 1: keluar dan hapus data kembali ke login; data sungguhan di Fase 4.
                    MoreEvent.LogoutConfirmed, MoreEvent.DeleteConfirmed -> {
                        SampleSessionStore.setLoggedIn(context, false)
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                    is MoreEvent.ThemeModeSelected -> {
                        SampleThemeStore.setThemeMode(context, event.mode)
                        RupiKuThemeState.mode = event.mode
                        dispatch(event)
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
            CategoryScreen(CategoryUiState(SampleData.categoryUsage, SampleCategoryStore.items.toList()), onBack = { navController.popBackStack() })
        }
    }
}
