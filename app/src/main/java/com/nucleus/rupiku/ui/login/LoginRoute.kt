package com.nucleus.rupiku.ui.login

import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleSessionStore

fun NavGraphBuilder.loginDestination(navController: NavController) {
    composable(Routes.LOGIN) {
        val context = LocalContext.current
        val (state, dispatch) = rememberSampleState({ LoginUiState() }) { event: LoginEvent ->
            this.reduce(event)
        }
        ProvideAnimatedVisibilityScope(this) {
            LoginScreen(state, onEvent = { event ->
                dispatch(event)
                if (event == LoginEvent.SignInClicked) {
                    // Fase 1: simpan status login lokal & masuk ke Beranda; Fase 3 akan memicu pop-up login Google.
                    SampleSessionStore.setLoggedIn(context, true)
                    dispatch(LoginEvent.SignInSucceeded)
                    navController.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
                }
            })
        }
    }
}
