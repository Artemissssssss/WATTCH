package com.wattch.app.ui.screens.attendance

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wattch.app.WattchApplication
import com.wattch.app.data.AttendanceResult
import com.wattch.app.data.SampleData
import com.wattch.app.model.AttendanceRecord
import com.wattch.app.model.activeStay
import com.wattch.app.util.toLocalDate
import com.wattch.app.util.toTimeText
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val app = getApplication<WattchApplication>()
    private val repository = app.attendanceRepository
    private val authRepository = app.authRepository

    private val clock = MutableStateFlow(System.currentTimeMillis())

    val uiState: StateFlow<AttendanceUiState> =
        combine(repository.records, clock) { records, now ->
            buildState(records, now)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            buildState(repository.records.value, clock.value)
        )

    private val _messages = MutableSharedFlow<UiMessage>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing

    fun refresh() {
        clock.value = System.currentTimeMillis()
    }

    fun checkIn() {
        performAttendanceAction {
            repository.checkIn()
        }
    }

    fun checkOut() {
        performAttendanceAction {
            repository.checkOut()
        }
    }

    private fun performAttendanceAction(
        action: suspend () -> AttendanceResult
    ) {
        if (_isProcessing.value) return

        viewModelScope.launch {
            _isProcessing.value = true

            try {
                val result = action()

                _messages.tryEmit(
                    when (result) {
                        is AttendanceResult.Success ->
                            UiMessage(result.message, false)

                        is AttendanceResult.Error ->
                            UiMessage(result.message, true)
                    }
                )

                refresh()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.tryEmit(
                    UiMessage(
                        e.localizedMessage
                            ?: "Something went wrong. Please try again.",
                        true
                    )
                )
            } finally {
                _isProcessing.value = false
            }
        }
    }

    private fun buildState(
        records: List<AttendanceRecord>,
        now: Long
    ): AttendanceUiState {

        val today = now.toLocalDate()
        val activeStay = records.activeStay()

        val user = authRepository.currentUser

        val location = "${user?.dormitory ?: SampleData.dormitory} · " +
                "${user?.room ?: SampleData.room}"

        val latestRecord = records.maxByOrNull {
            it.checkInMillis
        }

        val todayCheckout = records
            .filter { it.checkOutMillis != null }
            .filter { it.checkOutMillis!!.toLocalDate() == today }
            .maxByOrNull { it.checkOutMillis!! }

        val statusText: String
        val statusDetail: String

        when {
            activeStay != null -> {
                statusText = "Present"
                statusDetail =
                    "You're currently staying in the dorm. Check out when you leave."
            }

            todayCheckout != null -> {
                statusText = "Checked out"
                statusDetail = "Your dorm stay has ended."
            }

            else -> {
                statusText = "Not checked in"
                statusDetail = "Check in when you arrive at your room."
            }
        }

        val checkInText = when {
            activeStay != null ->
                activeStay.checkInMillis.toTimeText()

            latestRecord?.checkInMillis?.toLocalDate() == today ->
                latestRecord.checkInMillis.toTimeText()

            else -> "—"
        }

        // While a stay is active (including a re-check-in after an earlier
        // checkout today), there is no checkout time for the current stay.
        val checkOutText = if (activeStay != null) {
            "—"
        } else {
            todayCheckout
                ?.checkOutMillis
                ?.toTimeText()
                ?: "—"
        }

        /*
         * Build attendance history by calendar day.
         *
         * A stay covers every date between check-in and
         * check-out, including dates after midnight.
         */

        val earliestDate = records
            .minOfOrNull { it.checkInMillis.toLocalDate() }

        val dayFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
        val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")

        val entries = if (earliestDate == null) {
            emptyList()
        } else {
            generateSequence(today) { it.minusDays(1) }
                .takeWhile { !it.isBefore(earliestDate) }
                .toList()
                .mapNotNull { day ->

                    val coveringStay = records
                        .filter { record ->
                            val startDate = record.checkInMillis.toLocalDate()
                            val endDate = record.checkOutMillis?.toLocalDate()

                            !day.isBefore(startDate) &&
                                    (endDate == null || !day.isAfter(endDate))
                        }
                        .maxByOrNull { it.checkInMillis }

                    if (coveringStay == null) {

                        // Do not mark today absent just because
                        // the user has not checked in yet.
                        if (day == today) {
                            null
                        } else {
                            HistoryEntry(
                                date = day,
                                dayLabel = day.format(dayFormatter),
                                timeText = "No check-in recorded",
                                status = EntryStatus.ABSENT
                            )
                        }

                    } else {

                        val startDate =
                            coveringStay.checkInMillis.toLocalDate()

                        val endDate =
                            coveringStay.checkOutMillis?.toLocalDate()

                        val isActive = coveringStay.checkOutMillis == null

                        val timeText = when {
                            startDate == day && endDate == day -> {
                                "${coveringStay.checkInMillis.toTimeText()} – " +
                                        "${coveringStay.checkOutMillis!!.toTimeText()} · " +
                                        durationText(
                                            coveringStay.checkOutMillis -
                                                    coveringStay.checkInMillis
                                        )
                            }

                            startDate == day -> {
                                "Checked in at ${coveringStay.checkInMillis.toTimeText()}"
                            }

                            endDate == day -> {
                                "Checked out at " +
                                        coveringStay.checkOutMillis!!.toTimeText()
                            }

                            day == today && isActive -> {
                                "Currently staying in the dorm"
                            }

                            else -> {
                                "Overnight stay"
                            }
                        }

                        HistoryEntry(
                            date = day,
                            dayLabel = day.format(dayFormatter),
                            timeText = timeText,
                            status = when {
                                day == today && isActive ->
                                    EntryStatus.CHECKED_IN

                                // Today's stay already ended, so the user is out.
                                day == today ->
                                    EntryStatus.CHECKED_OUT

                                else -> EntryStatus.PRESENT
                            }
                        )
                    }
                }
        }

        val groups = entries
            .groupBy { YearMonth.from(it.date) }
            .map { (month, monthEntries) ->
                HistoryGroup(
                    title = month.format(monthFormatter),
                    entries = monthEntries
                )
            }

        return AttendanceUiState(
            dateLabel = today.format(
                DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")
            ),
            location = location,
            isPresent = activeStay != null,
            statusText = statusText,
            statusDetail = statusDetail,
            checkInText = checkInText,
            checkOutText = checkOutText,
            totalPresent = entries.count {
                it.status == EntryStatus.PRESENT ||
                        it.status == EntryStatus.CHECKED_IN ||
                        it.status == EntryStatus.CHECKED_OUT
            },
            totalAbsent = entries.count {
                it.status == EntryStatus.ABSENT
            },
            history = groups
        )
    }

    private fun durationText(millis: Long): String {
        val minutes = (millis / 60_000).coerceAtLeast(0)

        return if (minutes < 60) {
            "${minutes}m"
        } else {
            "${minutes / 60}h ${minutes % 60}m"
        }
    }
}