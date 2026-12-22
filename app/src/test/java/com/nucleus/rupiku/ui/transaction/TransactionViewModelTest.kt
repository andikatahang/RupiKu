package com.nucleus.rupiku.ui.transaction

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.nucleus.rupiku.data.balance.InsufficientBalanceException
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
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
        budgets.value = listOf(budget(1, bcaUtama), budget(2, gopay))
    }
    private val dao = FakeCustomCategoryDao()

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
        return TransactionViewModel(id, initialType, repository, assets, budgets, categories, MutableStateFlow(today))
    }

    private val TransactionViewModel.state get() = uiState.value

    private fun TransactionViewModel.type(number: String) =
        number.forEach { onEvent(TransactionFormEvent.KeypadPressed(KeypadKey.Digit(it.digitToInt()))) }

    private fun TransactionViewModel.fillExpense(number: String = "25000") {
        onEvent(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        type(number)
        onEvent(TransactionFormEvent.AmountDone)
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
                override suspend fun add(transaction: TransactionEntity): Long {
                    gate.await()
                    return transactions.add(transaction)
                }
            },
        )
        vm.fillExpense()
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.SourceSelected(gopay))
        assertEquals(SaveMorphStatus.LOADING, vm.state.saveStatus)
        assertEquals(bcaUtama, vm.state.source)
        gate.complete(Unit)

        assertEquals(1, transactions.added.size)
    }

    @Test
    fun `dua bajet di kategori yang sama memakai sumber bajet pertama`() = runTest {
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.CategorySelected(Category.MAKANAN))
        assertEquals(bcaUtama, vm.state.source)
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
        vm.onEvent(TransactionFormEvent.SaveClicked)
        vm.onEvent(TransactionFormEvent.CloseSheet)
        assertEquals(SaveMorphStatus.IDLE, vm.state.saveStatus)
        assertNull(vm.state.message)

        transactions.failure = null
        vm.onEvent(TransactionFormEvent.AmountDone)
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

    @Test
    fun `suara dan kamera belum membuka alur palsu`() = runTest {
        val vm = viewModel()
        vm.onEvent(TransactionFormEvent.VoiceClicked)
        assertNull(vm.state.sheet)
        assertEquals("Input suara belum tersedia.", vm.state.message)
        vm.onEvent(TransactionFormEvent.CameraClicked)
        assertNull(vm.state.sheet)
        assertEquals("Foto struk belum tersedia.", vm.state.message)
    }
}
