package com.nucleus.rupiku.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.db.entity.CustomCategoryEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RupiKuDatabaseTest {
    private lateinit var db: RupiKuDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RupiKuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun assetInsertReturnsIdUpdateAndDelete() = runTest {
        val id = db.assetDao().insert(
            AssetEntity(name = "BCA", provider = "BCA", source = AssetEntity.SOURCE_BANK, balance = 5_000_000L),
        )
        assertTrue(id > 0)
        assertEquals(5_000_000L, db.assetDao().observeById(id).first()?.balance)

        db.assetDao().updateBalance(id, 4_750_000L)
        assertEquals(4_750_000L, db.assetDao().getById(id)?.balance)

        val entity = db.assetDao().getById(id)!!
        db.assetDao().delete(entity)
        assertTrue(db.assetDao().observeAll().first().isEmpty())
    }

    @Test
    fun deletingAssetCascadesToPockets() = runTest {
        val assetId = db.assetDao().insert(
            AssetEntity(name = "GoPay", provider = "GoPay", source = AssetEntity.SOURCE_EWALLET, balance = 300_000L),
        )
        db.pocketDao().insert(PocketEntity(assetId = assetId, name = "Utama", balance = 200_000L))
        db.pocketDao().insert(PocketEntity(assetId = assetId, name = "Darurat", balance = 100_000L))
        assertEquals(2, db.pocketDao().observeByAsset(assetId).first().size)

        db.assetDao().delete(db.assetDao().getById(assetId)!!)
        assertTrue(db.pocketDao().getAll().isEmpty())
    }

    @Test
    fun transactionQueriesFilterByMonthYearsExpenseSumAndAssetCount() = runTest {
        val bca = db.assetDao().insert(
            AssetEntity(name = "BCA", provider = "BCA", source = AssetEntity.SOURCE_BANK, balance = 5_000_000L),
        )
        val gopay = db.assetDao().insert(
            AssetEntity(name = "GoPay", provider = "GoPay", source = AssetEntity.SOURCE_EWALLET, balance = 200_000L),
        )
        val pocket = db.pocketDao().insert(PocketEntity(assetId = bca, name = "Makan", balance = 500_000L))

        val expense1 = db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 25_000L,
                date = LocalDate.of(2026, 12, 10),
                recordedAt = 1_000L,
                note = "Nasi goreng",
                category = Category.MAKANAN.key,
                assetId = bca,
                pocketId = pocket,
            ),
        )
        val expense2 = db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 40_000L,
                date = LocalDate.of(2026, 12, 10),
                recordedAt = 1_000L,
                note = "Ayam geprek",
                category = Category.MAKANAN.key,
                assetId = gopay,
            ),
        )
        // Pemasukan & pindah dana tidak boleh masuk sum pengeluaran kategori
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.INCOME,
                amount = 1_000_000L,
                date = LocalDate.of(2026, 12, 11),
                recordedAt = 1_000L,
                note = "Uang saku",
                category = null,
                assetId = bca,
            ),
        )
        val transferId = db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.TRANSFER,
                amount = 100_000L,
                date = LocalDate.of(2025, 11, 5),
                recordedAt = 1_000L,
                note = "Top up",
                category = null,
                assetId = bca,
                toAssetId = gopay,
                toPocketId = pocket,
            ),
        )

        val dec = db.transactionDao().observeByMonth(
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 31),
        ).first()
        assertEquals(3, dec.size)
        // Tanggal sama diurutkan id DESC
        assertEquals(expense2, dec[1].id)
        assertEquals(expense1, dec[2].id)

        assertEquals(listOf(2026, 2025), db.transactionDao().observeAvailableYears().first())
        assertEquals(
            65_000L,
            db.transactionDao().getExpenseSumByCategory(
                Category.MAKANAN.key,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
            ),
        )
        assertEquals(3, db.transactionDao().countByAsset(bca))
        assertEquals(2, db.transactionDao().countByAsset(gopay))
        assertEquals(2, db.transactionDao().countByDate(LocalDate.of(2026, 12, 10)))
        assertEquals(0, db.transactionDao().countByDate(LocalDate.of(2026, 12, 12)))

        db.transactionDao().clearPocketReferences(pocket)
        assertNull(db.transactionDao().getById(expense1)?.pocketId)
        assertNull(db.transactionDao().getById(transferId)?.toPocketId)
    }

    @Test
    fun transactionKeepsRecordedAtAndInputSource() = runTest {
        val manual = TransactionEntity(
            type = TransactionType.EXPENSE,
            amount = 25_000L,
            date = LocalDate.of(2026, 12, 1),
            recordedAt = 1_797_900_000_000L,
            note = "Kopi",
            category = Category.MINUMAN.key,
            assetId = 1L,
        )
        val manualId = db.transactionDao().insert(manual)
        val voiceId = db.transactionDao().insert(manual.copy(inputSource = InputSource.VOICE))

        assertEquals(manual.copy(id = manualId), db.transactionDao().getById(manualId))
        assertEquals(InputSource.MANUAL, db.transactionDao().getById(manualId)?.inputSource)
        assertEquals(InputSource.VOICE, db.transactionDao().getById(voiceId)?.inputSource)
    }

    @Test
    fun customCategoriesKeepOrderAndNeverReuseIds() = runTest {
        val dao = db.customCategoryDao()
        val nongkrong = CustomCategoryEntity(
            name = "Nongkrong",
            iconKey = Category.MINUMAN.key,
            type = TransactionType.EXPENSE,
            createdAt = 100L,
        )
        val first = dao.insert(nongkrong)
        val second = dao.insert(nongkrong.copy(name = "Freelance", type = TransactionType.INCOME))

        assertEquals(nongkrong.copy(id = first), dao.observeAll().first().first())
        assertEquals(listOf("Nongkrong", "Freelance"), dao.getAll().map { it.name })

        dao.deleteAll()
        assertTrue(dao.getAll().isEmpty())
        assertTrue(dao.insert(nongkrong) > second)
    }

    @Test
    fun multipleActiveBudgetsPerCategoryAndFinishedExcluded() = runTest {
        val dailyId = db.budgetDao().insert(
            BudgetEntity(
                name = "Makan harian",
                category = Category.MAKANAN.key,
                sourceAssetId = 1L,
                sourcePocketId = 10L,
                limitType = LimitType.RUPIAH,
                limitValue = BigDecimal("600000"),
                limitAmount = 600_000L,
                period = BudgetPeriodType.MONTHLY,
                repeat = true,
                dailyMode = true,
                finished = false,
                startDate = LocalDate.of(2026, 12, 1),
                endDate = LocalDate.of(2026, 12, 31),
            ),
        )
        db.budgetDao().insert(
            BudgetEntity(
                name = "Makan enak",
                category = Category.MAKANAN.key,
                sourceAssetId = 1L,
                sourcePocketId = null,
                limitType = LimitType.VALUE,
                limitValue = BigDecimal("0.10"),
                limitAmount = 200_000L,
                period = BudgetPeriodType.MONTHLY,
                repeat = true,
                dailyMode = false,
                finished = false,
                startDate = LocalDate.of(2026, 12, 1),
                endDate = LocalDate.of(2026, 12, 31),
            ),
        )
        db.budgetDao().insert(
            BudgetEntity(
                name = "Event kampus",
                category = Category.MAKANAN.key,
                limitType = LimitType.RUPIAH,
                limitValue = BigDecimal("100000"),
                limitAmount = 100_000L,
                period = BudgetPeriodType.WEEKLY,
                repeat = false,
                dailyMode = false,
                finished = true,
                startDate = LocalDate.of(2026, 11, 2),
                endDate = LocalDate.of(2026, 11, 8),
            ),
        )

        assertEquals(2, db.budgetDao().observeActive().first().size)
        assertEquals(2, db.budgetDao().getActiveByCategory(Category.MAKANAN.key).size)
        assertEquals(BigDecimal("0.10"), db.budgetDao().getActiveByCategory(Category.MAKANAN.key)[1].limitValue)

        db.budgetDao().clearSourcePocket(10L)
        assertNull(db.budgetDao().getById(dailyId)?.sourcePocketId)
    }

    @Test
    fun subscriptionDueDateAndChatOrdering() = runTest {
        val late = db.subscriptionDao().insert(
            SubscriptionEntity(
                name = "Spotify",
                amount = 54_990L,
                period = BillingPeriod.MONTHLY,
                dueDay = 31,
                nextDueDate = LocalDate.of(2026, 12, 31),
                category = Category.LANGGANAN.key,
                assetId = 1L,
                pocketId = 5L,
            ),
        )
        val early = db.subscriptionDao().insert(
            SubscriptionEntity(
                name = "WiFi Kost",
                amount = 150_000L,
                period = BillingPeriod.MONTHLY,
                dueDay = 10,
                nextDueDate = LocalDate.of(2026, 12, 10),
                category = Category.PULSA_INTERNET.key,
                assetId = 1L,
                pocketId = null,
            ),
        )
        db.subscriptionDao().insert(
            SubscriptionEntity(
                name = "Domain",
                amount = 200_000L,
                period = BillingPeriod.YEARLY,
                dueDay = 5,
                nextDueDate = LocalDate.of(2027, 2, 5),
                category = Category.LANGGANAN.key,
                assetId = 1L,
            ),
        )

        val dueThisMonth = db.subscriptionDao().observeDueUntil(LocalDate.of(2026, 12, 31)).first()
        assertEquals(listOf(early, late), dueThisMonth.map { it.id })
        assertEquals(31, db.subscriptionDao().getById(late)?.dueDay)

        db.subscriptionDao().clearPocketReferences(5L)
        assertNull(db.subscriptionDao().getById(late)?.pocketId)

        db.chatMessageDao().insert(
            ChatMessageEntity(role = ChatMessageEntity.ROLE_USER, text = "Boleh beli kopi?", createdAt = 100L),
        )
        db.chatMessageDao().insert(
            ChatMessageEntity(role = ChatMessageEntity.ROLE_ASSISTANT, text = "Boleh, masih aman.", createdAt = 200L),
        )
        val messages = db.chatMessageDao().observeAll().first()
        assertEquals(listOf(ChatMessageEntity.ROLE_USER, ChatMessageEntity.ROLE_ASSISTANT), messages.map { it.role })

        db.chatMessageDao().deleteAll()
        assertTrue(db.chatMessageDao().getAll().isEmpty())
    }
}
