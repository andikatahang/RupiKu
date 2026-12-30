@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.nucleus.rupiku.nav

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nucleus.rupiku.RupiKuApplication
import com.nucleus.rupiku.ui.activity.activityDestination
import com.nucleus.rupiku.ui.asset.addAssetDestination
import com.nucleus.rupiku.ui.asset.assetDetailDestination
import com.nucleus.rupiku.ui.assistant.assistantDestination
import com.nucleus.rupiku.ui.budget.budgetDestination
import com.nucleus.rupiku.ui.budget.budgetDetailDestination
import com.nucleus.rupiku.ui.budget.budgetFormDestination
import com.nucleus.rupiku.ui.category.categoryDestination
import com.nucleus.rupiku.ui.common.logFailure
import com.nucleus.rupiku.ui.components.FabMorphAnchor
import com.nucleus.rupiku.ui.components.LocalFabMorphAnchor
import com.nucleus.rupiku.ui.components.LocalIntroVisibilityScope
import com.nucleus.rupiku.ui.components.LocalSharedTransitionScope
import com.nucleus.rupiku.ui.components.RupiKuBackground
import com.nucleus.rupiku.ui.components.SHARED_PANEL_DURATION_MS
import com.nucleus.rupiku.ui.components.fabMorphUnderlyingExit
import com.nucleus.rupiku.ui.components.fabMorphUnderlyingPopEnter
import com.nucleus.rupiku.ui.components.isAddingTransactionRoute
import com.nucleus.rupiku.ui.home.homeDestination
import com.nucleus.rupiku.ui.intro.AppIntroScreen
import com.nucleus.rupiku.ui.login.loginDestination
import com.nucleus.rupiku.ui.more.moreDestination
import com.nucleus.rupiku.ui.streak.streakDetailDestination
import com.nucleus.rupiku.ui.subscription.subscriptionDestination
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.transaction.transactionFormDestination
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException

@Composable
fun RupiKuNavHost(debugRoute: String? = null) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as RupiKuApplication).container }
    val scope = rememberCoroutineScope()
    // debugRoute selalu mulai dari Login supaya scripts/shot.sh tidak bergantung pada sesi.
    var startRoute by rememberSaveable { mutableStateOf(Routes.LOGIN) }
    var showingIntro by rememberSaveable { mutableStateOf(debugRoute == null) }
    var fabAnchor by remember { mutableStateOf(FabMorphAnchor.Unspecified) }
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route
    val currentTab = BottomTab.entries.firstOrNull { it.pattern == currentRoute }
    var lastTab by remember { mutableStateOf(BottomTab.HOME) }
    if (currentTab != null) lastTab = currentTab
    var hideBottomBarOnReport by remember { mutableStateOf(false) }
    val showBottomBar = !showingIntro && currentTab != null && !(currentRoute == Routes.ACTIVITY && hideBottomBarOnReport)

    // Diamati di sini, bukan di layar Lainnya: keluar bisa selesai setelah pengguna pindah tab.
    // Akses hilang saat keluar akun atau saat "Hapus semua data" menghapus mode tanpa akun.
    var hadAccess by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(showingIntro) {
        // NavController belum punya graph selama intro.
        if (showingIntro) return@LaunchedEffect
        // Preferensi yang gagal tetap harus memberi satu nilai, supaya combine tetap meneruskan sesi:
        // tamu yang sedang berjalan bertahan, dan pengguna berakun yang keluar tetap dibawa ke Login.
        val guest = container.userPreferences.preferences.map { it.guestMode }.catch {
            logFailure(it)
            emit(hadAccess && container.auth.currentUser == null)
        }
        combine(container.auth.session, guest) { user, isGuest -> user != null || isGuest }
            .collect { hasAccess ->
                if (hadAccess && !hasAccess) {
                    navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
                }
                hadAccess = hasAccess
            }
    }

    RupiKuBackground(Modifier.fillMaxSize()) {
        SharedTransitionLayout(Modifier.fillMaxSize()) {
            CompositionLocalProvider(
                LocalSharedTransitionScope provides this,
                LocalFabMorphAnchor provides fabAnchor,
            ) {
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
                            AppIntroScreen(onFinished = {
                                scope.launch {
                                    val hasAccess = container.auth.currentUser != null || try {
                                        container.userPreferences.preferences.first().guestMode
                                    } catch (e: IOException) {
                                        logFailure(e)
                                        false
                                    }
                                    startRoute = if (hasAccess) Routes.HOME else Routes.LOGIN
                                    showingIntro = false
                                }
                            })
                        } else {
                            NavHost(
                                navController = navController,
                                startDestination = startRoute,
                                enterTransition = { fadeIn(tween(SHARED_PANEL_DURATION_MS)) },
                                exitTransition = {
                                    if (targetState.isAddingTransactionRoute()) {
                                        fabMorphUnderlyingExit()
                                    } else {
                                        fadeOut(tween(SHARED_PANEL_DURATION_MS))
                                    }
                                },
                                popEnterTransition = {
                                    if (initialState.isAddingTransactionRoute()) {
                                        fabMorphUnderlyingPopEnter()
                                    } else {
                                        fadeIn(tween(SHARED_PANEL_DURATION_MS))
                                    }
                                },
                                popExitTransition = { fadeOut(tween(SHARED_PANEL_DURATION_MS)) },
                            ) {
                                loginDestination(navController)
                                homeDestination(navController)
                                addAssetDestination(navController)
                                assetDetailDestination(navController)
                                transactionFormDestination(navController)
                                activityDestination(
                                    navController = navController,
                                    onReportOpenChange = { hideBottomBarOnReport = it },
                                )
                                budgetDestination(navController)
                                budgetFormDestination(navController)
                                budgetDetailDestination(navController)
                                subscriptionDestination(navController)
                                assistantDestination(navController)
                                moreDestination(navController)
                                streakDetailDestination(navController)
                                categoryDestination(navController)
                            }
                        }
                    }
                }
            }
        }
        // Gradient scrim adaptif di area system navigation bar agar tombol navigasi HP (3-button/gesture) tidak bertabrakan dengan konten.
        if (!showingIntro && !showBottomBar) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.35f to RupiKuColors.White.copy(alpha = 0.78f),
                                0.72f to RupiKuColors.White.copy(alpha = 0.96f),
                                1.0f to RupiKuColors.White,
                            ),
                        ),
                    ),
            ) {
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp)
                        .windowInsetsBottomHeight(WindowInsets.navigationBars),
                )
            }
        }

        // Diletakkan di luar SharedTransitionLayout supaya overlay WhiteSheetPanel tidak menutupi nav bar saat pindah tab.
        AnimatedVisibility(
            visible = showBottomBar,
            enter = fadeIn(tween(durationMillis = 220, delayMillis = 280, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(durationMillis = 120, easing = FastOutSlowInEasing)),
            modifier = Modifier.align(Alignment.BottomCenter),
            label = "bottom_bar_visibility",
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.32f to RupiKuColors.White.copy(alpha = 0.72f),
                                0.68f to RupiKuColors.White.copy(alpha = 0.95f),
                                1.0f to RupiKuColors.White,
                            ),
                        ),
                    )
                    .padding(top = 20.dp),
            ) {
                RupiKuBottomBar(
                    current = currentTab ?: lastTab,
                    onSelect = navController::navigateToTab,
                    onAdd = { navController.navigate(Routes.transactionForm()) },
                    onFabPositioned = { center, radius ->
                        val next = FabMorphAnchor(centerInRoot = center, radiusPx = radius)
                        if (fabAnchor != next) fabAnchor = next
                    },
                )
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
