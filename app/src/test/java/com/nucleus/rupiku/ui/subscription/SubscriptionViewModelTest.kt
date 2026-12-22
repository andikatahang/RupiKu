package com.nucleus.rupiku.ui.subscription

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.CustomCategoryEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.SubscriptionRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.testing.AddedSubscription
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeCustomCategoryDao
import com.nucleus.rupiku.ui.testing.FakeSubscriptionRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class SubscriptionViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 22)
    private val subscriptions = FakeSubscriptionRepository()
    private val assets = FakeAssetRepository().apply {
        assets.value = listOf(AssetWithPockets(AssetEntity(1, "BCA", "BCA", "BANK", 1_000_000), emptyList()))
    }
    private val dao = FakeCustomCategoryDao()
    private val categories = CategoryRepository(
        dao,
        UserPreferencesRepository(object : DataStore<Preferences> {
            override val data = flowOf(emptyPreferences())
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                error("tidak dipakai")
        }),
    )

    private fun viewModel(repo: SubscriptionRepository = subscriptions) =
        SubscriptionViewModel(repo, assets, categories, MutableStateFlow(today))

    private fun SubscriptionViewModel.fill() {
        onEvent(SubscriptionEvent.AddClicked)
        onEvent(SubscriptionEvent.CategorySelected(Category.HIBURAN))
        onEvent(SubscriptionEvent.NameChanged("Netflix"))
        onEvent(SubscriptionEvent.KeypadPressed(KeypadKey.Digit(5)))
        onEvent(SubscriptionEvent.PeriodSelected(BillingPeriod.YEARLY))
        onEvent(SubscriptionEvent.DueDatePicked(today.plusDays(3)))
        onEvent(SubscriptionEvent.DetailsDone)
        onEvent(SubscriptionEvent.SourceSelected(FundSource(1, null)))
    }

    @Test fun `saving adds the bill once and closes the flow only after settling`() {
        val vm = viewModel()
        vm.fill()
        vm.onEvent(SubscriptionEvent.SaveClicked)
        vm.onEvent(SubscriptionEvent.SaveClicked)

        assertEquals(
            listOf(AddedSubscription("Netflix", 5, BillingPeriod.YEARLY, today.plusDays(3), "hiburan", FundSource(1, null))),
            subscriptions.added,
        )
        assertEquals(SaveMorphStatus.SUCCESS, vm.uiState.value.saveStatus)
        assertEquals("Netflix", vm.uiState.value.form?.name)

        vm.onEvent(SubscriptionEvent.SaveSettled)
        assertNull(vm.uiState.value.form)
        assertEquals(SaveMorphStatus.IDLE, vm.uiState.value.saveStatus)
        assertEquals(listOf("Netflix"), vm.uiState.value.bills.map { it.name })
    }

    @Test fun `failed save keeps the sheet open with a message`() {
        subscriptions.failure = IllegalStateException("rahasia")
        val vm = viewModel()
        vm.fill()
        vm.onEvent(SubscriptionEvent.SaveClicked)

        assertEquals(SaveMorphStatus.ERROR, vm.uiState.value.saveStatus)
        assertEquals("Langganan belum tersimpan. Coba lagi.", vm.uiState.value.message)

        vm.onEvent(SubscriptionEvent.SaveSettled)
        assertEquals(SubSheet.SOURCE, vm.uiState.value.form?.sheet)
        assertEquals(SaveMorphStatus.IDLE, vm.uiState.value.saveStatus)

        vm.onEvent(SubscriptionEvent.CloseSheet)
        assertNull(vm.uiState.value.message)
    }

    @Test fun `new data keeps what is being typed`() {
        val vm = viewModel()
        vm.fill()
        val form = vm.uiState.value.form

        subscriptions.subscriptions.value = listOf(
            SubscriptionEntity(1, "Wifi", 300_000, BillingPeriod.MONTHLY, 25, today.plusDays(3), "internet", 1, null),
        )

        assertEquals(listOf("Wifi"), vm.uiState.value.bills.map { it.name })
        assertEquals(form, vm.uiState.value.form)
    }

    @Test fun `custom expense categories are offered`() {
        dao.entities.value = listOf(
            CustomCategoryEntity(1, "Nongkrong", Category.HIBURAN.key, TransactionType.EXPENSE, 0),
            CustomCategoryEntity(2, "Freelance", Category.HIBURAN.key, TransactionType.INCOME, 0),
        )

        val labels = viewModel().uiState.value.categoryChoices.map { it.label }

        assertEquals(true, "Nongkrong" in labels)
        assertEquals(false, "Freelance" in labels)
    }

    @Test fun `read failure shows error and retry reloads`() {
        var fail = true
        val vm = viewModel(
            object : SubscriptionRepository by subscriptions {
                override fun observeAll() = if (fail) flow { error("x") } else subscriptions.observeAll()
            },
        )
        assertEquals(DataLoadStatus.ERROR, vm.uiState.value.loadStatus)

        fail = false
        vm.onEvent(SubscriptionEvent.RetryClicked)
        assertEquals(DataLoadStatus.CONTENT, vm.uiState.value.loadStatus)
    }
}
