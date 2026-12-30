package com.nucleus.rupiku.ui.testing

import android.app.Activity
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.nucleus.rupiku.data.db.dao.CustomCategoryDao
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.data.db.entity.BudgetWithUsage
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.db.entity.CustomCategoryEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.db.entity.TransactionItemEntity
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.AssetUsage
import com.nucleus.rupiku.data.repository.AuthRepository
import com.nucleus.rupiku.data.repository.AuthUser
import com.nucleus.rupiku.data.repository.BudgetInput
import com.nucleus.rupiku.data.repository.BudgetRepository
import com.nucleus.rupiku.data.repository.ChatRepository
import com.nucleus.rupiku.data.repository.ChatResult
import com.nucleus.rupiku.data.repository.PocketInput
import com.nucleus.rupiku.data.repository.SignInResult
import com.nucleus.rupiku.data.repository.SubscriptionRepository
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/*
 * Repository palsu untuk test ViewModel. Isi [MutableStateFlow]-nya untuk menyiapkan data, baca daftar
 * panggilan untuk memeriksa penulisan, dan isi `failure` agar penulisan berikutnya melempar.
 * Aturan saldo dan periode tidak ditiru; itu diuji di repository Room.
 */

class FakeAssetRepository : AssetRepository {
    val assets = MutableStateFlow<List<AssetWithPockets>>(emptyList())
    val added = mutableListOf<AssetEntity>()
    val savedPockets = mutableListOf<Pair<Long, List<PocketInput>>>()
    var failure: Exception? = null

    override fun observeAssets(): Flow<List<AssetWithPockets>> = assets

    override suspend fun addAsset(name: String, provider: String, source: String, balance: Long): Long {
        failure?.let { throw it }
        val asset = AssetEntity(nextId(assets.value.map { it.asset.id }), name.trim(), provider, source, balance)
        added += asset
        assets.update { it + AssetWithPockets(asset, emptyList()) }
        return asset.id
    }

    val renamed = mutableListOf<Pair<Long, String>>()

    override suspend fun renameAsset(assetId: Long, name: String) {
        failure?.let { throw it }
        val trimmed = name.trim()
        renamed += assetId to trimmed
        assets.update { list ->
            list.map { item ->
                if (item.asset.id != assetId) item else item.copy(asset = item.asset.copy(name = trimmed))
            }
        }
    }

    override suspend fun savePockets(assetId: Long, pockets: List<PocketInput>) {
        failure?.let { throw it }
        savedPockets += assetId to pockets
        var newId = nextId(assets.value.flatMap { item -> item.pockets.map { it.id } })
        assets.update { list ->
            list.map { item ->
                if (item.asset.id != assetId) return@map item
                item.copy(pockets = pockets.map { PocketEntity(it.id ?: newId++, assetId, it.name, it.balance) })
            }
        }
    }

    val deleted = mutableListOf<Long>()

    override suspend fun usageOf(assetId: Long) = AssetUsage(transactions = 2, bills = 1)

    override suspend fun deleteAsset(assetId: Long) {
        failure?.let { throw it }
        deleted += assetId
        assets.update { list -> list.filterNot { it.asset.id == assetId } }
    }

    override suspend fun balanceOf(source: FundSource): Long {
        val item = assets.value.first { it.asset.id == source.assetId }
        return source.pocketId?.let { id -> item.pockets.first { it.id == id }.balance } ?: item.unallocated
    }
}

private val newestFirst = compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.id }

class FakeTransactionRepository(
    private val clock: Clock = Clock.systemDefaultZone(),
) : TransactionRepository {
    val transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
    val added = mutableListOf<TransactionEntity>()
    val updated = mutableListOf<TransactionEntity>()
    val deleted = mutableListOf<Long>()
    var failure: Exception? = null

    override fun observeRange(start: LocalDate, end: LocalDate): Flow<List<TransactionEntity>> =
        transactions.map { list -> list.filter { it.date in start..end }.sortedWith(newestFirst) }

    override fun observeByAsset(assetId: Long): Flow<List<TransactionEntity>> = transactions.map { list ->
        list.filter { it.assetId == assetId || it.toAssetId == assetId }.sortedWith(newestFirst)
    }

    override fun observeAvailableYears(): Flow<List<Int>> =
        transactions.map { list -> list.map { it.date.year }.distinct().sortedDescending() }

    /** Diturunkan dari `recordedAt`; untuk menyiapkannya, isi [transactions]. */
    override fun observeRecordedDates(): Flow<List<LocalDate>> = transactions.map { list ->
        list.sortedBy { it.id }.map { Instant.ofEpochMilli(it.recordedAt).atZone(clock.zone).toLocalDate() }.distinct()
    }

    override suspend fun getById(id: Long): TransactionEntity? = transactions.value.firstOrNull { it.id == id }

    val items = mutableMapOf<Long, List<TransactionItemEntity>>()

    override suspend fun getItems(transactionId: Long) = items[transactionId].orEmpty()

    override suspend fun add(transaction: TransactionEntity, items: List<TransactionItemEntity>): Long {
        failure?.let { throw it }
        val saved = transaction.copy(id = nextId(transactions.value.map { it.id }), recordedAt = clock.millis())
        added += saved
        this.items[saved.id] = items
        transactions.update { it + saved }
        return saved.id
    }

    override suspend fun update(transaction: TransactionEntity, items: List<TransactionItemEntity>?) {
        failure?.let { throw it }
        val old = checkNotNull(getById(transaction.id)) { "Transaksi ${transaction.id} tidak ada" }
        val saved = transaction.copy(recordedAt = old.recordedAt, inputSource = old.inputSource)
        updated += saved
        if (items != null) this.items[saved.id] = items
        transactions.update { list -> list.map { if (it.id == saved.id) saved else it } }
    }

    override suspend fun delete(id: Long) {
        failure?.let { throw it }
        deleted += id
        transactions.update { list -> list.filterNot { it.id == id } }
    }
}

class FakeBudgetRepository : BudgetRepository {
    val budgets = MutableStateFlow<List<BudgetWithUsage>>(emptyList())
    val categorySources = mutableMapOf<String, FundSource>()
    val added = mutableListOf<Pair<BudgetInput, LocalDate>>()
    val updated = mutableListOf<Triple<Long, BudgetInput, LocalDate>>()
    val deleted = mutableListOf<Long>()
    val refreshed = mutableListOf<LocalDate>()
    var failure: Exception? = null

    override fun observeBudgets(): Flow<List<BudgetWithUsage>> = budgets

    override suspend fun add(input: BudgetInput, today: LocalDate): Long {
        failure?.let { throw it }
        added += input to today
        return nextId(budgets.value.map { it.budget.id })
    }

    override suspend fun update(id: Long, input: BudgetInput, today: LocalDate) {
        failure?.let { throw it }
        updated += Triple(id, input, today)
    }

    override suspend fun delete(id: Long) {
        failure?.let { throw it }
        deleted += id
        budgets.update { list -> list.filterNot { it.budget.id == id } }
    }

    override suspend fun refreshPeriods(today: LocalDate) {
        failure?.let { throw it }
        refreshed += today
    }

    override suspend fun sourceForCategory(category: String): FundSource? = categorySources[category]
}

data class AddedSubscription(
    val name: String,
    val amount: Long,
    val period: BillingPeriod,
    val dueDate: LocalDate,
    val category: String,
    val source: FundSource,
)

class FakeSubscriptionRepository : SubscriptionRepository {
    val subscriptions = MutableStateFlow<List<SubscriptionEntity>>(emptyList())
    val added = mutableListOf<AddedSubscription>()
    val paid = mutableListOf<Triple<Long, FundSource, LocalDate>>()
    var failure: Exception? = null

    override fun observeAll(): Flow<List<SubscriptionEntity>> =
        subscriptions.map { list -> list.sortedWith(compareBy({ it.nextDueDate }, { it.id })) }

    override fun observeUnpaid(today: LocalDate): Flow<List<SubscriptionEntity>> = observeAll().map { list ->
        list.filter { !it.nextDueDate.isAfter(today.withDayOfMonth(today.lengthOfMonth())) }
    }

    override suspend fun add(
        name: String,
        amount: Long,
        period: BillingPeriod,
        dueDate: LocalDate,
        category: String,
        source: FundSource,
    ): Long {
        failure?.let { throw it }
        added += AddedSubscription(name, amount, period, dueDate, category, source)
        val id = nextId(subscriptions.value.map { it.id })
        subscriptions.update {
            it + SubscriptionEntity(
                id, name, amount, period, dueDate.dayOfMonth, dueDate, category, source.assetId, source.pocketId,
            )
        }
        return id
    }

    /** Hanya mencatat; jatuh tempo berikutnya diatur test lewat [subscriptions]. */
    override suspend fun pay(id: Long, source: FundSource, today: LocalDate): Long {
        failure?.let { throw it }
        paid += Triple(id, source, today)
        return paid.size.toLong()
    }
}

class FakeChatRepository : ChatRepository {
    val messages = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    val asked = mutableListOf<Pair<String, LocalDate>>()
    var result = ChatResult.ANSWERED
    var failure: Exception? = null

    override fun observeMessages(): Flow<List<ChatMessageEntity>> = messages

    override suspend fun ask(question: String, today: LocalDate): ChatResult {
        failure?.let { throw it }
        asked += question to today
        return result
    }
}

class FakeAuthRepository : AuthRepository {
    val user = MutableStateFlow<AuthUser?>(null)
    var signInResult: SignInResult = SignInResult.Success(AuthUser("Budi", "budi@example.com"))
    var signInCount = 0
    var signOutCount = 0
    var failure: Exception? = null

    override val currentUser: AuthUser? get() = user.value
    override val session: Flow<AuthUser?> get() = user

    override suspend fun signIn(activity: Activity): SignInResult {
        failure?.let { throw it }
        signInCount++
        val result = signInResult
        if (result is SignInResult.Success) user.value = result.user
        return result
    }

    override suspend fun signOut() {
        failure?.let { throw it }
        signOutCount++
        user.value = null
    }
}

class FakePreferencesStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    var failure: Exception? = null
    var readFailure: Exception? = null
    override val data: Flow<Preferences> = state.map { saved -> readFailure?.let { throw it } ?: saved }

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        failure?.let { throw it }
        return transform(state.value).also { state.value = it }
    }
}

class FakeCustomCategoryDao : CustomCategoryDao {
    val entities = MutableStateFlow<List<CustomCategoryEntity>>(emptyList())
    val inserted = mutableListOf<CustomCategoryEntity>()
    var deleteAllCount = 0
    var failure: Exception? = null

    override fun observeAll(): Flow<List<CustomCategoryEntity>> = entities

    override suspend fun getAll(): List<CustomCategoryEntity> = entities.value

    override suspend fun insert(entity: CustomCategoryEntity): Long {
        failure?.let { throw it }
        val saved = entity.copy(id = nextId(entities.value.map { it.id }))
        inserted += saved
        entities.update { it + saved }
        return saved.id
    }

    override suspend fun deleteAll() {
        failure?.let { throw it }
        deleteAllCount++
        entities.value = emptyList()
    }
}

private fun nextId(ids: List<Long>): Long = (ids.maxOrNull() ?: 0L) + 1
