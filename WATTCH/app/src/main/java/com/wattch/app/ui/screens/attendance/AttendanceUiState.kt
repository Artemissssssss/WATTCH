package com.wattch.app.ui.screens.attendance

import java.time.LocalDate

enum class EntryStatus(val label: String) {
    PRESENT("Present"),
    CHECKED_IN("Checked in"),
    CHECKED_OUT("Checked out"),
    NO_CHECKOUT("No check-out"),
    ABSENT("Absent")
}

data class HistoryEntry(
    val date: LocalDate,
    val dayLabel: String,
    val timeText: String,
    val status: EntryStatus
)

data class HistoryGroup(
    val title: String,
    val entries: List<HistoryEntry>
)

data class UiMessage(
    val text: String,
    val isError: Boolean
)

data class AttendanceUiState(
    val dateLabel: String,
    val location: String,
    val isPresent: Boolean,
    val statusText: String,
    val statusDetail: String,
    val checkInText: String,
    val checkOutText: String,
    val totalPresent: Int,
    val totalAbsent: Int,
    val history: List<HistoryGroup>
)