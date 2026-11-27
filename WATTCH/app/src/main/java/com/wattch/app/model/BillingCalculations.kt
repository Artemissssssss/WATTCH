
package com.wattch.app.model

import java.time.LocalDate
import java.time.YearMonth

/*
 * Phase 7 billing calculations.
 *
 * Estimated Bill = Total Monthly kWh x Electricity Rate + Other Charges
 */

data class BillEstimate(
    val kwh: Double,
    val ratePerKwh: Double,
    val items: List<BillLineItem>,
    val otherCharges: List<OtherCharge>
) {
    val electricityCost: Double
        get() = kwh * ratePerKwh

    val total: Double
        get() = electricityCost + otherCharges.sumOf(OtherCharge::amount)
}

fun estimateBill(
    appliances: List<Appliance>,
    ratePerKwh: Double,
    otherCharges: List<OtherCharge>,
    today: LocalDate
): BillEstimate {
    val monthly: ConsumptionEstimate =
        estimateConsumption(appliances, ratePerKwh, today)

    val items: List<BillLineItem> =
        applianceBreakdown(appliances, ratePerKwh).map { share ->
            BillLineItem(
                name = share.appliance.name,
                category = share.appliance.category,
                kwh = share.kwh,
                cost = share.cost
            )
        }

    return BillEstimate(
        kwh = monthly.monthlyKwh,
        ratePerKwh = monthly.ratePerKwh,
        items = items,
        otherCharges = otherCharges
    )
}

fun BillEstimate.toRecord(
    month: YearMonth,
    paidDate: LocalDate?,
    nowMillis: Long
): BillRecord {
    return BillRecord(
        month = month,
        kwh = kwh,
        ratePerKwh = ratePerKwh,
        items = items,
        otherCharges = otherCharges,
        paidDate = paidDate,
        updatedAtMillis = nowMillis
    )
}

/** Bills in a given status, newest month first. */
fun List<BillRecord>.withStatus(
    status: PaymentStatus,
    today: LocalDate
): List<BillRecord> {
    return this
        .filter { bill -> bill.statusOn(today) == status }
        .sortedByDescending { bill -> bill.month }
}

/** Parses a non-negative amount entered by the user. */
fun parseChargeAmount(text: String): Double? {
    val value = text.trim()
        .replace(",", "")
        .toDoubleOrNull()
        ?: return null

    return value.takeIf {
        it.isFinite() &&
                it >= 0.0 &&
                it <= MAX_CHARGE_AMOUNT
    }
}

const val MAX_CHARGE_AMOUNT = 1_000_000.0
const val MAX_OTHER_CHARGES = 10
