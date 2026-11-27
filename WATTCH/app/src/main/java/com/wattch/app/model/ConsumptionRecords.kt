
package com.wattch.app.model

import java.time.LocalDate
import java.time.YearMonth

/**
 * One locally saved daily estimate.
 */
data class DailyConsumptionRecord(
    val date: LocalDate,
    val kwh: Double,
    val ratePerKwh: Double,
    val applianceCount: Int
) {
    val cost: Double get() = kwh * ratePerKwh
}

/**
 * One locally saved monthly summary.
 */
data class MonthlyConsumptionRecord(
    val month: YearMonth,
    val kwh: Double,
    val ratePerKwh: Double,
    val applianceCount: Int,
    val updatedAtMillis: Long
) {
    val cost: Double get() = kwh * ratePerKwh
}