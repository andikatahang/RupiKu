package com.nucleus.rupiku.ui.transaction

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.nav.transactionIdArg
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.sample.SampleAssetStore
import com.nucleus.rupiku.ui.sample.SampleBudgetStore
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.transactionFormDestination(navController: NavController) {
    composable(
        route = Routes.TRANSACTION_FORM,
        arguments = listOf(transactionIdArg()),
    ) { entry ->
        val id = entry.arguments?.getLong("transactionId")?.takeIf { it != Routes.NO_ID }
        val budgetSources = SampleBudgetStore.active.mapNotNull { b -> b.source?.let { b.category to it } }.toMap()
        val (state, dispatch) = rememberSampleState(
            {
                val base = TransactionFormUiState(
                    date = SampleData.today,
                    assets = SampleAssetStore.assets.toList(),
                    budgetSources = budgetSources,
                )
                SampleData.transactions.firstOrNull { it.id == id }?.let { tx ->
                    base.copy(
                        editingId = tx.id, type = tx.type, category = tx.category, amount = KeypadExpression.of(tx.amount),
                        note = tx.note, date = tx.date, source = tx.source, target = tx.target,
                        originalType = tx.type, originalAmount = tx.amount, originalSource = tx.source,
                    )
                } ?: base
            },
            TransactionFormUiState::reduce,
        )
        ProvideAnimatedVisibilityScope(this) {
            TransactionFormScreen(
                state = state,
                today = SampleData.today,
                onEvent = { event ->
                    when {
                        event == TransactionFormEvent.Back -> navController.popBackStack()
                        // Fase 1: simpan dan hapus hanya kembali; penyimpanan di Fase 4.
                        event == TransactionFormEvent.SaveClicked && state.canSave -> navController.popBackStack()
                        event == TransactionFormEvent.SaveSmartDraft -> navController.popBackStack()
                        event == TransactionFormEvent.DeleteClicked -> navController.popBackStack()
                        else -> dispatch(event)
                    }
                },
            )
        }
    }
}
