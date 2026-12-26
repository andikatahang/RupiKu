package com.nucleus.rupiku.ui.budget

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.nav.KEY_INITIAL_CATEGORY
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.closeScreen
import com.nucleus.rupiku.nav.budgetIdArg
import com.nucleus.rupiku.ui.common.appViewModel
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.components.SHARED_PANEL_DURATION_MS
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.components.detailZoomEnter
import com.nucleus.rupiku.ui.components.detailZoomPopExit
import com.nucleus.rupiku.ui.components.fabMorphUnderlyingExit
import com.nucleus.rupiku.ui.components.fabMorphUnderlyingPopEnter
import com.nucleus.rupiku.ui.components.isAddingTransactionRoute
import com.nucleus.rupiku.ui.components.listZoomInPopEnter
import com.nucleus.rupiku.ui.components.listZoomOutExit

fun NavGraphBuilder.budgetDestination(navController: NavController) {
    composable(
        route = Routes.BUDGET,
        exitTransition = {
            when {
                targetState.isAddingTransactionRoute() -> fabMorphUnderlyingExit()
                targetState.destination.route == Routes.BUDGET_DETAIL -> listZoomOutExit()
                else -> fadeOut(tween(SHARED_PANEL_DURATION_MS))
            }
        },
        popEnterTransition = {
            when {
                initialState.isAddingTransactionRoute() -> fabMorphUnderlyingPopEnter()
                initialState.destination.route == Routes.BUDGET_DETAIL -> listZoomInPopEnter()
                else -> fadeIn(tween(SHARED_PANEL_DURATION_MS))
            }
        },
    ) {
        val viewModel = appViewModel { BudgetViewModel(it.budgets, it.assets, it.categories, it.today) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        fun openForm(category: Category) {
            navController.navigate(Routes.budgetForm())
            navController.currentBackStackEntry?.savedStateHandle?.set(KEY_INITIAL_CATEGORY, category.key)
        }
        LaunchedEffect(state.createdCategory) {
            state.createdCategory?.let {
                viewModel.onEvent(BudgetEvent.CreatedCategoryOpened)
                openForm(it)
            }
        }
        ProvideAnimatedVisibilityScope(this) {
            BudgetScreen(state, onEvent = { event ->
                when (event) {
                    is BudgetEvent.CategoryPicked -> {
                        viewModel.onEvent(event)
                        openForm(event.category)
                    }
                    is BudgetEvent.BudgetClicked -> navController.navigate(Routes.budgetDetail(event.id))
                    else -> viewModel.onEvent(event)
                }
            })
        }
    }
}

fun NavGraphBuilder.budgetFormDestination(navController: NavController) {
    composable(
        route = Routes.BUDGET_FORM,
        arguments = listOf(budgetIdArg(optional = true)),
    ) { entry ->
        // Tanpa argumen, budgetIdArg memberi NO_ID: berarti bajet baru.
        val budgetId = entry.arguments?.getLong("budgetId")?.takeIf { it != Routes.NO_ID }
        val initialCategory = entry.savedStateHandle.get<String>(KEY_INITIAL_CATEGORY)
        val viewModel = appViewModel {
            BudgetFormViewModel(budgetId, initialCategory, it.budgets, it.assets, it.categories, it.today)
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        ProvideAnimatedVisibilityScope(this) {
            BudgetFormScreen(state, onEvent = { event ->
                if (event == BudgetFormEvent.Back) {
                    navController.closeScreen(entry)
                } else {
                    val saved = event == BudgetFormEvent.SaveSettled && state.saveStatus == SaveMorphStatus.SUCCESS
                    viewModel.onEvent(event)
                    if (saved) navController.closeScreen(entry)
                }
            })
        }
    }
}

fun NavGraphBuilder.budgetDetailDestination(navController: NavController) {
    composable(
        route = Routes.BUDGET_DETAIL,
        arguments = listOf(budgetIdArg(optional = false)),
        enterTransition = { detailZoomEnter() },
        popExitTransition = { detailZoomPopExit() },
    ) { entry ->
        val budgetId = entry.arguments?.getLong("budgetId") ?: Routes.NO_ID
        val viewModel = appViewModel {
            BudgetDetailViewModel(budgetId, it.budgets, it.transactions, it.assets, it.categories, it.today)
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(state.isMissing) {
            if (state.isMissing) navController.closeScreen(entry)
        }
        ProvideAnimatedVisibilityScope(this) {
            BudgetDetailScreen(state, onEvent = { event ->
                when (event) {
                    BudgetDetailEvent.Back -> navController.closeScreen(entry)
                    BudgetDetailEvent.EditClicked -> navController.navigate(Routes.budgetForm(budgetId))
                    is BudgetDetailEvent.TransactionClicked -> navController.navigate(Routes.transactionForm(event.id))
                    else -> viewModel.onEvent(event)
                }
            })
        }
    }
}
