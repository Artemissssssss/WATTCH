package com.wattch.app.ui.screens.appliances

import com.wattch.app.model.ApplianceCategory

/** Validation for the appliance form. Each function returns an error message, or null when valid. */
object ApplianceValidation {

    fun parseHours(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

    fun name(value: String): String? {
        val text = value.trim()
        return when {
            text.isEmpty() -> "Enter the appliance name."
            text.length > 40 -> "Use 40 characters or fewer."
            else -> null
        }
    }

    fun category(value: ApplianceCategory?): String? =
        if (value == null) "Choose a category." else null

    fun wattage(text: String): String? {
        if (text.isBlank()) return "Enter the wattage in watts (W)."
        val value = text.trim().toIntOrNull() ?: return "Enter a whole number, like 60."
        return when {
            value < 1 -> "Wattage must be at least 1 W."
            value > 20_000 -> "That's above 20,000 W. Check the label on the appliance."
            else -> null
        }
    }

    fun quantity(text: String): String? {
        if (text.isBlank()) return "Enter how many you have."
        val value = text.trim().toIntOrNull() ?: return "Enter a whole number, like 2."
        return when {
            value < 1 -> "Quantity must be at least 1."
            value > 99 -> "Quantity can be up to 99."
            else -> null
        }
    }

    fun hours(text: String): String? {
        if (text.isBlank()) return "Enter the hours used per day."
        val value = parseHours(text) ?: return "Enter a number, like 8 or 2.5."
        return when {
            value <= 0.0 -> "Hours must be greater than 0."
            value > 24.0 -> "A day only has 24 hours."
            else -> null
        }
    }

    fun days(text: String): String? {
        if (text.isBlank()) return "Enter the days used per month."
        val value = text.trim().toIntOrNull() ?: return "Enter a whole number, like 30."
        return when {
            value < 1 -> "Use at least 1 day."
            value > 31 -> "A month has at most 31 days."
            else -> null
        }
    }

    fun description(value: String): String? =
        if (value.trim().length > 120) "Use 120 characters or fewer." else null
}
