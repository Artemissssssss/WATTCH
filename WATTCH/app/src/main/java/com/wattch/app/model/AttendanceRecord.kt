
package com.wattch.app.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * One continuous dormitory stay.
 * A stay can span multiple calendar days.
 * A null checkout means the user is still staying in the dorm.
 */
data class AttendanceRecord(
    val checkInMillis: Long,
    val checkOutMillis: Long? = null,
    val householdId: String? = null,
    val roomId: String? = null
) {
    val date: LocalDate
        get() = Instant.ofEpochMilli(checkInMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
}

/**
 * Returns the currently active dormitory stay, if one exists.
 */
fun List<AttendanceRecord>.activeStay(): AttendanceRecord? {
    return filter { it.checkOutMillis == null }
        .maxByOrNull { it.checkInMillis }
}

/**
 * Returns the stay that started on a particular date.
 * Kept for compatibility with existing code.
 */
fun List<AttendanceRecord>.recordFor(date: LocalDate): AttendanceRecord? {
    return firstOrNull { it.date == date }
}
