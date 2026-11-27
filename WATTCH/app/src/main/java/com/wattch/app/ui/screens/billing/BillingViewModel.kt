
package com.wattch.app.ui.screens.billing

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.wattch.app.WattchApplication
import com.wattch.app.data.RoomBillHistoryEntry
import com.wattch.app.data.RoomBillRecord
import com.wattch.app.data.SampleData
import com.wattch.app.data.TenantBillShare
import com.wattch.app.model.OtherCharge
import com.wattch.app.model.PaymentStatus
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class PersonalBillingData(
    val state: BillingUiState
)

private data class RoomBillingData(
    val roomBill: RoomBillRecord?,
    val tenantShares: List<TenantBillShare>,
    val roomBillHistory: List<RoomBillHistoryEntry>,
    val isRoomAdmin: Boolean
)

class BillingViewModel(application: Application) :
    AndroidViewModel(application) {

    private val app = getApplication<WattchApplication>()

    private val repository = app.billingRepository
    private val authRepository = app.authRepository

    private val filter = MutableStateFlow(BillFilter.ALL)
    private val today = MutableStateFlow(LocalDate.now())

    private val personalBillingData = combine(
        repository.bills,
        repository.otherCharges,
        filter,
        today,
        authRepository.authState
    ) { bills, charges, selectedFilter, now, _ ->

        val statuses = bills.map {
            it.statusOn(now)
        }

        val user = authRepository.currentUser

        // Get the authenticated Firebase user's UID.
        val currentUserId = FirebaseAuth.getInstance()
            .currentUser
            ?.uid

        val location =
            "${user?.dormitory ?: SampleData.dormitory} · ${user?.room ?: SampleData.room}"

        PersonalBillingData(
            BillingUiState(
                today = now,
                ratePerKwh = SampleData.ratePerKwh,

                current = bills.firstOrNull {
                    it.month == YearMonth.from(now)
                },

                allBills = bills,
                filter = selectedFilter,
                otherCharges = charges,

                pendingCount = statuses.count {
                    it == PaymentStatus.PENDING
                },

                overdueCount = statuses.count {
                    it == PaymentStatus.OVERDUE
                },

                paidCount = statuses.count {
                    it == PaymentStatus.PAID
                },

                outstandingTotal = bills
                    .filter {
                        it.statusOn(now) != PaymentStatus.PAID
                    }
                    .sumOf {
                        it.total
                    },

                currentUserId = currentUserId,
                location = location
            )
        )
    }

    private val roomBillingData = combine(
        repository.roomBill,
        repository.tenantShares,
        repository.roomBillHistory,
        repository.isRoomAdmin
    ) { roomBill, shares, history, isAdmin ->

        RoomBillingData(
            roomBill = roomBill,
            tenantShares = shares,
            roomBillHistory = history,
            isRoomAdmin = isAdmin
        )
    }

    val uiState: StateFlow<BillingUiState> = combine(
        personalBillingData,
        roomBillingData
    ) { personal, room ->

        personal.state.copy(
            roomBill = room.roomBill,
            tenantShares = room.tenantShares,
            roomBillHistory = room.roomBillHistory,
            isRoomAdmin = room.isRoomAdmin
        )

    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BillingUiState()
    )

    fun refresh() {
        viewModelScope.launch {
            repository.refresh()
            today.value = LocalDate.now()
        }
    }

    fun selectFilter(value: BillFilter) {
        filter.value = value
    }

    fun markPaid(id: String) {
        viewModelScope.launch {
            repository.markPaid(id)
        }
    }

    fun undoPaid(id: String) {
        viewModelScope.launch {
            repository.markUnpaid(id)
        }
    }

    fun saveOtherCharges(charges: List<OtherCharge>) {
        viewModelScope.launch {
            repository.setOtherCharges(charges)
        }
    }

    fun addSampleBills() {
        viewModelScope.launch {
            repository.addSampleBills()
        }
    }

    /**
     * Saves the total electricity bill and its fixed-charge portion.
     *
     * fixedAmount is already included in amount.
     */
    fun saveRoomBill(
        amount: Double,
        fixedAmount: Double = 0.0,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {

            if (
                !amount.isFinite() ||
                !fixedAmount.isFinite() ||
                amount < 0.0 ||
                fixedAmount < 0.0 ||
                fixedAmount > amount
            ) {
                onResult(false)
                return@launch
            }

            val success = repository.saveRoomBill(
                totalAmount = amount,
                fixedAmount = fixedAmount,
                month = YearMonth.now()
            )

            onResult(success)
        }
    }
}
