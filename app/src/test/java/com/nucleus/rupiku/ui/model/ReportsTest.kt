package com.nucleus.rupiku.ui.model

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.report.DateRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ReportsTest {
    private val december = YearMonth.of(2026, 12)
    private val today = LocalDate.of(2026, 12, 22)

    private fun tx(
        date: LocalDate,
        amount: Long,
        type: TransactionType = TransactionType.EXPENSE,
        assetId: Long = 1,
        category: Category? = Category.MAKANAN,
    ) = TransactionUi(0, type, amount, date, category, "", FundSource(assetId, null))

    private fun dec(day: Int) = LocalDate.of(2026, 12, day)
    private fun nov(day: Int) = LocalDate.of(2026, 11, day)

    @Test
    fun `bulanan hanya pengeluaran bulan itu dibanding bulan sebelumnya`() {
        val report = expenseReport(
            listOf(
                tx(dec(1), 30_000),
                tx(dec(31), 70_000, category = Category.BELANJA),
                tx(nov(30), 40_000),
                tx(dec(2), 999, TransactionType.TRANSFER, category = null),
                tx(dec(2), 888, TransactionType.INCOME, category = Category.GAJI),
            ),
            ReportRange.MONTHLY, december, today,
        )
        assertEquals("Desember", report.periodLabel)
        assertEquals(100_000L, report.total)
        assertEquals("November", report.previousLabel)
        assertEquals(40_000L, report.previousTotal)
        assertEquals(
            listOf(ReportItemUi(Category.BELANJA, 70_000, 70), ReportItemUi(Category.MAKANAN, 30_000, 30)),
            report.items,
        )
    }

    @Test
    fun `mingguan memakai Senin sampai Minggu`() {
        assertEquals(DateRange(dec(21), dec(27)), reportDates(ReportRange.WEEKLY, december, today))
        assertEquals(DateRange(dec(14), dec(20)), previousDates(ReportRange.WEEKLY, december, today))
        val report = expenseReport(listOf(tx(dec(21), 10), tx(dec(20), 7)), ReportRange.WEEKLY, december, today)
        assertEquals("21–27 Des", report.periodLabel)
        assertEquals(10L, report.total)
        assertEquals("14–20 Des", report.previousLabel)
        assertEquals(7L, report.previousTotal)
    }

    @Test
    fun `minggu yang melintasi bulan tetap utuh`() {
        val report = expenseReport(listOf(tx(nov(30), 5_000)), ReportRange.WEEKLY, december, dec(1))
        assertEquals("30 Nov–6 Des", report.periodLabel)
        assertEquals(5_000L, report.total)
    }

    @Test
    fun `pemasukan dikelompokkan per aset dan terbesar dulu`() {
        val assets = listOf(
            AssetUi(1, "BCA", AssetSource.BANK, 0, emptyList()),
            AssetUi(2, "GoPay", AssetSource.EWALLET, 0, emptyList()),
        )
        val report = incomeReport(
            listOf(
                tx(dec(3), 100_000, TransactionType.INCOME, 1),
                tx(dec(4), 200_000, TransactionType.INCOME, 2),
                tx(dec(5), 100_000, TransactionType.INCOME, 2),
                tx(nov(4), 50_000, TransactionType.INCOME, 1),
                tx(dec(6), 9_000),
            ),
            assets, ReportRange.MONTHLY, december, today,
        )
        assertEquals(
            IncomeReportUi(
                total = 400_000,
                previousLabel = "November",
                previousTotal = 50_000,
                items = listOf(
                    IncomeItemUi(2, "GoPay", AssetSource.EWALLET, 300_000, 75),
                    IncomeItemUi(1, "BCA", AssetSource.BANK, 100_000, 25),
                ),
            ),
            report,
        )
    }

    @Test
    fun `tanpa pemasukan laporannya kosong`() {
        val report = incomeReport(listOf(tx(dec(6), 9_000)), emptyList(), ReportRange.MONTHLY, december, today)
        assertEquals(0L, report.total)
        assertEquals(emptyList<IncomeItemUi>(), report.items)
    }
}
