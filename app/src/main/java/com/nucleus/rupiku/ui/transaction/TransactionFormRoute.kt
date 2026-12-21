package com.nucleus.rupiku.ui.transaction

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.nav.Routes
import com.nucleus.rupiku.nav.rememberSampleState
import com.nucleus.rupiku.nav.transactionIdArg
import com.nucleus.rupiku.ui.components.FabRadialBloomContainer
import com.nucleus.rupiku.ui.components.ProvideAnimatedVisibilityScope
import com.nucleus.rupiku.ui.components.detailZoomEnter
import com.nucleus.rupiku.ui.components.detailZoomPopExit
import com.nucleus.rupiku.ui.components.fabMorphEnter
import com.nucleus.rupiku.ui.components.fabMorphPopExit
import com.nucleus.rupiku.ui.sample.SampleAssetStore
import com.nucleus.rupiku.ui.sample.SampleBudgetStore
import com.nucleus.rupiku.ui.sample.SampleCategoryStore
import com.nucleus.rupiku.ui.sample.SampleData

fun NavGraphBuilder.transactionFormDestination(navController: NavController) {
    composable(
        route = Routes.TRANSACTION_FORM,
        arguments = listOf(transactionIdArg()),
        enterTransition = {
            if (targetState.arguments?.getLong("transactionId") != Routes.NO_ID) {
                detailZoomEnter()
            } else {
                fabMorphEnter()
            }
        },
        popExitTransition = {
            if (initialState.arguments?.getLong("transactionId") != Routes.NO_ID) {
                detailZoomPopExit()
            } else {
                fabMorphPopExit()
            }
        },
    ) { entry ->
        val id = entry.arguments?.getLong("transactionId")?.takeIf { it != Routes.NO_ID }
        val budgetSources = SampleBudgetStore.active.mapNotNull { b -> b.source?.let { b.category to it } }.toMap()
        val (state, dispatch) = rememberSampleState(
            {
                val base = TransactionFormUiState(
                    date = SampleData.today,
                    assets = SampleAssetStore.assets.toList(),
                    budgetSources = budgetSources,
                    customCategories = SampleCategoryStore.items.toList(),
                    categoryOrder = SampleCategoryStore.order.toList(),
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
            FabRadialBloomContainer(
                animatedVisibilityScope = this,
                enabled = id == null,
            ) { morphMotion ->
                TransactionFormScreen(
                    state = state,
                    today = SampleData.today,
                    morphMotion = morphMotion,
                    onEvent = { event ->
                        when {
                            event == TransactionFormEvent.Back -> navController.popBackStack()
                            event == TransactionFormEvent.NewCategoryConfirmed -> state.newCategoryIcon
                                ?.takeIf { state.canCreateCategory }
                                ?.let { icon -> SampleCategoryStore.add(state.newCategoryName, icon, state.type) }
                                ?.let { dispatch(TransactionFormEvent.CustomCategoryCreated(it)) }
                            // Fase 1: simpan dan hapus hanya kembali; penyimpanan di Fase 4.
                            event == TransactionFormEvent.SaveClicked && state.canSave -> navController.popBackStack()
                            event == TransactionFormEvent.SaveSmartDraft -> navController.popBackStack()
                            event == TransactionFormEvent.DeleteConfirmed -> navController.popBackStack()
                            else -> dispatch(event)
                        }
                    },
                )
            }
        }
    }
}
