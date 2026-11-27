package com.wattch.app.ui.screens.dashboard

import com.wattch.app.model.PaymentStatus
import com.wattch.app.model.BILL_DUE_DAYS_AFTER_PERIOD
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wattch.app.WattchApplication
import com.wattch.app.data.ConsumptionHistoryState
import com.wattch.app.data.SampleData
import com.wattch.app.model.AttendanceRecord
import com.wattch.app.model.compareMonths
import com.wattch.app.model.estimateBill
import com.wattch.app.model.estimateConsumption
import com.wattch.app.model.monthlyBars
import com.wattch.app.model.recordFor
import com.wattch.app.model.displayName
import com.wattch.app.util.toTimeText
import com.wattch.app.util.toPeso
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val app = getApplication<WattchApplication>()
    private val attendanceRepository = app.attendanceRepository
    private val applianceRepository = app.applianceRepository
    private val billingRepository = app.billingRepository
    private val consumptionRepository = app.consumptionRepository
    private val authRepository = app.authRepository

    private val _uiState = MutableStateFlow(buildState(summarize(attendanceRepository.records.value), tipIndex = 0))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        // Keep the attendance card in sync with saved attendance records.
        viewModelScope.launch {
            attendanceRepository.records.collect { records ->
                _uiState.update { it.copy(attendance = summarize(records)) }
            }
        }
    }

    init {
        // Recalculate usage, bill, trend and tips whenever the appliances, other charges, saved
        // consumption history or the signed-in profile change.
        viewModelScope.launch {
            combine(
                applianceRepository.appliances,
                billingRepository.otherCharges,
                consumptionRepository.state,
                authRepository.authState,
                billingRepository.bills
            ) { _, _, _, _, _ -> }.collect {
                _uiState.update { current -> buildState(current.attendance, current.tipIndex) }
            }
        }
    }

    fun showNextTip() {
        _uiState.update { it.copy(tipIndex = (it.tipIndex + 1) % it.tips.size) }
    }

    private fun buildState(attendance: AttendanceSummary, tipIndex: Int): DashboardUiState {
        val appliances = applianceRepository.appliances.value
        val rate = SampleData.ratePerKwh
        val today = LocalDate.now()

        // Same calculations as the Usage and Billing screens, so the numbers always agree.
        val bill = estimateBill(appliances, rate, billingRepository.otherCharges.value, today)
        val consumption = estimateConsumption(appliances, rate, today)
        val totalKwh = consumption.monthlyKwh

        val hour = LocalTime.now().hour
        val greeting = when {
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
        val monthLabel = today.format(DateTimeFormatter.ofPattern("MMMM yyyy"))

        // Earlier months come only from saved history; the current month uses the live estimate.
        val saved = (consumptionRepository.state.value as? ConsumptionHistoryState.Ready)?.monthly.orEmpty()
        val bars = monthlyBars(saved, YearMonth.from(today))
        val trend = bars.dropLast(1).filter { it.hasData }.map { it.label to it.kwh!! } +
            (bars.last().label to totalKwh)
        val comparison = compareMonths(consumption, saved, today)
        val previousLabel = bars[bars.lastIndex - 1].label

        val top = appliances.maxByOrNull { it.monthlyKwh }
        val tips = buildList {
            if (top != null && totalKwh > 0) {
                val share = (top.monthlyKwh / totalKwh * 100).roundToInt()
                add(
                    SavingTip(
                        "Your biggest energy user",
                        "${top.name} makes up about $share% of your estimated usage. " +
                            "Shortening its daily hours is the quickest way to lower your bill."
                    )
                )
            }
            add(SavingTip("Unplug idle chargers", "Chargers and adapters draw a little power even when nothing is connected. Unplug them when you're done."))
            add(SavingTip("Switch off when you leave", "Turn off your fan and lights when you check out of the room. It adds up over a month."))
            add(SavingTip("Share big appliances", "Split cooking appliances like rice cookers with roommates to cut the number of separate uses."))
            add(SavingTip("Use LED lighting", "LED lamps use far less power than older bulbs for the same brightness."))
        }

        val user = authRepository.currentUser
        val overdue = billingRepository.bills.value.filter { it.statusOn(today) == PaymentStatus.OVERDUE }
        val overdueDetail = overdue.firstOrNull()?.let { "${it.month.displayName()} · ${it.total.toPeso()} past due" }
        val parts = (user?.fullName ?: SampleData.userName).split(' ').filter { it.isNotBlank() }
        return DashboardUiState(
            greeting = greeting,
            firstName = parts.firstOrNull() ?: "there",
            initials = parts.take(2).mapNotNull { it.firstOrNull() }.joinToString(""),
            location = "${user?.dormitory ?: SampleData.dormitory} · ${user?.room ?: SampleData.room}",
            monthLabel = monthLabel,
            monthlyBill = bill.total,
            dueDate = YearMonth.from(today).atEndOfMonth().plusDays(BILL_DUE_DAYS_AFTER_PERIOD),
            dailyCost = consumption.dailyCost,
            ratePerKwh = rate,
            totalKwh = totalKwh,
            applianceCount = appliances.size,
            attendance = attendance,
            monthlyTrend = trend,
            changePercent = comparison.changePercent,
            changeVsLabel = previousLabel,
            tips = tips,
            tipIndex = tipIndex.coerceIn(0, tips.lastIndex),
            overdueBills = overdue.size,
            overdueBillDetail = overdueDetail
        )
    }

    private fun summarize(records: List<AttendanceRecord>): AttendanceSummary {
        val today = records.recordFor(LocalDate.now())
        return when {
            today == null -> AttendanceSummary(false, "Not checked in", "Tap to check in for today")
            today.checkOutMillis == null -> AttendanceSummary(true, "Checked in", "Since ${today.checkInMillis.toTimeText()} today")
            else -> AttendanceSummary(true, "Checked out", "Left at ${today.checkOutMillis.toTimeText()}")
        }
    }
}
