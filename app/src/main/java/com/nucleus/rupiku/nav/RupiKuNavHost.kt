@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.nucleus.rupiku.nav

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nucleus.rupiku.ui.activity.activityDestination
import com.nucleus.rupiku.ui.asset.addAssetDestination
import com.nucleus.rupiku.ui.asset.assetDetailDestination
import com.nucleus.rupiku.ui.assistant.assistantDestination
import com.nucleus.rupiku.ui.budget.budgetDestination
import com.nucleus.rupiku.ui.budget.budgetDetailDestination
import com.nucleus.rupiku.ui.budget.budgetFormDestination
import com.nucleus.rupiku.ui.components.LocalIntroVisibilityScope
import com.nucleus.rupiku.ui.components.LocalSharedTransitionScope
import com.nucleus.rupiku.ui.components.RupiKuBackground
import com.nucleus.rupiku.ui.components.SHARED_PANEL_DURATION_MS
import com.nucleus.rupiku.ui.home.homeDestination
import com.nucleus.rupiku.ui.intro.AppIntroScreen
import com.nucleus.rupiku.ui.login.loginDestination
import com.nucleus.rupiku.ui.more.categoryDestination
import com.nucleus.rupiku.ui.more.moreDestination
import com.nucleus.rupiku.ui.sample.SampleSessionStore
import com.nucleus.rupiku.ui.subscription.subscriptionDestination
import com.nucleus.rupiku.ui.transaction.transactionFormDestination

@Composable
fun RupiKuNavHost(debugRoute: String? = null) {
    val context = LocalContext.current
    val initialRoute = remember {
        if (debugRoute == null && SampleSessionStore.isLoggedIn(context)) Routes.HOME else Routes.LOGIN
    }
    var showingIntro by rememberSaveable { mutableStateOf(debugRoute == null) }
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route
    val currentTab = BottomTab.entries.firstOrNull { it.pattern == currentRoute }

    RupiKuBackground(Modifier.fillMaxSize()) {
        SharedTransitionLayout(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                AnimatedContent(
                    targetState = showingIntro,
                    transitionSpec = {
                        fadeIn(tween(520, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(420, easing = FastOutSlowInEasing))
                    },
                    label = "app_intro_transition",
                ) { isIntro ->
                    CompositionLocalProvider(LocalIntroVisibilityScope provides this) {
                        if (isIntro) {
                            AppIntroScreen(onFinished = { showingIntro = false })
                        } else {
                            Box(Modifier.fillMaxSize()) {
                                NavHost(
                                    navController = navController,
                                    startDestination = initialRoute,
                                    enterTransition = { fadeIn(tween(SHARED_PANEL_DURATION_MS)) },
                                    exitTransition = { fadeOut(tween(SHARED_PANEL_DURATION_MS)) },
                                    popEnterTransition = { fadeIn(tween(SHARED_PANEL_DURATION_MS)) },
                                    popExitTransition = { fadeOut(tween(SHARED_PANEL_DURATION_MS)) },
                                ) {
                                    loginDestination(navController)
                                    homeDestination(navController)
                                    addAssetDestination(navController)
                                    assetDetailDestination(navController)
                                    transactionFormDestination(navController)
                                    activityDestination(navController)
                                    budgetDestination(navController)
                                    budgetFormDestination(navController)
                                    budgetDetailDestination(navController)
                                    subscriptionDestination(navController)
                                    assistantDestination(navController)
                                    moreDestination(navController)
                                    categoryDestination(navController)
                                }
                                if (currentTab != null) {
                                    RupiKuBottomBar(
                                        current = currentTab,
                                        onSelect = navController::navigateToTab,
                                        onAdd = { navController.navigate(Routes.transactionForm()) },
                                        modifier = Modifier.align(Alignment.BottomCenter),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (debugRoute != null) {
        LaunchedEffect(debugRoute) { navController.navigate(debugRoute) }
    }
}

fun transactionIdArg() = navArgument("transactionId") { type = NavType.LongType; defaultValue = Routes.NO_ID }

fun tabArg() = navArgument("tab") { type = NavType.StringType; defaultValue = ActivityTab.HISTORY.route }

fun budgetIdArg(optional: Boolean) = navArgument("budgetId") {
    type = NavType.LongType
    if (optional) defaultValue = Routes.NO_ID
}
