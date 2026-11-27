package com.wattch.app.ui.screens.dashboard

import java.time.LocalDate

data class SavingTip(val title: String, val message: String)

data class AttendanceSummary(
    val isCheckedIn: Boolean,
    val statusLabel: String,
    val detail: String
)

data class DashboardUiState(
    val greeting: String,
    val firstName: String,
    val initials: String,
    val location: String,
    val monthLabel: String,
    val monthlyBill: Double,
    val dueDate: LocalDate?,
    val dailyCost: Double,
    val ratePerKwh: Double,
    val totalKwh: Double,
    val applianceCount: Int,
    val attendance: AttendanceSummary,
    val monthlyTrend: List<Pair<String, Double>>,
    /** Change against last month's saved estimate; null when no earlier month was saved. */
    val changePercent: Double?,
    val changeVsLabel: String,
    val tips: List<SavingTip>,
    val tipIndex: Int,
    /** Bills past their due date and still unpaid; shown as a highlighted alert. */
    val overdueBills: Int = 0,
    val overdueBillDetail: String? = null
) {
    val currentTip: SavingTip get() = tips[tipIndex]
}
