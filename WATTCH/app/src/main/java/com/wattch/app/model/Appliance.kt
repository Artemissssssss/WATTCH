
package com.wattch.app.model

enum class ApplianceOwnership {
    SHARED,
    PERSONAL
}

data class Appliance(
    val id: Int,
    val name: String,
    val category: String,
    val wattage: Int,
    val quantity: Int,
    val hoursPerDay: Double,
    val daysPerMonth: Int,
    val description: String = "",
    val ownership: ApplianceOwnership = ApplianceOwnership.PERSONAL,
    val roomId: String? = null,
    val tenantId: String? = null
) {
    // Personal appliances use their owner's ID to avoid key conflicts.
    val key: String
        get() = "${ownership.name}_${tenantId ?: "shared"}_$id"

    val monthlyKwh: Double
        get() = (wattage * quantity * hoursPerDay * daysPerMonth) / 1000.0

    fun monthlyCost(ratePerKwh: Double): Double {
        return monthlyKwh * ratePerKwh
    }
}

data class ApplianceInput(
    val name: String,
    val category: String,
    val wattage: Int,
    val quantity: Int,
    val hoursPerDay: Double,
    val daysPerMonth: Int,
    val description: String,
    val ownership: ApplianceOwnership = ApplianceOwnership.PERSONAL,
    val roomId: String? = null,
    val tenantId: String? = null
)
