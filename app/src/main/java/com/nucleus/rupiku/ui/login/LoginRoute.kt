package com.nucleus.rupiku.ui.login

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope

fun NavGraphBuilder.loginDestination(navController: NavController) {
    composable(Routes.LOGIN) {
        val (state, dispatch) = rememberSampleState({ LoginUiState() }) { event: LoginEvent ->
            this.reduce(event)
        }
        ProvideAnimatedVisibilityScope(this) {
            LoginScreen(state, onEvent = { event ->
                dispatch(event)
                if (event == LoginEvent.SignInClicked) {
                    // Fase 1: langsung masuk ke Beranda; Fase 3 akan memicu pop-up login Google sebelum navigasi.
                    dispatch(LoginEvent.SignInSucceeded)
                    navController.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
                }
            })
        }
    }
}
