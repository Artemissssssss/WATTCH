package com.wattch.app.ui.screens.billing

import com.wattch.app.data.RoomBillRecord
import com.wattch.app.data.RoomBillHistoryEntry
import com.wattch.app.data.SampleData
import com.wattch.app.data.TenantBillShare
import com.wattch.app.model.BillRecord
import com.wattch.app.model.OtherCharge
import com.wattch.app.model.PaymentStatus
import java.time.LocalDate

enum class BillFilter(val label: String, val status: PaymentStatus?) {
    ALL("All", null),
    PENDING("Pending", PaymentStatus.PENDING),
    OVERDUE("Overdue", PaymentStatus.OVERDUE),
    PAID("Paid", PaymentStatus.PAID)
}

data class BillingUiState(
    val today: LocalDate = LocalDate.now(),
    val ratePerKwh: Double = 0.0,

    // Personal billing data
    val current: BillRecord? = null,
    val allBills: List<BillRecord> = emptyList(),
    val filter: BillFilter = BillFilter.ALL,
    val otherCharges: List<OtherCharge> = emptyList(),

    // Payment status data
    val pendingCount: Int = 0,
    val overdueCount: Int = 0,
    val paidCount: Int = 0,
    val outstandingTotal: Double = 0.0,

    // Shared room billing data
    val roomBill: RoomBillRecord? = null,
    val tenantShares: List<TenantBillShare> = emptyList(),
    val roomBillHistory: List<RoomBillHistoryEntry> = emptyList(),
    val isRoomAdmin: Boolean = false,

    // Logged-in user
    val currentUserId: String? = null,

    val location: String =
        "${SampleData.dormitory} · ${SampleData.room}"
) {

    val visibleBills: List<BillRecord>
        get() = filter.status?.let { status ->
            allBills.filter {
                it.statusOn(today) == status
            }
        } ?: allBills

    // The current tenant's share only.
    val myTenantShare: TenantBillShare?
        get() = tenantShares.firstOrNull {
            it.userId == currentUserId
        }

    // Admin sees all shares. Tenant sees only their own.
    val visibleTenantShares: List<TenantBillShare>
        get() = if (isRoomAdmin) {
            tenantShares
        } else {
            tenantShares.filter {
                it.userId == currentUserId
            }
        }

    private val currentRoomBillHistory: RoomBillHistoryEntry?
        get() {
            val currentMonth = roomBill?.month ?: return null

            return roomBillHistory.firstOrNull {
                it.bill.month == currentMonth
            }
        }

    val roomBillUnallocatedUsageAmount: Double
        get() = currentRoomBillHistory?.unallocatedUsageAmount ?: 0.0

    val roomBillUnallocatedFixedAmount: Double
        get() = currentRoomBillHistory?.unallocatedFixedAmount ?: 0.0

    val roomBillUnallocatedAmount: Double
        get() = roomBillUnallocatedUsageAmount +
                roomBillUnallocatedFixedAmount

    fun visibleHistoryShares(
        entry: RoomBillHistoryEntry
    ): List<TenantBillShare> {
        return if (isRoomAdmin) {
            entry.tenantShares
        } else {
            entry.tenantShares.filter {
                it.userId == currentUserId
            }
        }
    }

    fun countFor(filter: BillFilter): Int = when (filter) {
        BillFilter.ALL -> allBills.size
        BillFilter.PENDING -> pendingCount
        BillFilter.OVERDUE -> overdueCount
        BillFilter.PAID -> paidCount
    }

    fun billFor(id: String): BillRecord? =
        allBills.firstOrNull { it.id == id }
}