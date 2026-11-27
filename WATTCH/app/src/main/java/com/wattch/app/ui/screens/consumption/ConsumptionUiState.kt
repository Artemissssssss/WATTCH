
package com.wattch.app.ui.screens.consumption

import com.wattch.app.model.ApplianceShare
import com.wattch.app.model.ChartBar
import com.wattch.app.model.ConsumptionEstimate
import com.wattch.app.model.ConsumptionPeriod
import com.wattch.app.model.DailyConsumptionRecord
import com.wattch.app.model.MonthComparison
import com.wattch.app.model.MonthlyConsumptionRecord

/**
 * Number of daily records shown before "Show all".
 */
const val DAILY_HISTORY_PREVIEW = 14

enum class HistoryView(val label: String) {
    MONTHLY("Monthly summaries"),
    DAILY("Daily records")
}

/**
 * What the user has chosen on screen (filters, selected bar, expanded rows).
 */
data class ConsumptionSelection(
    val period: ConsumptionPeriod = ConsumptionPeriod.MONTHLY,
    val selectedBarKey: String? = null,
    val historyView: HistoryView = HistoryView.MONTHLY,
    val expandedMonthKey: String? = null,
    val showAllDaily: Boolean = false
)

sealed interface ConsumptionUiState {

    data object Loading : ConsumptionUiState

    data class Error(
        val message: String
    ) : ConsumptionUiState

    data class Content(
        val estimate: ConsumptionEstimate,
        val applianceCount: Int,
        val monthLabel: String,
        val selection: ConsumptionSelection,
        val bars: List<ChartBar>,
        val selectedBar: ChartBar,
        val comparison: MonthComparison,
        val breakdown: List<ApplianceShare>,
        val monthlyHistory: List<MonthlyConsumptionRecord>,
        val dailyHistory: List<DailyConsumptionRecord>,
        val visibleDailyHistory: List<DailyConsumptionRecord>
    ) : ConsumptionUiState {

        val recordedBars: List<ChartBar>
            get() = bars.filter { it.hasData }

        val totalMonthlyExpenses: Double
            get() = monthlyHistory.sumOf { it.cost }

        val totalMonthlyKwh: Double
            get() = monthlyHistory.sumOf { it.kwh }

        val totalDailyExpenses: Double
            get() = dailyHistory.sumOf { it.cost }

        val totalDailyKwh: Double
            get() = dailyHistory.sumOf { it.kwh }
    }
}
