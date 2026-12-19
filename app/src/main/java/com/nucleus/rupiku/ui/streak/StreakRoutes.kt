package com.nucleus.rupiku.ui.streak

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.streakDetailDestination(navController: NavController) {
    composable(Routes.STREAK_DETAIL) {
        ProvideAnimatedVisibilityScope(this) {
            StreakDetailScreen(
                streak = SampleData.streak,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
