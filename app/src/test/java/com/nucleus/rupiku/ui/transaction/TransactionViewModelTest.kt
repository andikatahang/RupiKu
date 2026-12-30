package com.nucleus.rupiku.ui.transaction

import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nucleus.rupiku.ai.ReceiptItem
import com.nucleus.rupiku.ai.TransactionDraft
import com.nucleus.rupiku.ai.TransactionDraftParser
import com.nucleus.rupiku.data.receipt.ReceiptStore
import com.nucleus.rupiku.data.balance.InsufficientBalanceException
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.db.entity.TransactionItemEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.KeypadKey
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.testing.FakeAssetRepository
import com.nucleus.rupiku.ui.testing.FakeBudgetRepository
import com.nucleus.rupiku.ui.testing.FakeCustomCategoryDao
import com.nucleus.rupiku.ui.testing.FakeTransactionRepository
import com.nucleus.rupiku.ui.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 22)
    private val bcaUtama = FundSource(1, 11)
    private val gopay = FundSource(2, 21)

    private val transactions = FakeTransactionRepository()
    private val assets = FakeAssetRepository().apply {
        assets.value = listOf(
            AssetWithPockets(AssetEntity(1, "BCA", "BCA", "BANK", 500_000), listOf(PocketEntity(11, 1, "Utama", 500_000))),
            AssetWithPockets(AssetEntity(2, "GoPay", "GoPay", "EWALLET", 100_000), listOf(PocketEntity(21, 2, "Utama", 100_000))),
        )
    }
    private val budgets = FakeBudgetRepository().apply {
        budgets.value = listOf(budget(1, bcaUtama))
    }
    private val dao = FakeCustomCategoryDao()

    private val receipts = object : ReceiptStore {
        val deleted = mutableListOf<String>()
        var failDelete = false

        override fun newReceipt() = "receipts/struk_1.jpg"

        override fun uriFor(path: String): Uri = error("tidak dipakai di unit test")

        override suspend fun importFrom(uri: Uri): String = error("tidak dipakai di unit test")

        override suspend fun read(path: String) = byteArrayOf(1)

        override suspend fun delete(path: String) {
            if (failDelete) throw IOException()
            deleted += path
        }

        override suspend fun deleteAll() = Unit
    }

    private val fullDraft = TransactionDraft(
        TransactionType.EXPENSE, Category.MAKANAN, 32_000, "Kopi", null, "GoPay", null, InputSource.RECEIPT,
    )
    private var draft: suspend () -> TransactionDraft = { fullDraft }
    private val voiceDraft = TransactionDraft(
        TransactionType.EXPENSE, Category.MINUMAN, 28_000, "Kopi susu", null, "GoPay", null, InputSource.VOICE,
    )
    private val heard = mutableListOf<String>()
    private var spoken: suspend () -> TransactionDraft = { voiceDraft }
    private val parser = object : TransactionDraftParser {
        override suspend fun parseVoice(transcript: String, today: LocalDate): TransactionDraft {
            heard += transcript
            return spoken()
        }

        override suspend fun parseReceipt(imageBytes: ByteArray, today: LocalDate) = draft()
    }

    private fun budget(id: Long, source: FundSource) = BudgetWithUsage(
        BudgetEntity(
            id = id, name = "Makan $id", category = "makanan", sourceAssetId = source.assetId,
            sourcePocketId = source.pocketId, limitType = LimitType.RUPIAH, limitValue = BigDecimal(100_000),
            limitAmount = 100_000, period = BudgetPeriodType.MONTHLY, repeat = true, dailyMode = false,
            startDate = today.withDayOfMonth(1), endDate = today.withDayOfMonth(31),
        ),
        used = 0,
    )

    private fun TestScope.viewModel(
        id: Long? = null,
        initialType: TransactionType? = null,
        repository: TransactionRepository = transactions,
    ): TransactionViewModel {
        val store = PreferenceDataStoreFactory.create(
            scope = TestScope(main.dispatcher),
            produceFile = { File(folder.newFolder(), "prefs.preferences_pb") },
        )
        val categories = CategoryRepository(dao, UserPreferencesRepository(store))
        return TransactionViewModel(
            id, initialType, repository, assets, budgets, categories, MutableStateFlow(today),
            parser, receipts, TestScope(main.dispatcher),
        )
    }

    private val TransactionViewModel.state get() = uiState.value

    @Test
    fun `nama kategori yang ditolak menutup pop-up`() = runTest {
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.NewCategoryClicked)
        vm.onEvent(TransactionFormEvent.NewCategoryNameChanged("Gaji"))
        vm.onEvent(TransactionFormEvent.NewCategoryIconPicked(Category.HIBURAN))
        assertFalse(vm.state.canCreateCategory)
        vm.onEvent(TransactionFormEvent.NewCategoryConfirmed)

        assertNull(vm.state.sheet)
        assertNull(vm.state.message)
        assertTrue(dao.inserted.isEmpty())
    }

    @Test
    fun `tanpa aset setiap jenis transaksi meminta aset dulu`() = runTest {
        assertFalse(TransactionFormUiState(date = today, assets = emptyList()).needsAsset)
        assertFalse(TransactionFormUiState(date = today, assets = emptyList(), assetsLoaded = true, editingId = 1).needsAsset)
        assertFalse(viewModel().state.needsAsset)
        assets.assets.value = emptyList()
        val vm = viewModel()

        for ((type, event) in listOf(
            TransactionType.EXPENSE to TransactionFormEvent.CategorySelected(Category.MAKANAN),
            TransactionType.EXPENSE to TransactionFormEvent.CameraClicked,
            TransactionType.EXPENSE to TransactionFormEvent.VoiceClicked,
            TransactionType.INCOME to TransactionFormEvent.CategorySelected(Category.GAJI),
            TransactionType.INCOME to TransactionFormEvent.NewCategoryClicked,
            TransactionType.TRANSFER to TransactionFormEvent.SourceClicked,
            TransactionType.TRANSFER to TransactionFormEvent.KeypadPressed(KeypadKey.Digit(5)),
        )) {
            vm.onEvent(TransactionFormEvent.TypeSelected(type))
            vm.onEvent(event)
            assertEquals("$event", TxSheet.NEEDS_ASSET, vm.state.sheet)
            vm.onEvent(TransactionFormEvent.CloseSheet)
            assertEquals(listOf(null, null, 0L, type), listOf(vm.state.sheet, vm.state.category, vm.state.amountValue, vm.state.type))
        }

        assets.addAsset("Dompet", "", "CASH", 0)
        vm.onEvent(TransactionFormEvent.TypeSelected(TransactionType.INCOME))
        vm.onEvent(TransactionFormEvent.CategorySelected(Category.GAJI))
        assertEquals(TxSheet.AMOUNT, vm.state.sheet)
    }

    private fun TransactionViewModel.type(number: String) =
        number.forEach { onEvent(TransactionFormEvent.KeypadPressed(KeypadKey.Digit(it.digitToInt()))) }

    private fun TransactionViewModel.fillExpense(number: String = "25000") {
        onEvent(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        type(number)
        onEvent(TransactionFormEvent.AmountDone)
        onEvent(TransactionFormEvent.SourceSelected(bcaUtama))
    }

    private val stored = TransactionEntity(
        id = 7, type = TransactionType.EXPENSE, amount = 40_000, date = today.minusDays(2), recordedAt = 123,
        note = "Bensin", category = "transportasi", assetId = 2, pocketId = 21, receiptUri = "receipts/a.jpg",
        inputSource = InputSource.RECEIPT,
    )

    @Test
    fun `simpan pengeluaran menulis satu transaksi walau tombol diketuk dua kali`() = runTest {
        val vm = viewModel()
        vm.fillExpense()
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)

        val saved = transactions.added.single()
        assertEquals(25_000L, saved.amount)
        assertEquals("makanan", saved.category)
        assertEquals(today, saved.date)
        assertEquals(bcaUtama, FundSource(saved.assetId, saved.pocketId))
        assertEquals(SaveMorphStatus.SUCCESS, vm.state.saveStatus)

        vm.onEvent(TransactionFormEvent.SaveSettled)
        assertTrue(vm.state.isClosed)
        assertNull(vm.state.sheet)
    }

    @Test
    fun `selama menyimpan ketukan kedua dan perubahan isian diabaikan`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val vm = viewModel(
            repository = object : TransactionRepository by transactions {
                override suspend fun add(transaction: TransactionEntity, items: List<TransactionItemEntity>): Long {
                    gate.await()
                    return transactions.add(transaction, items)
                }
            },
        )
        vm.fillExpense()
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.SourceSelected(gopay))
        assertEquals(SaveMorphStatus.LOADING, vm.state.saveStatus)
        assertEquals(bcaUtama, vm.state.source)
        gate.complete(Unit)

        assertEquals(1, transactions.added.size)
    }

    @Test
    fun `bajet tidak mengikat sumber dana saat memilih kategori`() = runTest {
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        assertNull(vm.state.source)
    }

    @Test
    fun `data baru dari repository tidak menimpa isian`() = runTest {
        val vm = viewModel()
        vm.fillExpense()
        vm.onEvent(TransactionFormEvent.SourceSelected(gopay))
        budgets.budgets.value = listOf(budget(3, bcaUtama))
        assets.assets.value = assets.assets.value.toList().reversed()

        assertEquals(gopay, vm.state.source)
        assertEquals(25_000L, vm.state.amountValue)
    }

    @Test
    fun `pindah dana tanpa kategori dan tujuan terisi`() = runTest {
        val vm = viewModel(initialType = TransactionType.TRANSFER)
        assertEquals(TransactionType.TRANSFER, vm.state.type)
        vm.type("5000")
        vm.onEvent(TransactionFormEvent.SourceSelected(bcaUtama))
        vm.onEvent(TransactionFormEvent.TargetSelected(gopay))
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)

        val saved = transactions.added.single()
        assertNull(saved.category)
        assertEquals(gopay, FundSource(saved.toAssetId!!, saved.toPocketId))
    }

    @Test
    fun `mode ubah memuat nilai asli lalu update mempertahankan id dan struk`() = runTest {
        transactions.transactions.value = listOf(stored)
        val vm = viewModel(id = 7)
        assertEquals(40_000L, vm.state.amountValue)
        assertEquals(Category.TRANSPORTASI, vm.state.category)
        assertEquals(gopay, vm.state.originalSource)
        assertEquals(InputSource.RECEIPT, vm.state.inputSource)

        vm.onEvent(TransactionFormEvent.NoteChanged("Servis"))
        assets.assets.value = assets.assets.value.toList()
        assertEquals("Servis", vm.state.note)
        vm.onEvent(TransactionFormEvent.SaveClicked)

        val saved = transactions.updated.single()
        assertEquals(7L, saved.id)
        assertEquals("receipts/a.jpg", saved.receiptUri)
        assertEquals("Servis", saved.note)
        assertTrue(transactions.added.isEmpty())
    }

    @Test
    fun `transaksi yang tidak ada menutup form`() = runTest {
        assertTrue(viewModel(id = 99).state.isClosed)
    }

    @Test
    fun `saldo kurang memberi status error dan pesan`() = runTest {
        val vm = viewModel()
        vm.fillExpense()
        transactions.failure = InsufficientBalanceException(bcaUtama, 5_000)
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)

        assertEquals(SaveMorphStatus.ERROR, vm.state.saveStatus)
        assertEquals("Saldo BCA · Utama kurang Rp5.000. Pilih kantong lain atau pindah dana dulu.", vm.state.message)

        vm.onEvent(TransactionFormEvent.SaveSettled)
        assertEquals(SaveMorphStatus.IDLE, vm.state.saveStatus)
        assertFalse(vm.state.isClosed)
        assertNotNull(vm.state.message)
        vm.onEvent(TransactionFormEvent.MessageShown)
        assertNull(vm.state.message)
    }

    @Test
    fun `lembar ditutup saat error tidak membuat form macet`() = runTest {
        val vm = viewModel()
        vm.fillExpense()
        transactions.failure = IllegalStateException()
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.AmountClicked)
        vm.onEvent(TransactionFormEvent.CloseSheet)
        assertEquals(SaveMorphStatus.IDLE, vm.state.saveStatus)
        assertNull(vm.state.message)

        transactions.failure = null
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertEquals(1, transactions.added.size)
    }

    @Test
    fun `hapus yang membuat saldo minus membiarkan form terbuka`() = runTest {
        transactions.transactions.value = listOf(stored)
        val vm = viewModel(id = 7)
        transactions.failure = InsufficientBalanceException(gopay, 5_000)
        vm.onEvent(TransactionFormEvent.DeleteClicked)
        vm.onEvent(TransactionFormEvent.DeleteConfirmed)

        assertFalse(vm.state.isClosed)
        assertFalse(vm.state.confirmDelete)
        assertTrue(vm.state.message.orEmpty().endsWith("kurang Rp5.000. Pindah dana ke kantong itu dulu."))
    }

    @Test
    fun `hapus berhasil menutup form`() = runTest {
        transactions.transactions.value = listOf(stored)
        val vm = viewModel(id = 7)
        vm.onEvent(TransactionFormEvent.DeleteConfirmed)
        vm.onEvent(TransactionFormEvent.SaveClicked)

        assertEquals(listOf(7L), transactions.deleted)
        assertTrue(transactions.updated.isEmpty())
        assertTrue(vm.state.isClosed)
    }

    @Test
    fun `kategori baru tersimpan, terpilih, dan tidak dobel`() = runTest {
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.NewCategoryClicked)
        vm.onEvent(TransactionFormEvent.NewCategoryNameChanged("Nongkrong"))
        vm.onEvent(TransactionFormEvent.NewCategoryIconPicked(Category.HIBURAN))
        vm.onEvent(TransactionFormEvent.NewCategoryConfirmed)

        assertEquals("Nongkrong", dao.inserted.single().name)
        assertEquals("Nongkrong", vm.state.category?.label)
        assertEquals(1, vm.state.customCategories.size)
        assertEquals(TxSheet.AMOUNT, vm.state.sheet)
    }

    @Test
    fun `kategori gagal dibuat menutup lembar dengan pesan`() = runTest {
        val vm = viewModel()
        dao.failure = IllegalStateException()
        vm.onEvent(TransactionFormEvent.NewCategoryClicked)
        vm.onEvent(TransactionFormEvent.NewCategoryNameChanged("Nongkrong"))
        vm.onEvent(TransactionFormEvent.NewCategoryIconPicked(Category.HIBURAN))
        vm.onEvent(TransactionFormEvent.NewCategoryConfirmed)

        assertNull(vm.state.sheet)
        assertNotNull(vm.state.message)
    }

    private val photo = "receipts/struk_1.jpg"

    private fun TransactionViewModel.capture(path: String = photo) = onEvent(TransactionFormEvent.ReceiptCaptured(path))

    /** Sama dengan layar ditinggalkan: onCleared terpanggil. */
    private fun TransactionViewModel.clear() {
        val store = ViewModelStore()
        ViewModelProvider(store, viewModelFactory { initializer { this@clear } })[TransactionViewModel::class.java]
        store.clear()
    }

    private val scanFailed =
        "Foto struk sudah terlampir, tetapi belum bisa dibaca otomatis. Pembacaan struk butuh internet. " +
            "Isi nominal dan kategori secara manual."

    @Test
    fun `foto dipindai lalu ditinjau dan tersimpan beserta fotonya`() = runTest {
        val gate = CompletableDeferred<Unit>()
        draft = { gate.await(); fullDraft }
        val vm = viewModel()
        vm.capture()
        assertEquals(CameraCaptureStage.SCANNING, vm.state.cameraStage)
        gate.complete(Unit)

        assertTrue(vm.state.isReviewing)
        assertNull(vm.state.sheet)
        assertEquals(photo, vm.state.receiptUri)
        assertEquals(InputSource.RECEIPT, vm.state.inputSource)
        assertEquals(32_000L, vm.state.amountValue)
        assertEquals(gopay, vm.state.source)

        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.SaveSettled)
        vm.clear()
        assertEquals(photo, transactions.added.single().receiptUri)
        assertTrue(receipts.deleted.isEmpty())
    }

    @Test
    fun `struk yang tidak terbaca tetap membuka halaman konfirmasi dengan data kosong`() = runTest {
        for (result in listOf<suspend () -> TransactionDraft>(
            { fullDraft.copy(category = null, amount = null, note = "") },
            { throw IOException() },
        )) {
            draft = result
            val vm = viewModel()
            vm.capture()
            assertTrue(vm.state.isReviewing)
            assertNull(vm.state.sheet)
            assertEquals(photo, vm.state.receiptUri)
            assertEquals(listOf("nominal", "kategori"), vm.state.missingFields)
            assertEquals(scanFailed, vm.state.message)
        }
    }

    @Test
    fun `struk tanpa nominal mempertahankan data lain lalu dilengkapi pengguna`() = runTest {
        draft = { fullDraft.copy(amount = null, items = listOf(ReceiptItem("Kopi", 32_000))) }
        val vm = viewModel()
        vm.capture()
        assertEquals(Category.MAKANAN, vm.state.category)
        assertEquals(listOf(ReceiptItem("Kopi", 32_000)), vm.state.receiptItems)
        assertFalse(vm.state.canSave)

        vm.onEvent(TransactionFormEvent.AmountClicked)
        vm.type("32000")
        vm.onEvent(TransactionFormEvent.AmountDone)
        assertNull(vm.state.sheet)
        vm.onEvent(TransactionFormEvent.SourceClicked)
        vm.onEvent(TransactionFormEvent.SourceSelected(gopay))
        assertNull(vm.state.sheet)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertEquals(32_000L, transactions.added.single().amount)
    }

    @Test
    fun `catat manual melewati halaman konfirmasi sebelum tersimpan`() = runTest {
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        assertFalse(vm.state.isReviewing)

        vm.fillExpense()
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        assertTrue(vm.state.isReviewing)
        assertNull(vm.state.sheet)
        assertTrue(transactions.added.isEmpty())

        vm.onEvent(TransactionFormEvent.ReviewClosed)
        assertFalse(vm.state.isReviewing)
        assertEquals(25_000L, vm.state.amountValue)
        assertEquals(TxSheet.SOURCE, vm.state.sheet)
        assertEquals(bcaUtama, vm.state.source)

        // Pilihan selain sumber bajet juga bertahan.
        vm.onEvent(TransactionFormEvent.SourceSelected(gopay))
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        vm.onEvent(TransactionFormEvent.ReviewClosed)
        assertEquals(TxSheet.SOURCE, vm.state.sheet)
        assertEquals(gopay, vm.state.source)

        vm.onEvent(TransactionFormEvent.SourceSelected(bcaUtama))
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertEquals(25_000L, transactions.added.single().amount)
    }

    @Test
    fun `kembali dari konfirmasi setelah gagal simpan tidak membuat form macet`() = runTest {
        val vm = viewModel()
        vm.fillExpense()
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        transactions.failure = IllegalStateException()
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertNotNull(vm.state.message)

        vm.onEvent(TransactionFormEvent.ReviewClosed)
        assertEquals(SaveMorphStatus.IDLE, vm.state.saveStatus)
        assertNull(vm.state.message)
    }

    @Test
    fun `nama produk dan keterangan digabung saat disimpan`() = runTest {
        draft = { fullDraft.copy(note = "Untuk rapat", itemName = "Kopi") }
        val vm = viewModel()
        vm.capture()
        assertEquals("Makan 1", vm.state.selectedBudget?.name)
        vm.onEvent(TransactionFormEvent.ItemNameChanged("Kopi susu"))
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertEquals("Kopi susu · Untuk rapat", transactions.added.single().note)
        assertEquals(1L, transactions.added.single().budgetId)
    }

    @Test
    fun `isian suara yang dibatalkan tidak muncul lagi di kategori lain`() = runTest {
        val vm = viewModel()
        vm.speak()
        assertEquals(28_000L, vm.state.amountValue)
        vm.onEvent(TransactionFormEvent.ReviewClosed)
        vm.onEvent(TransactionFormEvent.CloseSheet)
        vm.assertDraftCleared()

        vm.onEvent(TransactionFormEvent.CategorySelected(Category.BELANJA))
        assertEquals(0L, vm.state.amountValue)
        assertEquals("", vm.state.note)
        assertNull(vm.state.source)
        assertEquals(InputSource.MANUAL, vm.state.inputSource)
    }

    @Test
    fun `tombol batal membuang isian dan foto, lalu form kembali ke pilihan kategori`() = runTest {
        val vm = viewModel()
        vm.capture()
        vm.onEvent(TransactionFormEvent.CancelClicked)
        vm.assertDraftCleared()
        assertFalse(vm.state.isReviewing)
        assertNull(vm.state.sheet)
        assertNull(vm.state.receiptUri)
        assertEquals(today, vm.state.date)
        assertEquals(2, vm.state.assets.size)
        assertEquals(listOf(photo), receipts.deleted)
    }

    @Test
    fun `barang struk bisa diubah, ditambah, dihapus, lalu ikut tersimpan`() = runTest {
        draft = { fullDraft.copy(items = listOf(ReceiptItem("Kopi", 10_000, 2), ReceiptItem("Diskon?", 1_000))) }
        val vm = viewModel()
        vm.capture()
        vm.onEvent(TransactionFormEvent.ItemClicked(0))
        assertEquals(ItemForm(0, "Kopi", "2", "10000"), vm.state.itemForm)
        vm.onEvent(TransactionFormEvent.ItemFormChanged(vm.state.itemForm.copy(quantity = "0")))
        vm.onEvent(TransactionFormEvent.ItemSaved)
        assertEquals(TxSheet.ITEM, vm.state.sheet)
        vm.onEvent(TransactionFormEvent.ItemFormChanged(vm.state.itemForm.copy(quantity = "3x")))
        vm.onEvent(TransactionFormEvent.ItemSaved)

        vm.onEvent(TransactionFormEvent.ItemClicked(1))
        vm.onEvent(TransactionFormEvent.ItemDeleted)
        vm.onEvent(TransactionFormEvent.ItemClicked(null))
        vm.onEvent(TransactionFormEvent.ItemFormChanged(ItemForm(name = " Roti ", unitPrice = "2.000")))
        vm.onEvent(TransactionFormEvent.ItemSaved)
        assertNull(vm.state.sheet)
        assertEquals(32_000L, vm.state.amountValue)

        vm.onEvent(TransactionFormEvent.SaveClicked)
        val saved = transactions.items.values.single().map { Triple(it.name, it.quantity, it.unitPrice) }
        assertEquals(listOf(Triple("Kopi", 3, 10_000L), Triple("Roti", 1, 2_000L)), saved)

        val edit = viewModel(id = transactions.added.single().id)
        assertEquals(listOf(ReceiptItem("Kopi", 10_000, 3), ReceiptItem("Roti", 2_000)), edit.state.receiptItems)
    }

    @Test
    fun `dua bajet sekategori wajib dipilih dan hanya satu yang tersimpan`() = runTest {
        budgets.budgets.value = listOf(budget(1, bcaUtama), budget(2, gopay))
        val vm = viewModel()
        vm.capture()
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertTrue(transactions.added.isEmpty())

        vm.onEvent(TransactionFormEvent.BudgetSelected(2))
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertEquals(2L, transactions.added.single().budgetId)
    }

    @Test
    fun `ubah transaksi mempertahankan bajet yang periodenya sudah berganti`() = runTest {
        val old = TransactionEntity(
            id = 7, type = TransactionType.EXPENSE, amount = 5_000, date = today.minusMonths(1), recordedAt = 0,
            note = "", category = "makanan", assetId = 1, pocketId = 11, budgetId = 1,
        )
        transactions.transactions.value = listOf(old)
        val vm = viewModel(id = 7)
        vm.onEvent(TransactionFormEvent.NoteChanged("Bakso"))
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertEquals(1L, transactions.updated.single().budgetId)
    }

    @Test
    fun `transaksi lama tanpa bajet tetap bisa diubah tanpa memilih`() = runTest {
        budgets.budgets.value = listOf(budget(1, bcaUtama), budget(2, gopay))
        transactions.transactions.value = listOf(
            TransactionEntity(
                id = 7, type = TransactionType.EXPENSE, amount = 5_000, date = today, recordedAt = 0,
                note = "", category = "makanan", assetId = 1, pocketId = 11,
            ),
        )
        val vm = viewModel(id = 7)
        assertTrue(vm.state.canSave)
        vm.onEvent(TransactionFormEvent.BudgetSelected(2))
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertEquals(2L, transactions.updated.single().budgetId)
    }

    private val second = "receipts/struk_2.jpg"

    private val receiptDraft = fullDraft.copy(
        amount = 50_000, itemName = "Latte", note = "Toko A", items = listOf(ReceiptItem("Latte", 50_000)),
    )

    private fun TransactionViewModel.assertDraftCleared() {
        assertEquals(0L, state.amountValue)
        assertNull(state.category)
        assertEquals("", state.itemName)
        assertEquals("", state.note)
        assertTrue(state.receiptItems.isEmpty())
    }

    @Test
    fun `pindai ulang tanpa nominal tidak membawa nominal struk sebelumnya`() = runTest {
        draft = { receiptDraft }
        val vm = viewModel()
        vm.capture()
        draft = { fullDraft.copy(amount = null, category = Category.BELANJA, note = "") }
        vm.capture(second)

        assertEquals(0L, vm.state.amountValue)
        assertEquals(Category.BELANJA, vm.state.category)
        assertEquals("", vm.state.note)
        assertEquals("", vm.state.itemName)
        assertTrue(vm.state.receiptItems.isEmpty())
    }

    @Test
    fun `pindai ulang yang tidak terbaca mengosongkan isian dari struk sebelumnya`() = runTest {
        for (result in listOf<suspend () -> TransactionDraft>(
            { fullDraft.copy(category = null, amount = null, note = "") },
            { throw IOException() },
        )) {
            draft = { receiptDraft }
            val vm = viewModel()
            vm.capture()
            draft = result
            vm.capture(second)
            vm.assertDraftCleared()
            assertEquals(bcaUtama, vm.state.source)
        }
    }

    @Test
    fun `ulangi suara tanpa nominal tidak membawa nominal ucapan sebelumnya`() = runTest {
        spoken = { voiceDraft.copy(amount = 25_000, note = "", itemName = "Kopi") }
        val vm = viewModel()
        vm.speak("kopi 25rb")
        spoken = { voiceDraft.copy(amount = null, note = "", itemName = "Roti") }
        vm.speak("roti")

        assertEquals(0L, vm.state.amountValue)
        assertEquals("Roti", vm.state.itemName)
    }

    @Test
    fun `isian yang diubah pengguna bertahan saat diulang`() = runTest {
        draft = { receiptDraft }
        val vm = viewModel()
        vm.capture()
        vm.onEvent(TransactionFormEvent.AmountClicked)
        vm.onEvent(TransactionFormEvent.KeypadPressed(KeypadKey.Digit(0)))
        vm.onEvent(TransactionFormEvent.AmountDone)
        vm.onEvent(TransactionFormEvent.CategorySelected(Category.HIBURAN))
        vm.onEvent(TransactionFormEvent.ItemNameChanged("Tiket"))
        vm.onEvent(TransactionFormEvent.NoteChanged("Bioskop"))
        draft = { throw IOException() }
        vm.capture(second)

        assertEquals(500_000L, vm.state.amountValue)
        assertEquals(Category.HIBURAN, vm.state.category)
        assertEquals("Tiket", vm.state.itemName)
        assertEquals("Bioskop", vm.state.note)
        assertTrue(vm.state.receiptItems.isEmpty())
    }

    @Test
    fun `isian draf tetap dikenali setelah pengeluaran tertunda kembali`() = runTest {
        val vm = viewModel()
        vm.transferFirst()
        vm.saveTransfer()
        draft = { throw IOException() }
        vm.capture(second)
        vm.assertDraftCleared()
    }

    @Test
    fun `kembali dari konfirmasi diabaikan selama menyimpan`() = runTest {
        val vm = viewModel(
            repository = object : TransactionRepository by transactions {
                override suspend fun add(transaction: TransactionEntity, items: List<TransactionItemEntity>): Long = CompletableDeferred<Long>().await()
            },
        )
        vm.fillExpense()
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.ReviewClosed)

        assertTrue(vm.state.isReviewing)
        assertNull(vm.state.sheet)
    }

    @Test
    fun `pindai kedua lalu simpan menghapus foto lama dan menyimpan yang baru`() = runTest {
        val vm = viewModel()
        vm.capture()
        vm.capture(second)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.clear()

        assertEquals(second, transactions.added.single().receiptUri)
        assertEquals(listOf(photo), receipts.deleted)
    }

    @Test
    fun `nama produk tidak ikut tersimpan di pindah dana`() = runTest {
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.ItemNameChanged("Kopi"))
        vm.onEvent(TransactionFormEvent.TypeSelected(TransactionType.TRANSFER))
        vm.type("5000")
        vm.onEvent(TransactionFormEvent.SourceSelected(bcaUtama))
        vm.onEvent(TransactionFormEvent.TargetSelected(gopay))
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertEquals("", transactions.added.single().note)
    }

    @Test
    fun `pindah dana dulu dari lembar sumber dana kembali ke lembar itu`() = runTest {
        val vm = viewModel()
        vm.fillExpense("150000")
        vm.onEvent(TransactionFormEvent.SourceSelected(gopay))
        vm.onEvent(TransactionFormEvent.TransferFirstClicked)
        vm.onEvent(TransactionFormEvent.SourceSelected(bcaUtama))
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        assertTrue(vm.state.isReviewing)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.SaveSettled)

        assertFalse(vm.state.isReviewing)
        assertEquals(TxSheet.SOURCE, vm.state.sheet)
        assertEquals(150_000L, vm.state.amountValue)
    }

    @Test
    fun `lembar ditutup saat memindai membatalkan dan hasil terlambat diabaikan`() = runTest {
        val gate = CompletableDeferred<Unit>()
        // NonCancellable: hasil tetap kembali walau sudah dibatalkan.
        draft = { withContext(NonCancellable) { gate.await() }; fullDraft }
        val vm = viewModel()
        vm.capture()
        vm.onEvent(TransactionFormEvent.CloseSheet)
        gate.complete(Unit)

        assertNull(vm.state.sheet)
        assertNull(vm.state.receiptUri)
        assertEquals(0L, vm.state.amountValue)
        assertEquals(listOf(photo), receipts.deleted)
    }

    @Test
    fun `ubah detail mempertahankan foto, keluar tanpa menyimpan menghapusnya`() = runTest {
        val vm = viewModel()
        vm.capture()
        vm.onEvent(TransactionFormEvent.AmountClicked)
        assertEquals(TxSheet.AMOUNT, vm.state.sheet)
        assertEquals(photo, vm.state.receiptUri)
        assertTrue(receipts.deleted.isEmpty())

        // Foto kedua yang batal tidak boleh ikut membuang yang pertama.
        draft = { awaitCancellation() }
        vm.onEvent(TransactionFormEvent.CameraClicked)
        vm.capture("receipts/struk_2.jpg")
        vm.onEvent(TransactionFormEvent.CloseSheet)
        assertEquals(photo, vm.state.receiptUri)
        assertEquals(listOf("receipts/struk_2.jpg"), receipts.deleted)

        vm.clear()
        assertEquals(listOf("receipts/struk_2.jpg", photo), receipts.deleted)
    }

    @Test
    fun `foto asli tidak hilang saat keluar, dan dihapus setelah penggantinya tersimpan`() = runTest {
        transactions.transactions.value = listOf(stored)
        val leaving = viewModel(id = 7)
        leaving.capture()
        leaving.clear()
        assertEquals(listOf(photo), receipts.deleted)

        receipts.deleted.clear()
        val vm = viewModel(id = 7)
        vm.capture()
        transactions.failure = IllegalStateException()
        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertTrue(receipts.deleted.isEmpty())
        vm.onEvent(TransactionFormEvent.SaveSettled)
        transactions.failure = null
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.clear()
        assertEquals(photo, transactions.updated.single().receiptUri)
        assertEquals(listOf("receipts/a.jpg"), receipts.deleted)
    }

    @Test
    fun `dibersihkan saat menyimpan tidak menghapus foto yang sedang disimpan`() = runTest {
        val vm = viewModel(
            repository = object : TransactionRepository by transactions {
                override suspend fun add(transaction: TransactionEntity, items: List<TransactionItemEntity>): Long = CompletableDeferred<Long>().await()
            },
        )
        vm.capture()
        vm.onEvent(TransactionFormEvent.SaveClicked)
        // Hasil kamera saat sibuk diabaikan, tetapi filenya tetap ikut dibersihkan.
        vm.capture("receipts/struk_2.jpg")
        assertEquals(photo, vm.state.receiptUri)
        vm.clear()
        assertEquals(listOf("receipts/struk_2.jpg"), receipts.deleted)
    }

    @Test
    fun `hapus transaksi menghapus fotonya, gagal hapus file tidak menggagalkan`() = runTest {
        transactions.transactions.value = listOf(stored)
        val vm = viewModel(id = 7)
        vm.onEvent(TransactionFormEvent.DeleteConfirmed)
        assertEquals(listOf("receipts/a.jpg"), receipts.deleted)

        transactions.transactions.value = listOf(stored)
        receipts.failDelete = true
        val failing = viewModel(id = 7)
        failing.onEvent(TransactionFormEvent.DeleteConfirmed)
        assertTrue(failing.state.isClosed)
        assertNull(failing.state.message)
    }

    @Test
    fun `hapus transaksi yang gagal tidak menghapus foto`() = runTest {
        transactions.transactions.value = listOf(stored)
        val vm = viewModel(id = 7)
        transactions.failure = IllegalStateException()
        vm.onEvent(TransactionFormEvent.DeleteConfirmed)
        assertTrue(receipts.deleted.isEmpty())
    }

    @Test
    fun `hasil kamera sebelum transaksi termuat diproses setelahnya`() = runTest {
        transactions.transactions.value = listOf(stored)
        val gate = CompletableDeferred<Unit>()
        val vm = viewModel(
            id = 7,
            repository = object : TransactionRepository by transactions {
                override suspend fun getById(id: Long): TransactionEntity? {
                    gate.await()
                    return transactions.getById(id)
                }
            },
        )
        vm.capture()
        assertNull(vm.state.sheet)
        gate.complete(Unit)

        assertTrue(vm.state.isReviewing)
        assertEquals(photo, vm.state.receiptUri)
    }

    @Test
    fun `izin ditolak menampilkan pesan dan memotret batal menghapus file kosong`() = runTest {
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.CameraClicked)
        vm.onEvent(TransactionFormEvent.InputUnavailable("Butuh izin."))
        assertEquals("Butuh izin.", vm.state.message)
        assertEquals(TxSheet.CAMERA, vm.state.sheet)

        vm.discardPhoto(photo)
        assertEquals(listOf(photo), receipts.deleted)
        assertEquals(CameraCaptureStage.CAPTURE, vm.state.cameraStage)
    }

    private val sentence = "beli kopi susu 28 ribu pakai GoPay"

    private fun TransactionViewModel.speak(text: String = sentence) {
        onEvent(TransactionFormEvent.VoiceClicked)
        onEvent(TransactionFormEvent.VoiceFinished(text))
    }

    @Test
    fun `ucapan diproses lalu ditinjau dan tersimpan`() = runTest {
        val gate = CompletableDeferred<Unit>()
        spoken = { gate.await(); voiceDraft }
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.VoiceClicked)
        vm.onEvent(TransactionFormEvent.VoicePartial("beli kopi"))
        assertEquals("beli kopi", vm.state.voiceTranscript)

        vm.onEvent(TransactionFormEvent.VoiceFinished(sentence))
        vm.onEvent(TransactionFormEvent.VoiceFinished(sentence))
        assertEquals(VoiceCaptureStage.PROCESSING, vm.state.voiceStage)
        gate.complete(Unit)

        assertEquals(listOf(sentence), heard)
        assertTrue(vm.state.isReviewing)
        assertNull(vm.state.sheet)
        assertEquals(sentence, vm.state.voiceTranscript)
        assertEquals(28_000L, vm.state.amountValue)
        assertEquals(gopay, vm.state.source)
        assertEquals(InputSource.VOICE, vm.state.inputSource)

        vm.onEvent(TransactionFormEvent.SaveClicked)
        assertEquals(InputSource.VOICE, transactions.added.single().inputSource)
    }

    @Test
    fun `draf suara tanpa nominal tetap ditinjau beserta transkripnya`() = runTest {
        spoken = { voiceDraft.copy(amount = null) }
        val vm = viewModel()
        vm.speak()

        assertTrue(vm.state.isReviewing)
        assertEquals(listOf("nominal"), vm.state.missingFields)
        assertEquals(sentence, vm.state.voiceTranscript)
        assertFalse(vm.state.canSave)
    }

    @Test
    fun `gagal mendengar atau memproses tetap di tahap mendengarkan, lalu bisa diulang`() = runTest {
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.VoiceClicked)
        vm.onEvent(TransactionFormEvent.VoiceFailed("Gagal."))
        assertEquals(VoiceCaptureStage.LISTENING, vm.state.voiceStage)
        assertEquals("Gagal.", vm.state.voiceError)

        val attempt = vm.state.voiceAttempt
        vm.onEvent(TransactionFormEvent.VoiceRetryClicked)
        assertNull(vm.state.voiceError)
        assertEquals(attempt + 1, vm.state.voiceAttempt)

        vm.onEvent(TransactionFormEvent.VoiceFinished("  "))
        assertNotNull(vm.state.voiceError)
        assertTrue(heard.isEmpty())

        spoken = { throw IOException() }
        vm.onEvent(TransactionFormEvent.VoiceRetryClicked)
        vm.onEvent(TransactionFormEvent.VoiceFinished(sentence))
        assertEquals(VoiceCaptureStage.LISTENING, vm.state.voiceStage)
        assertNotNull(vm.state.voiceError)
        assertEquals(sentence, vm.state.voiceTranscript)
    }

    @Test
    fun `lembar suara ditutup saat memproses membatalkan dan hasil terlambat diabaikan`() = runTest {
        val gate = CompletableDeferred<Unit>()
        spoken = { withContext(NonCancellable) { gate.await() }; voiceDraft }
        val vm = viewModel()
        vm.speak()
        vm.onEvent(TransactionFormEvent.CloseSheet)
        gate.complete(Unit)
        vm.onEvent(TransactionFormEvent.VoicePartial("telat"))
        vm.onEvent(TransactionFormEvent.VoiceFinished("telat"))
        vm.onEvent(TransactionFormEvent.VoiceFailed("telat"))

        assertNull(vm.state.sheet)
        assertEquals(0L, vm.state.amountValue)
        assertEquals("", vm.state.voiceTranscript)
        assertNull(vm.state.voiceError)
        assertEquals(listOf(sentence), heard)
    }

    @Test
    fun `suara yang dibatalkan tidak menghapus foto yang sudah terlampir`() = runTest {
        val vm = viewModel()
        vm.capture()
        vm.onEvent(TransactionFormEvent.AmountClicked)
        vm.onEvent(TransactionFormEvent.NoteChanged("Diedit"))
        vm.onEvent(TransactionFormEvent.CloseSheet)

        vm.onEvent(TransactionFormEvent.VoiceClicked)
        vm.onEvent(TransactionFormEvent.CloseSheet)
        spoken = { awaitCancellation() }
        vm.speak()
        vm.onEvent(TransactionFormEvent.CloseSheet)

        assertEquals(photo, vm.state.receiptUri)
        assertEquals("Diedit", vm.state.note)
        assertEquals(InputSource.RECEIPT, vm.state.inputSource)
        assertTrue(receipts.deleted.isEmpty())
    }

    /** Pengeluaran Rp150.000 hasil scan dari GoPay (saldo Rp100.000), lalu Pindah dana dulu. */
    private fun TransactionViewModel.transferFirst() {
        draft = { fullDraft.copy(amount = 150_000, itemName = "Kopi susu", items = listOf(ReceiptItem("Kopi", 150_000))) }
        capture()
        onEvent(TransactionFormEvent.AmountClicked)
        onEvent(TransactionFormEvent.DatePicked(this@TransactionViewModelTest.today.minusDays(1)))
        onEvent(TransactionFormEvent.AmountDone)
        onEvent(TransactionFormEvent.SourceSelected(gopay))
        onEvent(TransactionFormEvent.TransferFirstClicked)
    }

    private fun TransactionViewModel.assertExpenseDraft() {
        assertEquals(TransactionType.EXPENSE, state.type)
        assertNull(state.sheet)
        assertTrue(state.isReviewing)
        assertEquals("Kopi susu", state.itemName)
        assertEquals(listOf(ReceiptItem("Kopi", 150_000)), state.receiptItems)
        assertEquals(Category.MAKANAN, state.category)
        assertEquals(150_000L, state.amountValue)
        assertEquals("Kopi", state.note)
        assertEquals(this@TransactionViewModelTest.today.minusDays(1), state.date)
        assertEquals(gopay, state.source)
        assertNull(state.target)
        assertEquals(photo, state.receiptUri)
        assertEquals(InputSource.RECEIPT, state.inputSource)
        assertEquals(SaveMorphStatus.IDLE, state.saveStatus)
        assertFalse(state.isClosed)
    }

    private fun TransactionViewModel.saveTransfer() {
        onEvent(TransactionFormEvent.SourceSelected(bcaUtama))
        onEvent(TransactionFormEvent.ReviewClicked)
        onEvent(TransactionFormEvent.SaveClicked)
        onEvent(TransactionFormEvent.SaveClicked)
        onEvent(TransactionFormEvent.SaveSettled)
    }

    @Test
    fun `pindah dana dulu menyimpan kekurangan lalu kembali ke pengeluaran`() = runTest {
        val vm = viewModel()
        vm.transferFirst()

        assertEquals(TransactionType.TRANSFER, vm.state.type)
        assertNull(vm.state.sheet)
        assertEquals(gopay, vm.state.target)
        assertNull(vm.state.source)
        assertEquals(50_000L, vm.state.amountValue)
        assertEquals("", vm.state.note)
        assertEquals("", vm.state.itemName)
        assertTrue(vm.state.receiptItems.isEmpty())
        assertFalse(vm.state.isReviewing)
        assertEquals(this@TransactionViewModelTest.today.minusDays(1), vm.state.date)
        assertNull(vm.state.receiptUri)
        assertEquals(InputSource.MANUAL, vm.state.inputSource)

        vm.saveTransfer()

        val transfer = transactions.added.single()
        assertEquals(TransactionType.TRANSFER, transfer.type)
        assertEquals(50_000L, transfer.amount)
        assertNull(transfer.receiptUri)
        vm.assertExpenseDraft()
        assertTrue(receipts.deleted.isEmpty())

        assets.assets.value = assets.assets.value.map {
            if (it.asset.id != 2L) it
            else AssetWithPockets(it.asset.copy(balance = 150_000), listOf(PocketEntity(21, 2, "Utama", 150_000)))
        }
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.SaveSettled)
        vm.clear()

        assertEquals(photo, transactions.added.last().receiptUri)
        assertEquals(TransactionType.EXPENSE, transactions.added.last().type)
        assertTrue(vm.state.isClosed)
        assertTrue(receipts.deleted.isEmpty())
    }

    @Test
    fun `foto draf dihapus jika form ditinggalkan setelah pindah dana`() = runTest {
        val vm = viewModel()
        vm.transferFirst()
        vm.saveTransfer()
        vm.clear()
        assertEquals(listOf(photo), receipts.deleted)
    }

    @Test
    fun `pindah dana gagal mempertahankan draf, tab Pengeluaran mengembalikannya`() = runTest {
        val vm = viewModel()
        vm.transferFirst()
        transactions.failure = IllegalStateException()
        vm.saveTransfer()
        assertEquals(TransactionType.TRANSFER, vm.state.type)
        assertNotNull(vm.state.message)
        assertFalse(vm.state.isClosed)

        vm.onEvent(TransactionFormEvent.TypeSelected(TransactionType.EXPENSE))
        vm.assertExpenseDraft()
        assertNull(vm.state.message)
        assertTrue(receipts.deleted.isEmpty())
    }

    @Test
    fun `mode ubah tidak bisa diubah menjadi pindah dana lewat pindah dana dulu`() = runTest {
        transactions.transactions.value = listOf(stored)
        val vm = viewModel(id = 7)
        vm.onEvent(TransactionFormEvent.TransferFirstClicked)
        assertEquals(TransactionType.EXPENSE, vm.state.type)
        assertEquals(40_000L, vm.state.amountValue)
    }

    @Test
    fun `simpan dari form biasa tidak menyimpan apa pun`() = runTest {
        val vm = viewModel()
        vm.fillExpense()
        vm.onEvent(TransactionFormEvent.SaveClicked)

        assertTrue(transactions.added.isEmpty())
        assertEquals(SaveMorphStatus.IDLE, vm.state.saveStatus)
    }

    @Test
    fun `ulangi suara tidak membawa sumber dan tanggal ucapan sebelumnya`() = runTest {
        spoken = { voiceDraft.copy(date = today.minusDays(1)) }
        val vm = viewModel()
        vm.speak()
        assertEquals(gopay, vm.state.source)
        spoken = { voiceDraft.copy(category = Category.HIBURAN, sourceHint = null) }
        vm.speak("tiket bioskop")

        assertEquals(bcaUtama, vm.state.source)
        assertEquals(today, vm.state.date)
    }

    @Test
    fun `ulangi suara mempertahankan sumber dan tanggal pilihan pengguna`() = runTest {
        val vm = viewModel()
        vm.speak()
        vm.onEvent(TransactionFormEvent.SourceClicked)
        vm.onEvent(TransactionFormEvent.SourceSelected(bcaUtama))
        vm.onEvent(TransactionFormEvent.DatePicked(today.minusDays(3)))
        spoken = { voiceDraft.copy(category = Category.HIBURAN, sourceHint = null) }
        vm.speak("tiket bioskop")

        assertEquals(bcaUtama, vm.state.source)
        assertEquals(today.minusDays(3), vm.state.date)
    }

    @Test
    fun `kategori baru dari halaman konfirmasi tetap di halaman itu`() = runTest {
        val vm = viewModel()
        vm.fillExpense()
        vm.onEvent(TransactionFormEvent.ReviewClicked)
        vm.onEvent(TransactionFormEvent.CategoryFieldClicked)
        vm.onEvent(TransactionFormEvent.NewCategoryClicked)
        vm.onEvent(TransactionFormEvent.NewCategoryNameChanged("Nongkrong"))
        vm.onEvent(TransactionFormEvent.NewCategoryIconPicked(Category.HIBURAN))
        vm.onEvent(TransactionFormEvent.NewCategoryConfirmed)

        assertTrue(vm.state.isReviewing)
        assertNull(vm.state.sheet)
        assertEquals("Nongkrong", vm.state.category?.label)
        assertEquals(bcaUtama, vm.state.source)
    }

    @Test
    fun `keterangan transaksi dibatasi maksimal 8 kata`() = runTest {
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.NoteChanged("satu dua tiga empat lima enam tujuh delapan sembilan sepuluh"))
        assertEquals("satu dua tiga empat lima enam tujuh delapan", vm.state.note)

        // Spasi di akhir sebelum batas 8 kata tetap dipertahankan agar mengetik lancar.
        vm.onEvent(TransactionFormEvent.NoteChanged("beli kopi "))
        assertEquals("beli kopi ", vm.state.note)
    }
}
