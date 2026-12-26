package com.nucleus.rupiku.ui.budget

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.CustomCategoryEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.ui.testing.FakeCustomCategoryDao
import kotlinx.coroutines.flow.flowOf
import java.math.BigDecimal
import java.time.LocalDate

internal val TODAY: LocalDate = LocalDate.of(2026, 12, 22)

internal val BCA = AssetWithPockets(AssetEntity(1, "BCA", "BCA", "BANK", 2_000_000), emptyList())

internal fun categories(dao: FakeCustomCategoryDao = FakeCustomCategoryDao()) = CategoryRepository(
    dao.apply {
        entities.value = listOf(CustomCategoryEntity(1, "Kos", "makanan", TransactionType.EXPENSE, 0))
    },
    UserPreferencesRepository(object : DataStore<Preferences> {
        override val data = flowOf(emptyPreferences())
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            error("tidak dipakai")
    }),
)

internal fun budget(
    id: Long = 1,
    limitType: LimitType = LimitType.RUPIAH,
    limitValue: String = "500000",
    limitAmount: Long = 500_000,
    finished: Boolean = false,
) = BudgetWithUsage(
    BudgetEntity(
        id = id, name = "Makan", category = "makanan",
        sourceAssetId = 1L.takeIf { limitType == LimitType.VALUE },
        limitType = limitType, limitValue = BigDecimal(limitValue), limitAmount = limitAmount,
        period = BudgetPeriodType.MONTHLY, repeat = true, dailyMode = false, finished = finished,
        startDate = TODAY.withDayOfMonth(1), endDate = TODAY.withDayOfMonth(31),
    ),
    used = 0,
)
