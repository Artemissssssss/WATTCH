package com.wattch.app.navigation

/** Routes for the billing screens that sit on top of the Billing tab. */
object BillingRoutes {
    const val ARG_ID = "billId"
    const val DETAIL = "billing/{billId}"

    /** [billId] is a month key such as "2026-10". */
    fun detail(billId: String) = "billing/$billId"
}
