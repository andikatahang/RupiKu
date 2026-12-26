package com.nucleus.rupiku.ui.transaction

import com.nucleus.rupiku.ai.ReceiptItem
import com.nucleus.rupiku.ai.TransactionDraft
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetChoice
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.PocketUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        budgets = listOf(BudgetChoice(1, "Makan", Category.MAKANAN, bcaUtama, today.minusDays(30), today, 100_000)),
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
    fun `tanggal kosong mempertahankan tanggal form dan nominal tidak positif dianggap tidak ada`() {
        val filled = form.withDraft(draft(amount = -5, date = null), today)
        assertEquals(form.date, filled.date)
        assertEquals(0L, filled.amountValue)
    }

    @Test
    fun `sumber yang disebut mengalahkan sumber bajet`() {
        assertEquals(FundSource(3, null), form.withDraft(draft(hint = "DANA"), today).source)
    }

    @Test
    fun `sumber tidak cocok memakai sumber bajet, tanpa keduanya memakai Utama`() {
        assertEquals(bcaUtama, form.withDraft(draft(hint = "OVO"), today).source)
        val other = form.copy(assets = form.assets.reversed())
        assertEquals(bcaUtama, other.withDraft(draft(category = Category.HIBURAN), today).source)
        assertEquals(bcaUtama, other.withDraft(draft(type = TransactionType.INCOME), today).source)
        assertNull(form.withDraft(draft(type = TransactionType.TRANSFER, category = null), today).source)
        // Tanpa kantong Utama: aset pertama, dan kantongnya jika sisanya tidak cukup.
        assertEquals(FundSource(2, 22), form.copy(assets = form.assets.drop(1)).withDraft(draft(category = Category.HIBURAN), today).source)
        assertNull(form.copy(assets = emptyList()).withDraft(draft(category = Category.HIBURAN), today).source)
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

    @Test
    fun `data yang tidak terbaca tidak menghapus isian pengguna`() {
        val typed = form.copy(category = Category.HIBURAN, amount = KeypadExpression.of(9_000), note = "Bioskop")
        val filled = typed.withDraft(draft(category = null, amount = null).copy(note = ""), today)
        assertEquals(Category.HIBURAN, filled.category)
        assertEquals(9_000L, filled.amountValue)
        assertEquals("Bioskop", filled.note)
    }

    @Test
    fun `pindai ulang saat mengubah transaksi tidak menimpa catatan lama`() {
        val stored = form.copy(editingId = 7, note = "Kopi · Untuk rapat")
        val filled = stored.withDraft(draft().copy(itemName = "Latte"), today)
        assertEquals("Kopi · Untuk rapat", filled.note)
        assertEquals("", filled.itemName)
    }

    @Test
    fun `data yang kosong disebut satu per satu`() {
        val blank = form.withDraft(draft(category = null, amount = null).copy(note = ""), today)
        assertEquals(listOf("nominal", "kategori"), blank.missingFields)
        assertEquals(emptyList<String>(), form.withDraft(draft(), today).missingFields)
        val transfer = form.withDraft(draft(type = TransactionType.TRANSFER, category = null, hint = "BCA"), today)
        assertEquals(listOf("kantong tujuan"), transfer.missingFields)
    }

    @Test
    fun `kategori dikenali walau belum ada bajetnya`() {
        val nongkrong = Category.custom(9, "Nongkrong", Category.HIBURAN, TransactionType.EXPENSE)
        val noBudget = form.copy(budgets = emptyList(), customCategories = listOf(nongkrong))
        val unknown = draft(category = null, hint = "DANA").copy(note = "")

        // Draf tanpa kategori dilengkapi dari ucapan, dan nama kategori kustom mengalahkan tebakan bawaan.
        assertEquals(Category.MINUMAN, noBudget.withDraft(unknown, today, "beli kopi 25rb").category)
        val custom = noBudget.withDraft(draft(hint = "DANA"), today, "nongkrong 25rb pakai DANA")
        assertEquals(nongkrong, custom.category)
        assertNull(custom.selectedBudget)
        assertTrue(custom.canSave)
    }

    @Test
    fun `draf tanpa sumber mempertahankan kantong yang sudah dipilih untuk jenis yang sama`() {
        val dana = FundSource(3, null)
        val chosen = form.copy(source = dana)
        assertEquals(dana, chosen.withDraft(draft(category = Category.HIBURAN), today).source)
        // Sumber bajet kategori tetap didahulukan.
        assertEquals(bcaUtama, chosen.withDraft(draft(), today).source)
        assertEquals(bcaUtama, chosen.withDraft(draft(type = TransactionType.INCOME, category = Category.GAJI), today).source)

        val transfer = chosen.copy(type = TransactionType.TRANSFER, target = bcaUtama)
        val filled = transfer.withDraft(draft(type = TransactionType.TRANSFER, category = null), today)
        assertEquals(dana, filled.source)
        assertEquals(bcaUtama, filled.target)
        assertNull(chosen.copy(target = bcaUtama).withDraft(draft(type = TransactionType.TRANSFER, category = null), today).target)
    }

    @Test
    fun `nama bajet yang disebut memilih bajet, kategori, dan sumbernya`() {
        val gocar = BudgetChoice(2, "Gocar", Category.TRANSPORTASI, null, today.minusDays(9), today, 50_000)
        val gojek = gocar.copy(id = 3, name = "Gojek", source = FundSource(3, null))
        val two = form.copy(budgets = listOf(gocar, gojek))
        val trip = draft(category = Category.LAINNYA).copy(note = "", itemName = "Ke kampus")

        val said = two.withDraft(trip, today, "naik gojek 25 ribu ke kampus")
        assertEquals(gojek, said.selectedBudget)
        assertEquals(Category.TRANSPORTASI, said.category)
        assertEquals(FundSource(3, null), said.source)

        val unclear = two.withDraft(trip.copy(category = Category.TRANSPORTASI), today, "ongkos 25 ribu")
        assertTrue(unclear.needsBudget)
        // Pengulangan suara tidak membawa bajet dari ucapan sebelumnya.
        assertTrue(said.withDraft(trip.copy(category = Category.TRANSPORTASI), today, "ongkos 25 ribu").needsBudget)
    }

    @Test
    fun `nama barang di struk tidak menentukan kategori kustom`() {
        val nongkrong = Category.custom(9, "Nongkrong", Category.HIBURAN, TransactionType.EXPENSE)
        val receipt = draft().copy(items = listOf(ReceiptItem("Nongkrong", 5_000)))
        assertEquals(Category.MAKANAN, form.copy(customCategories = listOf(nongkrong)).withDraft(receipt, today).category)
    }

    @Test
    fun `sumber dan tanggal dari draf dibuang saat diulang, pilihan pengguna bertahan`() {
        val filled = form.withDraft(draft(hint = "DANA"), today)
        val cleared = filled.withoutDraft(today)
        assertNull(cleared.source)
        assertEquals(today, cleared.date)

        val picked = filled
            .reduce(TransactionFormEvent.SourceSelected(bcaUtama))
            .reduce(TransactionFormEvent.DatePicked(today.minusDays(3)))
            .withoutDraft(today)
        assertEquals(bcaUtama, picked.source)
        assertEquals(today.minusDays(3), picked.date)
    }

    @Test
    fun `menukar kantong menjadikannya pilihan pengguna`() {
        val transfer = form.withDraft(draft(type = TransactionType.TRANSFER, category = null, hint = "DANA"), today)
            .reduce(TransactionFormEvent.TargetSelected(bcaUtama))
            .reduce(TransactionFormEvent.SwapTransferSources)
        assertEquals(bcaUtama, transfer.withoutDraft(today).source)
    }
}
