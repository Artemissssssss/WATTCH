
package com.wattch.app.model

enum class ApplianceCategory(
    val label: String,
    val emoji: String
) {
    LIGHTING("Lighting", "💡"),
    COOLING("Cooling", "❄️"),
    KITCHEN("Kitchen", "🍳"),
    ENTERTAINMENT("Entertainment", "📺"),
    COMPUTING("Computing", "💻"),
    OTHER("Other", "🔌");

    companion object {
        fun fromLabel(label: String?): ApplianceCategory =
            entries.firstOrNull {
                it.label.equals(label, ignoreCase = true)
            } ?: OTHER
    }
}

data class ApplianceSuggestion(
    val name: String,
    val category: ApplianceCategory,
    val wattage: Int,
    val hoursPerDay: Double
)

object ApplianceSuggestions {
    val all: List<ApplianceSuggestion> = listOf(
        ApplianceSuggestion("Electric fan", ApplianceCategory.COOLING, 50, 8.0),
        ApplianceSuggestion("Air conditioner", ApplianceCategory.COOLING, 900, 8.0),
        ApplianceSuggestion("Laptop", ApplianceCategory.COMPUTING, 65, 8.0),
        ApplianceSuggestion("Television", ApplianceCategory.ENTERTAINMENT, 100, 4.0),
        ApplianceSuggestion("Rice cooker", ApplianceCategory.KITCHEN, 600, 1.0),
        ApplianceSuggestion("Refrigerator", ApplianceCategory.KITCHEN, 150, 8.0),
        ApplianceSuggestion("LED bulb", ApplianceCategory.LIGHTING, 9, 5.0),
        ApplianceSuggestion("Phone charger", ApplianceCategory.OTHER, 10, 3.0)
    )
}
