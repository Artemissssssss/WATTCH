package com.wattch.app.util

fun Double.toPeso(): String = "₱" + "%,.2f".format(this)
fun Double.toKwh(): String = "%,.1f kWh".format(this)

const val ESTIMATE_NOTE = "Estimates based on your appliance inputs, not actual meter readings."
