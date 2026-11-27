package com.wattch.app

import com.wattch.app.model.Appliance
import com.wattch.app.model.BillRecord
import com.wattch.app.model.DailyConsumptionRecord
import com.wattch.app.model.MonthlyConsumptionRecord
import com.wattch.app.model.OtherCharge
import com.wattch.app.model.PaymentStatus
import com.wattch.app.model.applianceBreakdown
import com.wattch.app.model.compareMonths
import com.wattch.app.model.dailyBars
import com.wattch.app.model.estimateBill
import com.wattch.app.model.estimateConsumption
import com.wattch.app.model.monthlyBars
import com.wattch.app.model.parseChargeAmount
import com.wattch.app.model.toRecord
import com.wattch.app.model.weeklyBars
import com.wattch.app.model.yearlyBars
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculationsTest {
    private val today = LocalDate.of(2026, 11, 19) // November: 30 days
    private val rate = 12.5

    private val fan = Appliance(1, "Fan", "Cooling", 50, 1, 8.0, 30)       // 12.0 kWh
    private val cooker = Appliance(2, "Rice Cooker", "Kitchen", 600, 1, 0.5, 20) // 6.0 kWh
    private val chargers = Appliance(3, "Chargers", "Other", 10, 2, 3.0, 30)     // 1.8 kWh

    @Test fun applianceMonthlyKwhAndCost() {
        assertEquals(12.0, fan.monthlyKwh, 1e-9)
        assertEquals(6.0, cooker.monthlyKwh, 1e-9)
        assertEquals(150.0, fan.monthlyCost(rate), 1e-9)
    }

    @Test fun periodEstimatesScaleFromMonthly() {
        val e = estimateConsumption(listOf(fan, cooker, chargers), rate, today)
        assertEquals(19.8, e.monthlyKwh, 1e-9)
        assertEquals(19.8 / 30, e.dailyKwh, 1e-9)
        assertEquals(19.8 / 30 * 7, e.weeklyKwh, 1e-9)
        assertEquals(19.8 * 12, e.yearlyKwh, 1e-9)
        assertEquals(19.8 * rate, e.monthlyCost, 1e-9)
    }

    @Test fun emptyApplianceListGivesZero() {
        val e = estimateConsumption(emptyList(), rate, today)
        assertEquals(0.0, e.monthlyKwh, 0.0)
        assertTrue(applianceBreakdown(emptyList(), rate).isEmpty())
    }

    @Test fun breakdownSumsTo100AndIsSortedHighestFirst() {
        val list = applianceBreakdown(listOf(chargers, fan, cooker), rate)
        assertEquals(listOf("Fan", "Rice Cooker", "Chargers"), list.map { it.appliance.name })
        assertEquals(100.0, list.sumOf { it.percent }, 1e-9)
        assertEquals(19.8 * rate, list.sumOf { it.cost }, 1e-9)
    }

    @Test fun billIsElectricityPlusOtherCharges() {
        val charges = listOf(OtherCharge("Service fee", 50.0), OtherCharge("Adjustment", 25.5))
        val bill = estimateBill(listOf(fan, cooker), rate, charges, today)
        assertEquals(18.0 * rate, bill.electricityCost, 1e-9)
        assertEquals(18.0 * rate + 75.5, bill.total, 1e-9)
        assertEquals(2, bill.items.size)
    }

    @Test fun paymentStatuses() {
        val month = YearMonth.of(2026, 10) // period ends Oct 31, due Nov 10
        val unpaid = estimateBill(listOf(fan), rate, emptyList(), today).toRecord(month, null, 0L)
        assertEquals(PaymentStatus.PENDING, unpaid.statusOn(LocalDate.of(2026, 11, 10)))
        assertEquals(PaymentStatus.OVERDUE, unpaid.statusOn(LocalDate.of(2026, 11, 11)))
        val paid = unpaid.copy(paidDate = LocalDate.of(2026, 11, 12))
        assertEquals(PaymentStatus.PAID, paid.statusOn(LocalDate.of(2026, 12, 31)))
        assertTrue(unpaid.isLive(LocalDate.of(2026, 10, 15)))
        assertTrue(!paid.isLive(LocalDate.of(2026, 10, 15)))
        assertTrue(!unpaid.isLive(today))
    }

    @Test fun chargeAmountParsing() {
        assertEquals(1250.5, parseChargeAmount(" 1,250.5 ")!!, 0.0)
        assertNull(parseChargeAmount("-1"))
        assertNull(parseChargeAmount("abc"))
        assertNull(parseChargeAmount("NaN"))
        assertNull(parseChargeAmount("1000001"))
    }

    @Test fun dailyBarsCoverLast14DaysAndLeaveGapsEmpty() {
        val records = listOf(DailyConsumptionRecord(today, 0.66, rate, 3))
        val bars = dailyBars(records, today)
        assertEquals(14, bars.size)
        assertEquals(today.toString(), bars.last().key)
        assertEquals(0.66, bars.last().kwh!!, 0.0)
        assertTrue(bars.dropLast(1).all { !it.hasData })
    }

    @Test fun weeklyBarsSumOnlyRecordedDays() {
        val monday = LocalDate.of(2026, 11, 16)
        val records = listOf(
            DailyConsumptionRecord(monday, 1.0, rate, 1),
            DailyConsumptionRecord(monday.plusDays(2), 2.0, rate, 1),
            DailyConsumptionRecord(monday.minusDays(1), 4.0, rate, 1) // previous week
        )
        val bars = weeklyBars(records, today)
        assertEquals(8, bars.size)
        assertEquals(3.0, bars.last().kwh!!, 1e-9)
        assertEquals(4.0, bars[bars.size - 2].kwh!!, 1e-9)
        assertEquals(3.0 * rate, bars.last().cost!!, 1e-9)
    }

    @Test fun monthlyAndYearlyBarsAndComparison() {
        val oct = MonthlyConsumptionRecord(YearMonth.of(2026, 10), 20.0, rate, 3, 0L)
        val nov = MonthlyConsumptionRecord(YearMonth.of(2026, 11), 22.0, rate, 3, 0L)
        val bars = monthlyBars(listOf(oct, nov), YearMonth.of(2026, 11))
        assertEquals(6, bars.size)
        assertEquals(22.0, bars.last().kwh!!, 0.0)
        assertEquals(20.0, bars[4].kwh!!, 0.0)
        assertNull(bars[3].kwh)

        val years = yearlyBars(listOf(MonthlyConsumptionRecord(YearMonth.of(2025, 12), 10.0, rate, 1, 0L), oct, nov), 2026)
        assertEquals(listOf("2025", "2026"), years.map { it.label })
        assertEquals(42.0, years.last().kwh!!, 1e-9)

        val estimate = estimateConsumption(listOf(fan, cooker, chargers), rate, today) // 19.8
        val cmp = compareMonths(estimate, listOf(oct), today)
        assertEquals(19.8, cmp.currentKwh, 1e-9)
        assertEquals(-1.0, cmp.changePercent!!, 1e-9)
        assertNull(compareMonths(estimate, emptyList(), today).changePercent)
    }

    @Test fun billRecordDatesAndTotals() {
        val r = BillRecord(YearMonth.of(2026, 2), 10.0, rate, emptyList(), listOf(OtherCharge("x", 5.0)), null, 0L)
        assertEquals(LocalDate.of(2026, 2, 28), r.periodEnd)
        assertEquals(LocalDate.of(2026, 3, 10), r.dueDate)
        assertEquals("2026-02", r.id)
        assertEquals(130.0, r.total, 1e-9)
    }
}
