package com.nucleus.rupiku.ui.login

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.loginDestination(navController: NavController) {
    composable(Routes.LOGIN) {
        val (state, dispatch) = rememberSampleState({ LoginUiState() }) { event: LoginEvent ->
            // Fase 1: login Google disimulasikan dengan pengguna contoh.
            if (event == LoginEvent.SignInClicked) copy(step = LoginStep.CONSENT, user = SampleData.user) else this.reduce(event)
        }
        LoginScreen(state, onEvent = { event ->
            dispatch(event)
            if (event == LoginEvent.StartClicked && state.canStart) {
                navController.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
            }
        })
    }
}
