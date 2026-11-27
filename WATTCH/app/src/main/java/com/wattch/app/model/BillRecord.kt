package com.wattch.app.model

import java.time.LocalDate
import java.time.YearMonth

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    PAID("Paid"),
    OVERDUE("Overdue")
}

/** Days after the end of the billing period when a bill becomes overdue. */
const val BILL_DUE_DAYS_AFTER_PERIOD = 10L

/** A named extra charge (for example "Service fee") added on top of the electricity cost. */
data class OtherCharge(val label: String, val amount: Double)

/** One appliance's share of a bill, copied at the time the bill was saved. */
data class BillLineItem(
    val name: String,
    val category: String,
    val kwh: Double,
    val cost: Double
)

/**
 * A locally saved monthly bill. Everything needed to show it (appliance lines, rate, other
 * charges) is stored on the record itself, so later appliance changes can't rewrite it.
 *
 * Payment is a prototype record only: [paidDate] is set when the user marks the bill as Paid.
 * Pending/Overdue is worked out from the due date, so it never needs to be saved.
 */
data class BillRecord(
    val month: YearMonth,
    val kwh: Double,
    val ratePerKwh: Double,
    val items: List<BillLineItem>,
    val otherCharges: List<OtherCharge>,
    val paidDate: LocalDate?,
    val updatedAtMillis: Long
) {
    val id: String get() = month.toString()
    val periodStart: LocalDate get() = month.atDay(1)
    val periodEnd: LocalDate get() = month.atEndOfMonth()
    val dueDate: LocalDate get() = periodEnd.plusDays(BILL_DUE_DAYS_AFTER_PERIOD)

    /** Estimated Bill = Total Monthly kWh x Electricity Rate + Other Charges */
    val electricityCost: Double get() = kwh * ratePerKwh
    val otherChargesTotal: Double get() = otherCharges.sumOf { it.amount }
    val total: Double get() = electricityCost + otherChargesTotal

    val isPaid: Boolean get() = paidDate != null

    fun statusOn(today: LocalDate): PaymentStatus = when {
        paidDate != null -> PaymentStatus.PAID
        today.isAfter(dueDate) -> PaymentStatus.OVERDUE
        else -> PaymentStatus.PENDING
    }

    /** True while the bill still follows the user's appliances: this month's bill, until it is paid. */
    fun isLive(today: LocalDate): Boolean = paidDate == null && YearMonth.from(today) == month
}
