
package com.wattch.app.ui.screens.consumption

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wattch.app.WattchApplication
import com.wattch.app.data.ConsumptionHistoryState
import com.wattch.app.data.SampleData
import com.wattch.app.model.Appliance
import com.wattch.app.model.ConsumptionPeriod
import com.wattch.app.model.applianceBreakdown
import com.wattch.app.model.chartBars
import com.wattch.app.model.compareMonths
import com.wattch.app.model.displayName
import com.wattch.app.model.estimateConsumption
import java.time.LocalDate
import java.time.YearMonth
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Combines the live appliance data, saved history, and user's selections.
 * Any appliance change flows through so every number stays current.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ConsumptionViewModel(application: Application) : AndroidViewModel(application) {

    private val app = getApplication<WattchApplication>()
    private val applianceRepository = app.applianceRepository
    private val historyRepository = app.consumptionRepository

    private val selection = MutableStateFlow(ConsumptionSelection())

    private companion object {
        const val MIN_LOADING_DURATION_MS = 700L
    }

    // Starts timing when this ViewModel is created.
    private var loadingStartedAt: Long? = System.currentTimeMillis()

    private val combinedState = combine(
        applianceRepository.appliances,
        historyRepository.state,
        selection
    ) { appliances, history, sel ->
        build(appliances, history, sel)
    }

    val uiState: StateFlow<ConsumptionUiState> = combinedState
        .transformLatest { state ->
            when (state) {
                is ConsumptionUiState.Loading -> {
                    if (loadingStartedAt == null) {
                        loadingStartedAt = System.currentTimeMillis()
                    }

                    emit(state)
                }

                is ConsumptionUiState.Content -> {
                    val startedAt = loadingStartedAt

                    if (startedAt != null) {
                        val elapsed =
                            System.currentTimeMillis() - startedAt

                        val remaining =
                            MIN_LOADING_DURATION_MS - elapsed

                        if (remaining > 0) {
                            delay(remaining.milliseconds)
                        }

                        loadingStartedAt = null
                    }

                    emit(state)
                }

                is ConsumptionUiState.Error -> {
                    loadingStartedAt = null
                    emit(state)
                }
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ConsumptionUiState.Loading
        )

    private fun build(
        appliances: List<Appliance>,
        history: ConsumptionHistoryState,
        sel: ConsumptionSelection
    ): ConsumptionUiState = when (history) {

        is ConsumptionHistoryState.Loading ->
            ConsumptionUiState.Loading

        is ConsumptionHistoryState.Failed ->
            ConsumptionUiState.Error(history.message)

        is ConsumptionHistoryState.Ready -> {
            val today = LocalDate.now()
            val rate = SampleData.ratePerKwh

            val estimate = estimateConsumption(appliances, rate, today)

            val bars = chartBars(
                sel.period,
                history.daily,
                history.monthly,
                today
            )

            val selected = bars.firstOrNull {
                it.key == sel.selectedBarKey
            } ?: bars.last()

            val dailyNewestFirst = history.daily.sortedByDescending {
                it.date
            }

            ConsumptionUiState.Content(
                estimate = estimate,
                applianceCount = appliances.size,
                monthLabel = YearMonth.from(today).displayName(),
                selection = sel,
                bars = bars,
                selectedBar = selected,
                comparison = compareMonths(
                    estimate,
                    history.monthly,
                    today
                ),
                breakdown = applianceBreakdown(appliances, rate),
                monthlyHistory = history.monthly.sortedByDescending {
                    it.month
                },
                dailyHistory = dailyNewestFirst,
                visibleDailyHistory = if (sel.showAllDaily) {
                    dailyNewestFirst
                } else {
                    dailyNewestFirst.take(DAILY_HISTORY_PREVIEW)
                }
            )
        }
    }

    fun selectPeriod(period: ConsumptionPeriod) =
        selection.update {
            it.copy(
                period = period,
                selectedBarKey = null
            )
        }

    fun selectBar(key: String) =
        selection.update {
            it.copy(selectedBarKey = key)
        }

    fun selectHistoryView(view: HistoryView) =
        selection.update {
            it.copy(historyView = view)
        }

    fun toggleMonth(key: String) =
        selection.update {
            it.copy(
                expandedMonthKey = if (it.expandedMonthKey == key) {
                    null
                } else {
                    key
                }
            )
        }

    fun toggleShowAllDaily() =
        selection.update {
            it.copy(showAllDaily = !it.showAllDaily)
        }

    /**
     * Saves today's records if a new day or month has started
     * since the app last ran.
     */
    fun refresh() = historyRepository.refresh()

    fun retry() {
        viewModelScope.launch {
            historyRepository.load()
        }
    }
}
