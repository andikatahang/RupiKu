package com.nucleus.rupiku.ui.login

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope

fun NavGraphBuilder.loginDestination(navController: NavController) {
    composable(Routes.LOGIN) {
        val activity = checkNotNull(LocalActivity.current)
        val viewModel = appViewModel { AuthViewModel(it.auth, it.userPreferences) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(state.isSignedIn) {
            if (state.isSignedIn) {
                navController.navigate(Routes.HOME) { popUpTo(0) { inclusive = true } }
            }
        }
        ProvideAnimatedVisibilityScope(this) {
            LoginScreen(state, onEvent = { event ->
                when (event) {
                    LoginEvent.SignInClicked -> viewModel.signIn(activity)
                    LoginEvent.GuestClicked -> viewModel.continueAsGuest()
                    else -> Unit
                }
            })
        }
    }
}
