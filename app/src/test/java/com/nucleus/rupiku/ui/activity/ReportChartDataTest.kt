package com.nucleus.rupiku.ui.activity

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.TransactionUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ReportChartDataTest {
    private val today = LocalDate.of(2026, 12, 30)
    private val nov = YearMonth.of(2026, 11)
    private val bca = AssetUi(1, "BCA", AssetSource.BANK, 5_000_000L, emptyList())
    private val gopay = AssetUi(2, "GoPay", AssetSource.EWALLET, 1_000_000L, emptyList())

    private fun tx(
        id: Long,
        type: TransactionType,
        amount: Long,
        date: LocalDate,
        category: Category? = Category.MAKANAN,
        assetId: Long = 1,
    ) = TransactionUi(
        id = id,
        type = type,
        amount = amount,
        date = date,
        note = "",
        category = category,
        source = FundSource(assetId, null),
    )

    @Test
    fun `expense report computes count, daily average, unified net savings, and most saved or overspent categories`() {
        val list = listOf(
            // Oktober (periode sebelumnya): Pemasukan 2jt, Pengeluaran 900rb (Belanja 600rb, Makanan 300rb) -> Sisa 1.1jt
            tx(10, TransactionType.INCOME, 2_000_000, LocalDate.of(2026, 10, 1), Category.GAJI),
            tx(1, TransactionType.EXPENSE, 600_000, LocalDate.of(2026, 10, 5), Category.BELANJA),
            tx(2, TransactionType.EXPENSE, 300_000, LocalDate.of(2026, 10, 12), Category.MAKANAN),
            // November (periode terpilih, 30 hari): Pemasukan 2.5jt, Pengeluaran 600rb (Belanja 200rb, Makanan 400rb) -> Sisa 1.9jt
            tx(11, TransactionType.INCOME, 2_500_000, LocalDate.of(2026, 11, 1), Category.GAJI),
            tx(3, TransactionType.EXPENSE, 200_000, LocalDate.of(2026, 11, 3), Category.BELANJA),
            tx(4, TransactionType.EXPENSE, 250_000, LocalDate.of(2026, 11, 10), Category.MAKANAN),
            tx(5, TransactionType.EXPENSE, 150_000, LocalDate.of(2026, 11, 15), Category.MAKANAN),
        )
        val state = ActivityUiState(
            tab = ActivityTab.REPORT,
            today = today,
            assets = listOf(bca, gopay),
            transactions = list,
            selectedPeriod = nov,
        ).withReports()

        val data = buildChartData(state, ReportChartKind.EXPENSE)

        assertEquals(3, data.transactionCount)
        assertEquals(30, data.daysInPeriod)
        assertEquals(20_000L, data.dailyAverage) // 600_000 / 30
        // Unified net savings: 1.9jt - 1.1jt = hemat 800rb
        assertEquals(1_900_000L, data.netSavings?.currentNet)
        assertEquals(1_100_000L, data.netSavings?.previousNet)
        assertEquals(800_000L, data.netSavings?.diffFromPrevious)
        assertEquals(76, data.netSavings?.savingsRatePercent)
        assertEquals("Belanja", data.mostSaved?.label)
        assertEquals(-400_000L, data.mostSaved?.deltaAmount)
        assertEquals("exp_${Category.BELANJA.key}", data.mostSaved?.sliceKey)
        assertEquals("Makanan", data.mostOverspent?.label)
        assertEquals(100_000L, data.mostOverspent?.deltaAmount)
        assertEquals("exp_${Category.MAKANAN.key}", data.mostOverspent?.sliceKey)
        assertEquals(-400_000L, data.sliceOf("exp_${Category.BELANJA.key}")?.deltaFromPrevious)
        assertEquals(100_000L, data.sliceOf("exp_${Category.MAKANAN.key}")?.deltaFromPrevious)
    }

    @Test
    fun `expense report leaves comparison metrics null when previous period has no data`() {
        val list = listOf(
            tx(1, TransactionType.EXPENSE, 300_000, LocalDate.of(2026, 11, 10), Category.MAKANAN),
        )
        val state = ActivityUiState(
            tab = ActivityTab.REPORT,
            today = today,
            assets = listOf(bca),
            transactions = list,
            selectedPeriod = nov,
        ).withReports()

        val data = buildChartData(state, ReportChartKind.EXPENSE)

        assertEquals(1, data.transactionCount)
        assertEquals(10_000L, data.dailyAverage)
        assertNull(data.netSavings?.diffFromPrevious)
        assertNull(data.mostSaved)
        assertNull(data.mostOverspent)
    }

    @Test
    fun `income report groups slices and deltas by category instead of asset`() {
        val list = listOf(
            tx(1, TransactionType.INCOME, 5_000_000, LocalDate.of(2026, 10, 1), Category.GAJI, assetId = 1),
            tx(2, TransactionType.INCOME, 500_000, LocalDate.of(2026, 10, 10), Category.INVESTASI, assetId = 2),
            tx(3, TransactionType.INCOME, 5_000_000, LocalDate.of(2026, 11, 1), Category.GAJI, assetId = 2),
            tx(4, TransactionType.INCOME, 1_200_000, LocalDate.of(2026, 11, 15), Category.INVESTASI, assetId = 1),
        )
        val state = ActivityUiState(
            tab = ActivityTab.REPORT,
            today = today,
            assets = listOf(bca, gopay),
            transactions = list,
            selectedPeriod = nov,
        ).withReports()

        val data = buildChartData(state, ReportChartKind.INCOME)

        assertEquals(listOf("Gaji", "Investasi"), data.slices.map { it.label })
        assertEquals("inc_${Category.INVESTASI.key}", data.mostSaved?.sliceKey)
        assertEquals("Investasi", data.mostSaved?.label)
        assertEquals(700_000L, data.mostSaved?.deltaAmount)
    }
}
