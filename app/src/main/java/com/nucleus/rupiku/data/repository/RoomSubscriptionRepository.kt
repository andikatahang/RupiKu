package com.nucleus.rupiku.data.repository

import androidx.room.withTransaction
import com.nucleus.rupiku.data.db.RupiKuDatabase
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import com.nucleus.rupiku.domain.subscription.DueDate
import java.time.LocalDate

class RoomSubscriptionRepository(
    private val db: RupiKuDatabase,
    private val transactions: TransactionRepository,
) : SubscriptionRepository {
    private val dao = db.subscriptionDao()

    override fun observeAll() = dao.observeAll()

    override fun observeUnpaid(today: LocalDate) = dao.observeDueUntil(today.withDayOfMonth(today.lengthOfMonth()))

    override suspend fun add(
        name: String,
        amount: Long,
        period: BillingPeriod,
        dueDate: LocalDate,
        category: String,
        source: FundSource,
    ): Long {
        require(name.isNotBlank()) { "Nama tagihan wajib diisi" }
        require(amount > 0) { "Total harus lebih dari 0" }
        require(category.isNotBlank()) { "Kategori wajib diisi" }
        return dao.insert(
            SubscriptionEntity(
                name = name.trim(),
                amount = amount,
                period = period,
                dueDay = dueDate.dayOfMonth,
                nextDueDate = dueDate,
                category = category,
                assetId = source.assetId,
                pocketId = source.pocketId,
            ),
        )
    }

    override suspend fun pay(id: Long, source: FundSource, today: LocalDate): Long = db.withTransaction {
        val bill = checkNotNull(dao.getById(id)) { "Langganan $id tidak ada" }
        val budgets = db.budgetDao().getActiveByCategory(bill.category).filter { today in it.startDate..it.endDate }
        val budget = budgets.singleOrNull() ?: budgets.singleOrNull { it.name.equals(bill.name, ignoreCase = true) }
        val transactionId = transactions.add(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = bill.amount,
                date = today,
                recordedAt = 0,
                note = bill.name,
                category = bill.category,
                assetId = source.assetId,
                pocketId = source.pocketId,
                budgetId = budget?.id,
            ),
        )
        dao.update(bill.copy(nextDueDate = DueDate.advance(bill.nextDueDate, bill.period, bill.dueDay)))
        transactionId
    }
}
