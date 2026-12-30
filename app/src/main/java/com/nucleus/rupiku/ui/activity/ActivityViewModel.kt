package com.nucleus.rupiku.ui.activity

import androidx.lifecycle.ViewModel
import com.nucleus.rupiku.data.repository.AssetRepository
import com.nucleus.rupiku.data.repository.CategoryRepository
import com.nucleus.rupiku.data.repository.TransactionRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.report.DateRange
import com.nucleus.rupiku.domain.sortedByOrder
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.common.collectInto
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.model.ReportRange
import com.nucleus.rupiku.ui.model.previousDates
import com.nucleus.rupiku.ui.model.reportDates
import com.nucleus.rupiku.ui.model.toUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth

class ActivityViewModel(
    tab: ActivityTab,
    private val transactions: TransactionRepository,
    private val assets: AssetRepository,
    private val categories: CategoryRepository,
    private val today: StateFlow<LocalDate>,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        ActivityUiState(
            tab = tab,
            today = today.value,
            selectedPeriod = if (tab == ActivityTab.REPORT) YearMonth.from(today.value).minusMonths(1) else YearMonth.from(today.value),
            loadStatus = DataLoadStatus.LOADING,
        ),
    )
    val uiState: StateFlow<ActivityUiState> = _uiState.asStateFlow()

    // Periode yang diminta; `selectedPeriod` baru ikut pindah saat datanya tiba, jadi judul dan isi selalu cocok.
    private val period = MutableStateFlow(_uiState.value.selectedPeriod)
    private var loadJob: Job? = null

    init {
        load()
    }

    fun onEvent(event: ActivityEvent) {
        val currentMonth = YearMonth.from(today.value)
        val prevMonth = currentMonth.minusMonths(1)
        when (event) {
            is ActivityEvent.TabSelected -> {
                _uiState.update { it.reduce(event) }
                if (event.tab == ActivityTab.REPORT) {
                    if (period.value > prevMonth) period.value = prevMonth
                } else {
                    if (period.value < prevMonth || period.value > currentMonth) period.value = currentMonth
                }
            }
            is ActivityEvent.PeriodSelected -> {
                val target = if (_uiState.value.tab == ActivityTab.REPORT && event.period > prevMonth) {
                    prevMonth
                } else {
                    event.period
                }
                period.value = target
            }
            ActivityEvent.RetryClicked -> load()
            is ActivityEvent.ReportRangeSelected -> _uiState.update { it.reduce(event).withReports() }
            else -> _uiState.update { it.reduce(event) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(loadStatus = DataLoadStatus.LOADING) }
        val ranged = combine(period, today, ::Pair).flatMapLatest { (month, day) ->
            val dates = observedRange(month, day)
            transactions.observeRange(dates.start, dates.end).map { Triple(month, day, it) }
        }
        val data = combine(
            ranged,
            assets.observeAssets(),
            categories.custom,
            categories.order,
            transactions.observeAvailableYears(),
        ) { (month, day, list), assetList, custom, order, years ->
            val apply: (ActivityUiState) -> ActivityUiState = { state ->
                val base = if (month == state.selectedPeriod) state else state.reduce(ActivityEvent.PeriodSelected(month))
                base.copy(
                    today = day,
                    transactions = list.map { it.toUi(custom) },
                    assets = assetList.map { it.toUi() },
                    categoryChoices = Category.orderable(custom).sortedByOrder(order),
                    years = (years + day.year + YearMonth.from(day).minusMonths(1).year).distinct().sortedDescending(),
                    loadStatus = DataLoadStatus.CONTENT,
                ).withReports()
            }
            apply
        }
        loadJob = collectInto(
            data,
            onError = { _uiState.update { it.copy(loadStatus = DataLoadStatus.ERROR) } },
        ) { apply -> _uiState.update(apply) }
    }

    /** Bulan dan minggu terpilih beserta pembandingnya + 2 bulan terbaru untuk line chart tren Aktivitas. */
    private fun observedRange(period: YearMonth, today: LocalDate): DateRange {
        val currentMonth = YearMonth.from(today)
        val prevMonth = currentMonth.minusMonths(1)
        val ranges = ReportRange.entries.flatMap {
            listOf(reportDates(it, period, today), previousDates(it, period, today))
        } + DateRange(prevMonth.atDay(1), currentMonth.atEndOfMonth())
        return DateRange(ranges.minOf { it.start }, ranges.maxOf { it.end })
    }
}
