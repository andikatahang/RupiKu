package com.nucleus.rupiku.ui.streak

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.more.moreViewModel

fun NavGraphBuilder.streakDetailDestination(navController: NavController) {
    composable(Routes.STREAK_DETAIL) {
        val state by moreViewModel().uiState.collectAsStateWithLifecycle()
        ProvideAnimatedVisibilityScope(this) {
            StreakDetailScreen(
                streak = state.streak,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
