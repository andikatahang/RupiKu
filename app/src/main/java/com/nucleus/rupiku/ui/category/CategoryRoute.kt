package com.nucleus.rupiku.ui.category

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.closeScreen
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope

fun NavGraphBuilder.categoryDestination(navController: NavController) {
    composable(Routes.CATEGORY) { entry ->
        val viewModel = appViewModel { CategoryViewModel(it.categories, it.transactions, it.today) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        ProvideAnimatedVisibilityScope(this) {
            CategoryScreen(state, onEvent = viewModel::onEvent, onBack = { navController.closeScreen(entry) })
        }
    }
}
