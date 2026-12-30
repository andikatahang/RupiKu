package com.nucleus.rupiku.data.repository

import com.nucleus.rupiku.ai.NameMask
import com.nucleus.rupiku.ai.PocketSummary
import com.nucleus.rupiku.ai.toPromptText
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class FinanceSummaryBuilderTest {
    private val today = LocalDate.of(2026, 12, 22)
    private val assets = listOf(
        AssetWithPockets(
            AssetEntity(1, "Tabunganku", "BCA", AssetEntity.SOURCE_BANK, 1_000),
            listOf(PocketEntity(5, 1, "Darurat", 600)),
        ),
        AssetWithPockets(AssetEntity(2, "Rahasia", "OVO", AssetEntity.SOURCE_EWALLET, 7_777), emptyList()),
    )

    private fun tx(type: TransactionType, amount: Long, date: LocalDate, category: String?, assetId: Long, budgetId: Long? = null) =
        TransactionEntity(
            type = type, amount = amount, date = date, recordedAt = 0, note = "catatan pribadi",
            category = category, assetId = assetId, pocketId = null, budgetId = budgetId,
        )

    private fun budget(id: Long, category: String, sourceAssetId: Long? = null) = BudgetWithUsage(
        BudgetEntity(
            id = id, name = "Bajet pribadi", category = category, sourceAssetId = sourceAssetId,
            limitType = LimitType.RUPIAH, limitValue = BigDecimal(500), limitAmount = 500,
            period = BudgetPeriodType.MONTHLY, repeat = true, dailyMode = false,
            startDate = today.withDayOfMonth(1), endDate = today.withDayOfMonth(31),
        ),
        used = 100,
    )

    private fun bill(amount: Long, assetId: Long) = SubscriptionEntity(
        name = "Tagihan pribadi", amount = amount, period = BillingPeriod.MONTHLY, dueDay = 25,
        nextDueDate = today.withDayOfMonth(25), category = "langganan", assetId = assetId,
    )

    private fun summary(allowed: Set<Long>) = buildFinanceSummary(
        today = today,
        assets = assets,
        allowed = allowed,
        transactions = listOf(
            tx(TransactionType.EXPENSE, 30, today, "makanan", 1),
            tx(TransactionType.EXPENSE, 20, today.withDayOfMonth(2), "makanan", 1),
            tx(TransactionType.EXPENSE, 9, today.minusMonths(1), "belanja", 1),
            tx(TransactionType.INCOME, 90, today, "gaji", 1),
            tx(TransactionType.TRANSFER, 44, today, null, 1),
            tx(TransactionType.EXPENSE, 8_888, today, "belanja", 2, budgetId = 2),
        ),
        activeBudgets = listOf(budget(1, "makanan"), budget(2, "belanja"), budget(3, "hiburan", sourceAssetId = 2)),
        unpaidBills = listOf(bill(54, 1), bill(6_666, 2)),
        mask = NameMask(assets, allowed, emptyList()),
    )

    @Test fun `hanya memuat data dari aset yang diizinkan`() {
        val result = summary(setOf(1L))

        assertEquals(1, result.closedAssets)
        assertEquals(400L, result.assets.single().unallocated)
        assertEquals(listOf(PocketSummary("ASET1KANTONG1", 600)), result.assets.single().pockets)
        assertEquals(30L, result.spentToday)
        assertEquals(listOf("Makanan" to 50L), result.months[0].expense)
        assertEquals(listOf("Gaji" to 90L), result.months[0].income)
        assertEquals(listOf("Belanja" to 9L), result.months[1].expense)
        assertEquals(listOf("Makanan"), result.budgets.map { it.category })
        assertEquals(2, result.closedBudgets)
        assertEquals(listOf(54L), result.unpaidBills.map { it.amount })
    }

    @Test fun `nama, catatan, dan angka aset tertutup tidak masuk teks`() {
        val text = summary(setOf(1L)).toPromptText()

        listOf("Tabunganku", "Darurat", "Rahasia", "pribadi", "BCA", "OVO", "7.777", "8.888", "6.666").forEach {
            assertFalse(it, text.contains(it))
        }
    }

    @Test fun `semua aset diizinkan`() {
        val result = summary(setOf(1L, 2L))

        assertEquals(0, result.closedAssets)
        assertEquals(3, result.budgets.size)
        assertEquals(0, result.closedBudgets)
    }
}
