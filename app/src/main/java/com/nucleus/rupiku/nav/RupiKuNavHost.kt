package com.nucleus.rupiku.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.nucleus.rupiku.ui.home.homeDestination
import com.nucleus.rupiku.ui.login.loginDestination
import com.nucleus.rupiku.ui.more.categoryDestination
import com.nucleus.rupiku.ui.more.moreDestination
import com.nucleus.rupiku.ui.subscription.subscriptionDestination
import com.nucleus.rupiku.ui.transaction.transactionFormDestination

@Composable
fun RupiKuNavHost(debugRoute: String? = null) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val currentTab = BottomTab.entries.firstOrNull { it.pattern == entry?.destination?.route }

    Box(Modifier.fillMaxSize()) {
        NavHost(navController, startDestination = Routes.LOGIN) {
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
