package com.nucleus.rupiku.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.report.ReportCalculator
import com.nucleus.rupiku.domain.sortedByOrder
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.common.logFailure
import com.nucleus.rupiku.ui.components.DataLoadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class CategoryViewModel(
    private val categories: CategoryRepository,
    private val transactions: TransactionRepository,
    private val today: StateFlow<LocalDate>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        CategoryUiState(items = Category.orderable(emptyList()), loadStatus = DataLoadStatus.LOADING),
    )
    val uiState: StateFlow<CategoryUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    // Satu penulis dan hanya urutan terbaru yang diantre, jadi geseran terakhir yang menang.
    private val orderWrites = Channel<List<String>>(Channel.CONFLATED)

    init {
        viewModelScope.launch {
            for (keys in orderWrites) save(keys)
        }
        load()
    }

    fun onEvent(event: CategoryEvent) {
        when (event) {
            CategoryEvent.RetryClicked -> load()
            CategoryEvent.MessageShown -> _uiState.update { it.reduce(event) }
            else -> reorder(event)
        }
    }

    private fun reorder(event: CategoryEvent) {
        val state = _uiState.value
        if (state.loadStatus != DataLoadStatus.CONTENT) return
        val next = state.reduce(event)
        if (next == state && event != CategoryEvent.Reset) return
        _uiState.value = next
        // Reset mengosongkan urutan agar tiap grid kembali ke urutan bawaannya.
        orderWrites.trySend(if (event == CategoryEvent.Reset) emptyList() else next.items.map { it.key })
    }

    private suspend fun save(keys: List<String>) {
        try {
            categories.saveOrder(keys)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFailure(e)
            _uiState.update { it.copy(message = "Urutan belum tersimpan. Coba lagi.") }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(loadStatus = DataLoadStatus.LOADING) }
        val usage = today.map { YearMonth.from(it) }.distinctUntilChanged().flatMapLatest { month ->
            val dates = ReportCalculator.month(month)
            transactions.observeRange(dates.start, dates.end)
        }.map { list ->
            // Pindah dana tidak punya kategori, jadi ikut tersaring.
            list.mapNotNull { tx -> tx.category?.let { it to tx.amount } }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, amounts) -> amounts.sum() }
        }
        // Urutan dibaca sekali: pancaran ulang DataStore tidak boleh memindah kartu yang sedang digeser.
        val data = flow {
            val items = Category.orderable(categories.custom.first()).sortedByOrder(categories.order.first())
            emitAll(usage.map { items to it })
        }
        loadJob = collectInto(
            data,
            onError = { _uiState.update { it.copy(loadStatus = DataLoadStatus.ERROR) } },
        ) { (items, amounts) ->
            _uiState.update {
                it.copy(
                    items = if (it.loadStatus == DataLoadStatus.CONTENT) it.items else items,
                    usage = amounts,
                    loadStatus = DataLoadStatus.CONTENT,
                )
            }
        }
    }
}
