
package com.wattch.app.data

data class DormAssignment(
    val dormitory: String,
    val room: String,
    val householdId: String = ""
)

/**
 * Prototype dormitory invitation codes and room-assignment parsing.
 */
object DormInvites {

    const val EXAMPLE_CODE = "SUNRISE-304"

    private val codes = mapOf(
        "SUNRISE-304" to DormAssignment(
            "Sunrise Hall",
            "Room 304",
            "sunrise_hall"
        ),
        "SUNRISE-305" to DormAssignment(
            "Sunrise Hall",
            "Room 305",
            "sunrise_hall"
        ),
        "SUNRISE-112" to DormAssignment(
            "Sunrise Hall",
            "Room 112",
            "sunrise_hall"
        ),
        "MAPLE-210" to DormAssignment(
            "Maple Residence",
            "Room 210",
            "maple_residence"
        ),
        "CEDAR-401" to DormAssignment(
            "Cedar Court",
            "Room 401",
            "cedar_court"
        )
    )

    private val roomPattern = Regex(
        """^([A-Za-z][A-Za-z .'-]{1,38}?)\s*[,–-]?\s*(?:room|rm\.?|#)?\s*([A-Za-z]?\d{1,4}[A-Za-z]?)$""",
        RegexOption.IGNORE_CASE
    )

    private fun createHouseholdId(dormitory: String): String {
        return dormitory
            .trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
    }

    /**
     * Returns the assignment for a valid invitation code
     * or room description, or null if invalid.
     */
    fun resolve(input: String): DormAssignment? {
        val text = input.trim().replace(Regex("\\s+"), " ")

        if (text.isEmpty()) return null

        codes[text.uppercase()]?.let {
            return it
        }

        val match = roomPattern.matchEntire(text) ?: return null

        val dorm = match.groupValues[1]
            .trim()
            .trim(',', '-', '–', ' ')

        if (dorm.length < 2 || dorm.lowercase() in setOf("room", "rm")) {
            return null
        }

        val niceDorm = dorm
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.lowercase().replaceFirstChar {
                    it.uppercase()
                }
            }

        return DormAssignment(
            dormitory = niceDorm,
            room = "Room ${match.groupValues[2].uppercase()}",
            householdId = createHouseholdId(niceDorm)
        )
    }
}
