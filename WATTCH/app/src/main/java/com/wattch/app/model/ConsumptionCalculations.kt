
package com.wattch.app.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/*
 * Phase 6 calculations. Everything here is built on the Phase 5 appliance logic:
 *   Appliance.monthlyKwh        = (W x Qty x Hours/Day x Days) / 1000
 *   Appliance.monthlyCost(rate) = monthlyKwh x rate
 * No second formula exists. Other periods are plain scalings of the monthly estimate.
 */

enum class ConsumptionPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

/** Estimates for each period, derived from the current appliance data. */
data class ConsumptionEstimate(
    val dailyKwh: Double,
    val weeklyKwh: Double,
    val monthlyKwh: Double,
    val yearlyKwh: Double,
    val ratePerKwh: Double
) {
    val dailyCost: Double get() = dailyKwh * ratePerKwh
    val weeklyCost: Double get() = weeklyKwh * ratePerKwh
    val monthlyCost: Double get() = monthlyKwh * ratePerKwh
    val yearlyCost: Double get() = yearlyKwh * ratePerKwh

    fun kwhFor(period: ConsumptionPeriod): Double = when (period) {
        ConsumptionPeriod.DAILY -> dailyKwh
        ConsumptionPeriod.WEEKLY -> weeklyKwh
        ConsumptionPeriod.MONTHLY -> monthlyKwh
        ConsumptionPeriod.YEARLY -> yearlyKwh
    }
}

/** Daily = monthly / days in the month, weekly = 7 x daily, yearly = 12 x monthly. */
fun estimateConsumption(
    appliances: List<Appliance>,
    ratePerKwh: Double,
    today: LocalDate
): ConsumptionEstimate {
    val monthly = appliances.sumOf { it.monthlyKwh }
    val daily = monthly / today.lengthOfMonth()

    return ConsumptionEstimate(
        dailyKwh = daily,
        weeklyKwh = daily * 7.0,
        monthlyKwh = monthly,
        yearlyKwh = monthly * 12.0,
        ratePerKwh = ratePerKwh
    )
}

data class ApplianceShare(
    val appliance: Appliance,
    val kwh: Double,
    val cost: Double,
    val percent: Double
)

/** Per-appliance monthly kWh and cost with share of the total, highest consumption first. */
fun applianceBreakdown(
    appliances: List<Appliance>,
    ratePerKwh: Double
): List<ApplianceShare> {
    val total = appliances.sumOf { it.monthlyKwh }

    if (total <= 0.0) {
        return appliances.map { appliance ->
            ApplianceShare(
                appliance = appliance,
                kwh = appliance.monthlyKwh,
                cost = appliance.monthlyCost(ratePerKwh),
                percent = 0.0
            )
        }.sortedByDescending { it.kwh }
    }

    val shares = appliances.map { appliance ->
        ApplianceShare(
            appliance = appliance,
            kwh = appliance.monthlyKwh,
            cost = appliance.monthlyCost(ratePerKwh),
            percent = appliance.monthlyKwh / total * 100.0
        )
    }

    val rounded = shares.map {
        kotlin.math.floor(it.percent).toInt()
    }.toMutableList()

    val remaining = 100 - rounded.sum()

    shares.indices
        .sortedByDescending {
            shares[it].percent - rounded[it]
        }
        .take(remaining.coerceAtLeast(0))
        .forEach { index ->
            rounded[index]++
        }

    return shares.mapIndexed { index, share ->
        share.copy(percent = rounded[index].toDouble())
    }.sortedWith(
        compareByDescending<ApplianceShare> { it.kwh }
            .thenBy { it.appliance.name.lowercase() }
    )
}

/** One bar in a consumption chart. kWh is null when nothing was recorded for that period. */
data class ChartBar(
    val key: String,
    val label: String,
    val subLabel: String,
    val title: String,
    val kwh: Double?,
    val cost: Double?
) {
    val hasData: Boolean get() = kwh != null
}

private fun LocalDate.monthShort(): String =
    month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

private fun LocalDate.dayShort(): String =
    dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

private fun YearMonth.monthShort(): String =
    month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

private fun YearMonth.monthFull(): String =
    month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " $year"

const val DAILY_BAR_COUNT = 14
const val WEEKLY_BAR_COUNT = 8
const val MONTHLY_BAR_COUNT = 6
const val YEARLY_BAR_COUNT = 5

/** The last [count] days ending today. Days without a saved record have no value. */
fun dailyBars(
    records: List<DailyConsumptionRecord>,
    today: LocalDate,
    count: Int = DAILY_BAR_COUNT
): List<ChartBar> {
    val byDate = records.associateBy { it.date }

    return (count - 1 downTo 0).map { back ->
        val date = today.minusDays(back.toLong())
        val record = byDate[date]

        ChartBar(
            key = date.toString(),
            label = date.dayOfMonth.toString(),
            subLabel = date.dayShort(),
            title = "${date.dayShort()}, ${date.monthShort()} ${date.dayOfMonth}, ${date.year}",
            kwh = record?.kwh,
            cost = record?.cost
        )
    }
}

/** The last [count] weeks (Monday to Sunday) ending with this week. */
fun weeklyBars(
    records: List<DailyConsumptionRecord>,
    today: LocalDate,
    count: Int = WEEKLY_BAR_COUNT
): List<ChartBar> {
    val thisMonday = today.with(
        TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
    )

    return (count - 1 downTo 0).map { back ->
        val start = thisMonday.minusWeeks(back.toLong())
        val end = start.plusDays(6)

        val inWeek = records.filter {
            !it.date.isBefore(start) && !it.date.isAfter(end)
        }

        val label = "${start.monthShort()} ${start.dayOfMonth}"

        ChartBar(
            key = start.toString(),
            label = label,
            subLabel = if (back == 0) "This wk" else "",
            title = "Week of $label to ${end.monthShort()} ${end.dayOfMonth}",
            kwh = if (inWeek.isEmpty()) null else inWeek.sumOf { it.kwh },
            cost = if (inWeek.isEmpty()) null else inWeek.sumOf { it.cost }
        )
    }
}

/** The last [count] months ending with [current]. Values are full-month estimates. */
fun monthlyBars(
    records: List<MonthlyConsumptionRecord>,
    current: YearMonth,
    count: Int = MONTHLY_BAR_COUNT
): List<ChartBar> {
    val byMonth = records.associateBy { it.month }

    return (count - 1 downTo 0).map { back ->
        val month = current.minusMonths(back.toLong())
        val record = byMonth[month]

        ChartBar(
            key = month.toString(),
            label = month.monthShort(),
            subLabel = if (month.monthValue == 1 || back == count - 1) {
                "${month.year}"
            } else {
                ""
            },
            title = month.monthFull(),
            kwh = record?.kwh,
            cost = record?.cost
        )
    }
}

/** Up to [count] years ending with the current year. */
fun yearlyBars(
    records: List<MonthlyConsumptionRecord>,
    currentYear: Int,
    count: Int = YEARLY_BAR_COUNT
): List<ChartBar> {
    val firstYear = records.minOfOrNull { it.month.year } ?: currentYear
    val startYear = maxOf(firstYear, currentYear - count + 1)
        .coerceAtMost(currentYear)

    return (startYear..currentYear).map { year ->
        val inYear = records.filter { it.month.year == year }

        ChartBar(
            key = year.toString(),
            label = year.toString(),
            subLabel = "",
            title = "Year $year",
            kwh = if (inYear.isEmpty()) null else inYear.sumOf { it.kwh },
            cost = if (inYear.isEmpty()) null else inYear.sumOf { it.cost }
        )
    }
}

fun chartBars(
    period: ConsumptionPeriod,
    daily: List<DailyConsumptionRecord>,
    monthly: List<MonthlyConsumptionRecord>,
    today: LocalDate
): List<ChartBar> = when (period) {
    ConsumptionPeriod.DAILY -> dailyBars(daily, today)
    ConsumptionPeriod.WEEKLY -> weeklyBars(daily, today)
    ConsumptionPeriod.MONTHLY -> monthlyBars(monthly, YearMonth.from(today))
    ConsumptionPeriod.YEARLY -> yearlyBars(monthly, today.year)
}

/** Current month against the previous one. */
data class MonthComparison(
    val currentLabel: String,
    val currentKwh: Double,
    val currentCost: Double,
    val previousLabel: String,
    val previousKwh: Double?,
    val previousCost: Double?
) {
    val changePercent: Double?
        get() = if (previousKwh != null && previousKwh > 0) {
            (currentKwh - previousKwh) / previousKwh * 100.0
        } else {
            null
        }
}

/** The current month uses the live estimate; the previous month uses only a saved record. */
fun compareMonths(
    estimate: ConsumptionEstimate,
    monthly: List<MonthlyConsumptionRecord>,
    today: LocalDate
): MonthComparison {
    val current = YearMonth.from(today)
    val previous = current.minusMonths(1)
    val previousRecord = monthly.firstOrNull { it.month == previous }

    return MonthComparison(
        currentLabel = current.monthFull(),
        currentKwh = estimate.monthlyKwh,
        currentCost = estimate.monthlyCost,
        previousLabel = previous.monthFull(),
        previousKwh = previousRecord?.kwh,
        previousCost = previousRecord?.cost
    )
}

fun YearMonth.displayName(): String = monthFull()

fun LocalDate.displayDate(): String =
    "${dayShort()}, ${monthShort()} $dayOfMonth, $year"
