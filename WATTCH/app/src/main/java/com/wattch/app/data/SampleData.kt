package com.wattch.app.data

import com.wattch.app.model.Appliance

/** Fixed prototype values: the electricity rate, a fallback profile, and the sample appliances behind "Load sample bills". */
object SampleData {
    const val userName = "Alex Rivera"
    const val userEmail = "alex.rivera@university.edu"
    const val dormitory = "Sunrise Hall"
    const val room = "Room 304"

    const val ratePerKwh = 15.5510

    val appliances = listOf(
        Appliance(1, "Laptop", "Computing", 65, 1, 8.0, 30),
        Appliance(2, "Electric Fan", "Cooling", 50, 1, 8.0, 30),
        Appliance(3, "Phone Charger", "Other", 10, 2, 3.0, 30),
        Appliance(4, "Rice Cooker", "Kitchen", 600, 1, 0.5, 20),
        Appliance(5, "LED Lamp", "Lighting", 9, 1, 5.0, 30)
    )
}
