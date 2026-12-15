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
import com.nucleus.rupiku.ui.sample.SampleData

private fun sampleBudget(id: Long?) = (SampleData.budgets + SampleData.finishedBudgets).firstOrNull { it.id == id }

fun NavGraphBuilder.budgetDestination(navController: NavController) {
    composable(Routes.BUDGET) {
        val (state, dispatch) = rememberSampleState(
            { BudgetUiState(SampleData.budgets, SampleData.finishedBudgets, SampleData.assets) },
            BudgetUiState::reduce,
        )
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
        val editing = sampleBudget(entry.arguments?.getLong("budgetId"))
        val (state, dispatch) = rememberSampleState(
            {
                val base = BudgetFormUiState(
                    today = SampleData.today, assets = SampleAssetStore.assets.toList(),
                    activeCategories = SampleData.budgets.map { it.category }.toSet(),
                )
                editing?.let {
                    base.copy(
                        editingId = it.id, category = it.category, sheet = BudgetSheet.INPUT, source = it.source,
                        rupiahInput = it.limit.toString(), period = it.period, repeat = it.repeat, dailyMode = it.dailyMode,
                    )
                } ?: base
            },
            BudgetFormUiState::reduce,
        )
        BudgetFormScreen(state, onEvent = { event ->
            when {
                event == BudgetFormEvent.Back -> navController.popBackStack()
                // Fase 1: simpan hanya kembali; penyimpanan di Fase 4.
                event == BudgetFormEvent.SaveClicked && state.canSave -> navController.popBackStack()
                event is BudgetFormEvent.CategorySelected && event.category in state.activeCategories ->
                    SampleData.budgets.firstOrNull { it.category == event.category }
                        ?.let {
                            navController.navigate(Routes.budgetDetail(it.id)) {
                                popUpTo(Routes.BUDGET_FORM) { inclusive = true }
                            }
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
        val budget = sampleBudget(entry.arguments?.getLong("budgetId"))
        if (budget == null) {
            // Bajet tidak ada: jangan tampilkan bajet lain.
            LaunchedEffect(Unit) { navController.popBackStack() }
            return@composable
        }
        val (state, dispatch) = rememberSampleState(
            {
                BudgetDetailUiState(
                    budget = budget, assets = SampleData.assets,
                    transactions = SampleData.transactions.filter {
                        it.category == budget.category && !it.date.isBefore(budget.start) && !it.date.isAfter(budget.end)
                    },
                )
            },
            BudgetDetailUiState::reduce,
        )
        ProvideAnimatedVisibilityScope(this) {
            BudgetDetailScreen(state, onEvent = { event ->
                when (event) {
                    BudgetDetailEvent.Back, BudgetDetailEvent.DeleteConfirmed -> navController.popBackStack()
                    BudgetDetailEvent.EditClicked -> navController.navigate(Routes.budgetForm(budget.id))
                    is BudgetDetailEvent.TransactionClicked -> navController.navigate(Routes.transactionForm(event.id))
                    else -> dispatch(event)
                }
            })
        }
    }
}
