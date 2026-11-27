package com.wattch.app.util

import java.math.BigDecimal

/** 8.0 -> "8", 2.5 -> "2.5", 0.25 -> "0.25" */
fun Double.toHoursText(): String = BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()

/** Two-decimal kWh, for small appliances where one decimal hides the value. */
fun Double.toKwhPrecise(): String = "%,.2f kWh".format(this)
