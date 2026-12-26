package com.nucleus.rupiku.ui.transaction

import com.nucleus.rupiku.ai.TransactionDraft
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.PocketUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SmartDraftTest {
    private val today = LocalDate.of(2026, 12, 22)
    private val bcaUtama = FundSource(1, 11)
    private val form = TransactionFormUiState(
        date = today.minusDays(5),
        assets = listOf(
            AssetUi(1, "BCA", AssetSource.BANK, 500_000, listOf(PocketUi(11, "Utama", 500_000))),
            AssetUi(2, "GoPay", AssetSource.EWALLET, 100_000, listOf(PocketUi(21, "Jajan", 10_000), PocketUi(22, "Makan", 90_000))),
            AssetUi(3, "DANA", AssetSource.EWALLET, 80_000, emptyList()),
        ),
        budgetSources = mapOf(Category.MAKANAN to bcaUtama),
    )

    private fun draft(
        type: TransactionType = TransactionType.EXPENSE,
        category: Category? = Category.MAKANAN,
        amount: Long? = 25_000,
        date: LocalDate? = today.minusDays(1),
        hint: String? = null,
    ) = TransactionDraft(type, category, amount, "Nasi goreng", date, hint, null, InputSource.RECEIPT)

    @Test
    fun `isi draf masuk ke field form`() {
        val filled = form.withDraft(draft(), today)
        assertEquals(TransactionType.EXPENSE, filled.type)
        assertEquals(Category.MAKANAN, filled.category)
        assertEquals(25_000L, filled.amountValue)
        assertEquals("Nasi goreng", filled.note)
        assertEquals(today.minusDays(1), filled.date)
        assertEquals(InputSource.RECEIPT, filled.inputSource)
    }

    @Test
    fun `tanggal kosong memakai hari ini dan nominal tidak positif dianggap tidak ada`() {
        val filled = form.withDraft(draft(amount = -5, date = null), today)
        assertEquals(today, filled.date)
        assertEquals(0L, filled.amountValue)
    }

    @Test
    fun `sumber yang disebut mengalahkan sumber bajet`() {
        assertEquals(FundSource(3, null), form.withDraft(draft(hint = "DANA"), today).source)
    }

    @Test
    fun `sumber tidak cocok memakai sumber bajet, tanpa keduanya kosong`() {
        assertEquals(bcaUtama, form.withDraft(draft(hint = "OVO"), today).source)
        assertNull(form.withDraft(draft(category = Category.HIBURAN), today).source)
        assertNull(form.withDraft(draft(type = TransactionType.INCOME), today).source)
    }

    @Test
    fun `aset tanpa sisa tak dialokasikan memakai kantong pertama yang cukup`() {
        assertEquals(FundSource(2, 22), form.withDraft(draft(hint = "GoPay"), today).source)
        // Pemasukan tidak memotong saldo, jadi tetap ke Tak dialokasikan.
        val income = draft(type = TransactionType.INCOME, category = Category.GAJI, hint = "GoPay")
        assertEquals(FundSource(2, null), form.withDraft(income, today).source)
    }

    @Test
    fun `tidak ada kantong yang cukup membiarkan sumber dan form tidak bisa disimpan`() {
        val filled = form.withDraft(draft(amount = 999_000, hint = "GoPay"), today)
        assertEquals(FundSource(2, null), filled.source)
        assertEquals(false, filled.canSave)
    }
}
