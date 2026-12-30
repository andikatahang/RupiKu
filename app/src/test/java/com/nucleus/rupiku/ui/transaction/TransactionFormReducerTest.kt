package com.nucleus.rupiku.ui.transaction

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetChoice
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.model.available
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionFormReducerTest {
    private val base = TransactionFormUiState(
        date = SampleData.today, assets = SampleData.assets,
        budgets = listOf(BudgetChoice(1, "Makan", Category.MAKANAN, SampleData.bcaUtama, SampleData.today.minusDays(30), SampleData.today, 100_000)),
    )

    private fun TransactionFormUiState.type(vararg digits: Int) =
        digits.fold(this) { s, d -> s.reduce(TransactionFormEvent.KeypadPressed(KeypadKey.Digit(d))) }

    @Test fun `category with a budget asks for the budget before the amount`() {
        val s = base.reduce(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        assertEquals(TxSheet.BUDGET, s.sheet)
        assertTrue(s.closingDiscards)

        val picked = s.reduce(TransactionFormEvent.BudgetSelected(1))
        assertEquals(TxSheet.AMOUNT, picked.sheet)
        assertEquals(SampleData.bcaUtama, picked.source)

        val without = s.reduce(TransactionFormEvent.BudgetSelected(null))
        assertEquals(TxSheet.AMOUNT, without.sheet)
        assertNull(without.selectedBudget)
        assertNull(without.source)
    }

    @Test fun `category without a budget goes straight to the amount`() {
        assertEquals(TxSheet.AMOUNT, base.reduce(TransactionFormEvent.CategorySelected(Category.BELANJA)).sheet)
        val income = base.reduce(TransactionFormEvent.TypeSelected(TransactionType.INCOME))
        assertEquals(TxSheet.AMOUNT, income.reduce(TransactionFormEvent.CategorySelected(Category.GAJI)).sheet)
    }

    @Test fun `category without budget source leaves source empty`() {
        assertNull(base.reduce(TransactionFormEvent.CategorySelected(Category.BELANJA)).source)
    }

    private val gocar = BudgetChoice(2, "Gocar", Category.TRANSPORTASI, null, SampleData.today, SampleData.today, 50_000)
    private val gojek = gocar.copy(id = 3, name = "Gojek", source = SampleData.gopayUtama)

    private fun reviewTransport() = base.copy(budgets = base.budgets + gocar + gojek)
        .reduce(TransactionFormEvent.CategorySelected(Category.TRANSPORTASI)).type(9, 0, 0)
        .copy(source = SampleData.bcaUtama)
        .reduce(TransactionFormEvent.ReviewClicked)

    @Test fun `two budgets in a category must be chosen on the review page`() {
        val s = reviewTransport()
        assertTrue(s.isReviewing)
        assertNull(s.selectedBudget)
        assertFalse(s.canSave)
        assertEquals(listOf("bajet"), s.missingFields)

        val picked = s.reduce(TransactionFormEvent.BudgetClicked).reduce(TransactionFormEvent.BudgetSelected(gojek.id))
        assertEquals(gojek, picked.selectedBudget)
        assertNull(picked.sheet)
        assertTrue(picked.canSave)

        val without = s.reduce(TransactionFormEvent.BudgetSelected(null))
        assertNull(without.selectedBudget)
        assertTrue(without.canSave)
    }

    @Test fun `picked budget only replaces a source the user did not choose`() {
        val s = reviewTransport()
        assertEquals(SampleData.bcaUtama, s.reduce(TransactionFormEvent.BudgetSelected(gojek.id)).source)
        assertEquals(SampleData.gopayUtama, s.copy(isAutoSource = true).reduce(TransactionFormEvent.BudgetSelected(gojek.id)).source)

        // Bajet atau kategori baru tanpa sumber: isian otomatis kembali ke Utama, pilihan pengguna bertahan.
        val auto = s.copy(source = SampleData.gopayUtama, isAutoSource = true, isReviewing = true, budgets = listOf(gocar.copy(source = null)))
        assertEquals(SampleData.bcaUtama, auto.reduce(TransactionFormEvent.BudgetSelected(gocar.id)).source)
        assertEquals(SampleData.bcaUtama, auto.reduce(TransactionFormEvent.CategorySelected(Category.HIBURAN)).source)
        val chosen = auto.copy(isAutoSource = false)
        assertEquals(SampleData.gopayUtama, chosen.reduce(TransactionFormEvent.BudgetSelected(gocar.id)).source)
        assertEquals(SampleData.gopayUtama, chosen.reduce(TransactionFormEvent.CategorySelected(Category.HIBURAN)).source)
    }

    @Test fun `category, date, and type changes recompute the budget`() {
        val s = reviewTransport().reduce(TransactionFormEvent.BudgetSelected(gojek.id))
        assertEquals("Makan", s.reduce(TransactionFormEvent.CategorySelected(Category.MAKANAN)).selectedBudget?.name)
        assertNull(s.reduce(TransactionFormEvent.DatePicked(SampleData.today.minusDays(1))).selectedBudget)
        assertTrue(s.reduce(TransactionFormEvent.TypeSelected(TransactionType.INCOME)).budgetOptions.isEmpty())
    }

    @Test fun `amount done needs a positive amount`() {
        val s = base.reduce(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        assertEquals(s.sheet, s.reduce(TransactionFormEvent.AmountDone).sheet)
        assertEquals(TxSheet.SOURCE, s.type(5).reduce(TransactionFormEvent.AmountDone).sheet)
    }

    @Test fun `insufficient source cannot be saved`() {
        val s = base.reduce(TransactionFormEvent.CategorySelected(Category.BELANJA))
            .type(1, 5, 0, 0, 0, 0).reduce(TransactionFormEvent.SourceSelected(FundSource(2, 21)))
        assertFalse(s.isSourceSufficient)
        assertFalse(s.canSave)
    }

    @Test fun `income follows category then amount then source`() {
        val s = base.reduce(TransactionFormEvent.TypeSelected(TransactionType.INCOME))
        assertNull(s.sheet)
        val picked = s.reduce(TransactionFormEvent.CategorySelected(Category.GAJI))
        assertEquals(Category.GAJI, picked.category)
        assertEquals(TxSheet.AMOUNT, picked.sheet)
        assertNull(picked.source)
        val src = picked.type(1).reduce(TransactionFormEvent.AmountDone)
        assertEquals(TxSheet.SOURCE, src.sheet)
        assertTrue(src.closingDiscards)
    }

    @Test fun `transfer first fills the shortfall and keeps the expense`() {
        val expense = base.reduce(TransactionFormEvent.CategorySelected(Category.BELANJA)).type(9, 0, 0, 0, 0, 0, 0)
            .reduce(TransactionFormEvent.SourceSelected(FundSource(2, 21)))
        val s = expense.reduce(TransactionFormEvent.TransferFirstClicked)
        assertEquals(TransactionType.TRANSFER, s.type)
        assertEquals(FundSource(2, 21), s.target)
        assertEquals(9_000_000L - base.assets.available(FundSource(2, 21)), s.amountValue)
        assertNull(s.source)
        assertNull(s.sheet)
        assertEquals(expense, s.expenseDraft)
    }

    @Test fun `transfer first without a pocket takes the full amount`() {
        val s = base.reduce(TransactionFormEvent.CategorySelected(Category.HIBURAN)).type(9)
            .reduce(TransactionFormEvent.TransferFirstClicked)
        assertNull(s.target)
        assertEquals(9L, s.amountValue)
    }

    @Test fun `transfer needs different source and target`() {
        val s = base.reduce(TransactionFormEvent.TypeSelected(TransactionType.TRANSFER)).type(5)
            .reduce(TransactionFormEvent.SourceSelected(SampleData.bcaUtama))
            .reduce(TransactionFormEvent.TargetSelected(SampleData.bcaUtama))
        assertFalse(s.canSave)
        assertTrue(s.reduce(TransactionFormEvent.TargetSelected(SampleData.gopayUtama)).canSave)
    }

    @Test fun `editing keeps selected source when changing category and closes sheet`() {
        val editing = base.copy(
            editingId = 3L,
            category = Category.TRANSPORTASI,
            amount = KeypadExpression.of(150_000),
            source = SampleData.bcaUtama,
            sheet = TxSheet.CATEGORY,
        )
        val updated = editing.reduce(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        assertEquals(Category.MAKANAN, updated.category)
        assertEquals(SampleData.bcaUtama, updated.source)
        assertNull(updated.sheet)
    }

    @Test fun `date picker open pick and dismiss`() {
        val opened = base.reduce(TransactionFormEvent.DateClicked)
        assertTrue(opened.datePickerOpen)
        val newDate = SampleData.today.minusDays(3)
        val picked = opened.reduce(TransactionFormEvent.DatePicked(newDate))
        assertFalse(picked.datePickerOpen)
        assertEquals(newDate, picked.date)
        assertFalse(opened.reduce(TransactionFormEvent.DateDismissed).datePickerOpen)
    }

    private val gopay = SampleData.gopayUtama // saldo 115.000

    private fun editing(type: TransactionType, original: Long, amount: Long = original) = base.copy(
        editingId = 9L, type = type, amount = KeypadExpression.of(amount), source = gopay,
        originalType = type, originalAmount = original, originalSource = gopay,
    )

    @Test fun `unchanged edit of an expense above the pocket balance is allowed`() {
        assertTrue(editing(TransactionType.EXPENSE, 120_000).copy(category = Category.MAKANAN).canSave)
    }

    @Test fun `raising an expense beyond balance plus original is blocked`() {
        val s = editing(TransactionType.EXPENSE, 120_000, 236_000).copy(category = Category.MAKANAN)
        assertFalse(s.isSourceSufficient)
        assertTrue(s.copy(amount = KeypadExpression.of(235_000)).isSourceSufficient)
    }

    @Test fun `moving an expense to another pocket gets no original credit`() {
        val s = editing(TransactionType.EXPENSE, 120_000).copy(source = SampleData.bcaTabungan)
        assertFalse(s.copy(amount = KeypadExpression.of(600_000)).isSourceSufficient)
    }

    @Test fun `lowering an income below what the pocket can give back is blocked`() {
        assertTrue(editing(TransactionType.INCOME, 300_000).copy(category = Category.GAJI).isSourceSufficient)
        assertTrue(editing(TransactionType.INCOME, 300_000, 250_000).copy(category = Category.GAJI).isSourceSufficient)
        assertFalse(editing(TransactionType.INCOME, 300_000, 100_000).copy(category = Category.GAJI).isSourceSufficient)
    }

    @Test fun `moving an income to another pocket needs the full original back`() {
        val s = editing(TransactionType.INCOME, 300_000).copy(source = SampleData.bcaUtama)
        assertFalse(s.isSourceSufficient)
    }

    @Test fun `switching to income or transfer clears category and auto-filled source`() {
        val s = base.reduce(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        val income = s.reduce(TransactionFormEvent.TypeSelected(TransactionType.INCOME))
        assertNull(income.category)
        assertNull(income.source)
        val manual = s.reduce(TransactionFormEvent.SourceSelected(gopay))
            .reduce(TransactionFormEvent.TypeSelected(TransactionType.TRANSFER))
        assertNull(manual.category)
        assertEquals(gopay, manual.source)
    }

    @Test fun `original source stays selectable credit only for the same pocket of a debit edit`() {
        val s = editing(TransactionType.EXPENSE, 120_000)
        assertEquals(120_000L, s.debitCredit(gopay))
        assertEquals(0L, s.debitCredit(SampleData.bcaUtama))
        assertEquals(0L, editing(TransactionType.INCOME, 120_000).debitCredit(gopay))
        assertEquals(0L, base.debitCredit(gopay))
    }

    @Test fun `swapping transfer sources exchanges source and target`() {
        val s = base.reduce(TransactionFormEvent.TypeSelected(TransactionType.TRANSFER))
            .reduce(TransactionFormEvent.SourceSelected(SampleData.bcaUtama))
            .reduce(TransactionFormEvent.TargetSelected(SampleData.gopayUtama))
            .reduce(TransactionFormEvent.SwapTransferSources)
        assertEquals(SampleData.gopayUtama, s.source)
        assertEquals(SampleData.bcaUtama, s.target)
    }

    @Test fun `voice and camera actions open their respective sheets`() {
        val voice = base.reduce(TransactionFormEvent.VoiceClicked)
        assertEquals(TxSheet.VOICE, voice.sheet)
        assertEquals(VoiceCaptureStage.LISTENING, voice.voiceStage)

        val cam = base.reduce(TransactionFormEvent.CameraClicked)
        assertEquals(TxSheet.CAMERA, cam.sheet)
        assertEquals(CameraCaptureStage.CAPTURE, cam.cameraStage)

        val captured = base.reduce(TransactionFormEvent.ReceiptCaptured("receipts/struk_1.jpg"))
        assertEquals(TxSheet.CAMERA, captured.sheet)
        assertEquals(CameraCaptureStage.SCANNING, captured.cameraStage)
        val transfer = base.reduce(TransactionFormEvent.TypeSelected(TransactionType.TRANSFER))
        assertNull(transfer.reduce(TransactionFormEvent.AmountClicked).sheet)
    }

    @Test fun `income requires category and preserves shared Transfer category across expense and income`() {
        val noCat = base.reduce(TransactionFormEvent.TypeSelected(TransactionType.INCOME))
            .type(5)
            .reduce(TransactionFormEvent.SourceSelected(SampleData.bcaUtama))
        assertFalse(noCat.canSave)
        val withCat = base.reduce(TransactionFormEvent.TypeSelected(TransactionType.INCOME))
            .reduce(TransactionFormEvent.CategorySelected(Category.CASHBACK))
            .type(5)
            .reduce(TransactionFormEvent.SourceSelected(SampleData.bcaUtama))
        assertTrue(withCat.canSave)

        val fromExpenseTransfer = base.reduce(TransactionFormEvent.CategorySelected(Category.TRANSFER))
            .reduce(TransactionFormEvent.TypeSelected(TransactionType.INCOME))
        assertEquals(Category.TRANSFER, fromExpenseTransfer.category)

        val toPindahDana = fromExpenseTransfer.reduce(TransactionFormEvent.TypeSelected(TransactionType.TRANSFER))
        assertNull(toPindahDana.category)
    }

    @Test fun `plus Baru opens an empty new category sheet`() {
        val s = base.copy(newCategoryName = "lama", newCategoryIcon = Category.AIR)
            .reduce(TransactionFormEvent.NewCategoryClicked)
        assertEquals(TxSheet.NEW_CATEGORY, s.sheet)
        assertEquals("", s.newCategoryName)
        assertNull(s.newCategoryIcon)
        assertFalse(s.canCreateCategory)
    }

    @Test fun `new category needs a valid name and an icon`() {
        val s = base.reduce(TransactionFormEvent.NewCategoryClicked)
            .reduce(TransactionFormEvent.NewCategoryNameChanged("Nongkrong"))
        assertFalse(s.canCreateCategory)
        val ready = s.reduce(TransactionFormEvent.NewCategoryIconPicked(Category.HIBURAN))
        assertTrue(ready.canCreateCategory)
        assertFalse(ready.reduce(TransactionFormEvent.NewCategoryNameChanged("Makanan")).canCreateCategory)
    }

    @Test fun `name input is capped at 20 characters`() {
        val s = base.reduce(TransactionFormEvent.NewCategoryNameChanged("a".repeat(25)))
        assertEquals(20, s.newCategoryName.length)
    }

    @Test fun `created category is added, selected and opens the amount sheet`() {
        val created = Category.custom(7, "Nongkrong", Category.HIBURAN, TransactionType.EXPENSE)
        val s = base.reduce(TransactionFormEvent.NewCategoryClicked)
            .reduce(TransactionFormEvent.CustomCategoryCreated(created))
        assertEquals(listOf(created), s.customCategories)
        assertEquals(created, s.category)
        assertEquals(TxSheet.AMOUNT, s.sheet)
        assertNull(s.source)
    }

    @Test fun `switching type keeps a custom category of the same type only`() {
        val created = Category.custom(7, "Nongkrong", Category.HIBURAN, TransactionType.EXPENSE)
        val s = base.reduce(TransactionFormEvent.CustomCategoryCreated(created)).reduce(TransactionFormEvent.CloseSheet)
        assertEquals(created, s.reduce(TransactionFormEvent.TypeSelected(TransactionType.EXPENSE)).category)
        assertNull(s.reduce(TransactionFormEvent.TypeSelected(TransactionType.INCOME)).category)
    }

    @Test fun `category grid follows the order from the Kategori page`() {
        val s = base.copy(categoryOrder = listOf("sewa", "gaji"))
        assertEquals(Category.SEWA, s.categoryChoices.first())
        assertEquals(Category.LAINNYA, s.categoryChoices.last())
        assertEquals(Category.GAJI, s.reduce(TransactionFormEvent.TypeSelected(TransactionType.INCOME)).categoryChoices.first())
    }

    @Test fun `created category already delivered by the flow is not listed twice`() {
        val created = Category.custom(7, "Nongkrong", Category.HIBURAN, TransactionType.EXPENSE)
        val s = base.copy(customCategories = listOf(created))
            .reduce(TransactionFormEvent.CustomCategoryCreated(created))
        assertEquals(listOf(created), s.customCategories)
    }

    @Test fun `balance drop from a successful save does not flag the source as insufficient`() {
        val s = base.copy(source = gopay, amount = KeypadExpression.of(200_000))
        assertFalse(s.isSourceSufficient)
        assertTrue(s.copy(saveStatus = SaveMorphStatus.SUCCESS).isSourceSufficient)
    }
}
