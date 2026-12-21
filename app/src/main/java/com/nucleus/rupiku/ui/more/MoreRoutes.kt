package com.nucleus.rupiku.ui.more

import com.nucleus.rupiku.ui.category.reduce
import com.nucleus.rupiku.ui.category.CategoryEvent
import com.nucleus.rupiku.domain.sortedByOrder
import com.nucleus.rupiku.domain.Category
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
            val (state, dispatch) = rememberSampleState(
                {
                    CategoryUiState(
                        items = Category.orderable(SampleCategoryStore.items.toList()).sortedByOrder(SampleCategoryStore.order.toList()),
                        usage = SampleData.categoryUsage.associate { it.category.key to it.amount },
                    )
                },
                CategoryUiState::reduce,
            )
            CategoryScreen(
                state = state,
                onEvent = { event ->
                    // Urutan langsung disimpan; reset mengosongkan urutan agar tiap grid kembali ke urutan bawaannya.
                    val next = state.reduce(event)
                    SampleCategoryStore.saveOrder(if (event == CategoryEvent.Reset) emptyList() else next.items.map { it.key })
                    dispatch(event)
                },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
