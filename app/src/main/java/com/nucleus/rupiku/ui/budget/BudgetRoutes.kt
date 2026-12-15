package com.nucleus.rupiku.ui.budget

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.budgetIdArg
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.ui.components.ClearDialogWindowDim
import com.nucleus.rupiku.ui.components.ModalRouteDialogProperties
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleAssetStore
import com.nucleus.rupiku.ui.sample.SampleBudgetStore
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.budgetDestination(navController: NavController) {
    composable(Routes.BUDGET) {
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
                    BudgetEvent.AddClicked -> navController.navigate(Routes.budgetForm())
                    is BudgetEvent.BudgetClicked -> navController.navigate(Routes.budgetDetail(event.id))
                    else -> dispatch(event)
                }
            })
        }
    }
}

fun NavGraphBuilder.budgetFormDestination(navController: NavController) {
    dialog(
        route = Routes.BUDGET_FORM,
        arguments = listOf(budgetIdArg(optional = true)),
        dialogProperties = ModalRouteDialogProperties,
    ) { entry ->
        ClearDialogWindowDim()
        val editing = SampleBudgetStore.find(entry.arguments?.getLong("budgetId"))
        val (state, dispatch) = rememberSampleState(
            {
                val base = BudgetFormUiState(
                    today = SampleData.today,
                    assets = SampleAssetStore.assets.toList(),
                )
                editing?.let {
                    base.copy(
                        editingId = it.id, name = it.name, category = it.category, sheet = BudgetSheet.INPUT,
                        source = it.source, rupiahInput = it.limit.toString(), period = it.period,
                        repeat = it.repeat, dailyMode = it.dailyMode,
                    )
                } ?: base
            },
            BudgetFormUiState::reduce,
        )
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
                event == BudgetFormEvent.CloseSheet && state.sheet == BudgetSheet.INPUT && state.editingId != null ->
                    navController.popBackStack()
                else -> dispatch(event)
            }
        })
    }
}

fun NavGraphBuilder.budgetDetailDestination(navController: NavController) {
    composable(Routes.BUDGET_DETAIL, arguments = listOf(budgetIdArg(optional = false))) { entry ->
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
