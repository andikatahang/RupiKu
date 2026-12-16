package com.nucleus.rupiku.ui.budget

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.budgetIdArg
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.components.SHARED_PANEL_DURATION_MS
import com.nucleus.rupiku.ui.components.detailZoomEnter
import com.nucleus.rupiku.ui.components.detailZoomPopExit
import com.nucleus.rupiku.ui.components.fabMorphUnderlyingExit
import com.nucleus.rupiku.ui.components.fabMorphUnderlyingPopEnter
import com.nucleus.rupiku.ui.components.isAddingTransactionRoute
import com.nucleus.rupiku.ui.components.listZoomInPopEnter
import com.nucleus.rupiku.ui.components.listZoomOutExit
import com.nucleus.rupiku.ui.sample.SampleAssetStore
import com.nucleus.rupiku.ui.sample.SampleBudgetStore
import com.nucleus.rupiku.ui.sample.SampleData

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
        val liveActive = SampleBudgetStore.active.toList()
        val liveFinished = SampleBudgetStore.finished.toList()
        val liveAssets = SampleAssetStore.assets.toList()
        val (rawState, dispatch) = rememberSampleState(
            { BudgetUiState(liveActive, liveFinished, liveAssets) },
            BudgetUiState::reduce,
        )
        val state = rawState.copy(budgets = liveActive, finished = liveFinished, assets = liveAssets)
        ProvideAnimatedVisibilityScope(this) {
            BudgetScreen(state, onEvent = { event ->
                when (event) {
                    is BudgetEvent.CategoryPicked -> {
                        dispatch(event)
                        SampleBudgetStore.selectCategoryForNew(event.category)
                        navController.navigate(Routes.budgetForm())
                    }
                    is BudgetEvent.BudgetClicked -> navController.navigate(Routes.budgetDetail(event.id))
                    else -> dispatch(event)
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
        val editing = SampleBudgetStore.find(entry.arguments?.getLong("budgetId"))
        val (state, dispatch) = rememberSampleState(
            {
                val base = BudgetFormUiState(
                    today = SampleData.today,
                    assets = SampleAssetStore.assets.toList(),
                )
                when {
                    editing != null -> base.copy(
                        editingId = editing.id,
                        name = editing.name,
                        category = editing.category,
                        sheet = BudgetSheet.INPUT,
                        source = editing.source,
                        rupiahInput = editing.limit.toString(),
                        period = editing.period,
                        repeat = editing.repeat,
                        dailyMode = editing.dailyMode,
                    )
                    else -> {
                        val pending = SampleBudgetStore.consumePendingCategory()
                        if (pending != null) base.copy(category = pending, sheet = BudgetSheet.INPUT) else base
                    }
                }
            },
            BudgetFormUiState::reduce,
        )
        ProvideAnimatedVisibilityScope(this) {
            BudgetFormScreen(state, onEvent = { event ->
                when {
                    event == BudgetFormEvent.Back -> navController.popBackStack()
                    event == BudgetFormEvent.SaveClicked && state.canSave -> {
                        val category = state.category ?: return@BudgetFormScreen
                        val limit = state.limitAmount ?: return@BudgetFormScreen
                        SampleBudgetStore.save(
                            editingId = state.editingId,
                            name = state.name,
                            category = category,
                            limit = limit,
                            period = state.period,
                            repeat = state.repeat,
                            source = state.source,
                            dailyMode = state.dailyMode,
                            today = state.today,
                        )
                        navController.popBackStack()
                    }
                    else -> dispatch(event)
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
        val budget = SampleBudgetStore.find(entry.arguments?.getLong("budgetId"))
        if (budget == null) {
            // Bajet tidak ada: jangan tampilkan bajet lain.
            LaunchedEffect(Unit) { navController.popBackStack() }
            return@composable
        }
        val liveAssets = SampleAssetStore.assets.toList()
        val (rawState, dispatch) = rememberSampleState(
            {
                BudgetDetailUiState(
                    budget = budget,
                    assets = liveAssets,
                    transactions = SampleData.transactions.filter {
                        it.category == budget.category && !it.date.isBefore(budget.start) && !it.date.isAfter(budget.end)
                    },
                )
            },
            BudgetDetailUiState::reduce,
        )
        val state = rawState.copy(budget = budget, assets = liveAssets)
        ProvideAnimatedVisibilityScope(this) {
            BudgetDetailScreen(state, onEvent = { event ->
                when (event) {
                    BudgetDetailEvent.Back -> navController.popBackStack()
                    BudgetDetailEvent.DeleteConfirmed -> {
                        SampleBudgetStore.delete(budget.id)
                        navController.popBackStack()
                    }
                    BudgetDetailEvent.EditClicked -> navController.navigate(Routes.budgetForm(budget.id))
                    is BudgetDetailEvent.TransactionClicked -> navController.navigate(Routes.transactionForm(event.id))
                    else -> dispatch(event)
                }
            })
        }
    }
}
