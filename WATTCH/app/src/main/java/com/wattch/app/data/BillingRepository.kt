
package com.wattch.app.data

import android.content.Context
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.wattch.app.model.Appliance
import com.wattch.app.model.BillLineItem
import com.wattch.app.model.BillRecord
import com.wattch.app.model.OtherCharge
import com.wattch.app.model.estimateBill
import com.wattch.app.model.toRecord
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private val MANILA_ZONE = ZoneId.of("Asia/Manila")

data class RoomBillRecord(
    val month: YearMonth,
    val totalAmount: Double,
    val enteredBy: String,
    val updatedAtMillis: Long,
    val fixedAmount: Double = 0.0,
    val usageAmount: Double? = null,
    val roomKwh: Double = 0.0,
    val commonAreaKwh: Double = 0.0,
    val commonAreaAmount: Double = 0.0,
    val commonAreaSharePerTenant: Double = 0.0,
    val fixedChargeSharePerTenant: Double = 0.0
)

data class TenantBillShare(
    val userId: String,
    val tenantName: String,
    val presentDays: Int,
    val usageBasedShare: Double,
    val fixedChargeShare: Double = 0.0,
    val commonAreaShare: Double = 0.0
) {
    val totalShare: Double
        get() = usageBasedShare +
                commonAreaShare +
                fixedChargeShare
}

data class RoomBillHistoryEntry(
    val bill: RoomBillRecord,
    val tenantShares: List<TenantBillShare>,
    val unallocatedAmount: Double,
    val unallocatedUsageAmount: Double = unallocatedAmount,
    val unallocatedFixedAmount: Double = 0.0
)

private data class RoomBillCalculation(
    val tenantShares: List<TenantBillShare>,
    val unallocatedUsageAmount: Double,
    val unallocatedFixedAmount: Double
) {
    val unallocatedAmount: Double
        get() = unallocatedUsageAmount + unallocatedFixedAmount
}

private data class RoomAttendanceEntry(
    val userId: String,
    val tenantName: String,
    val checkInMillis: Long,
    val checkOutMillis: Long?
)

private data class RoomTenantMember(
    val userId: String,
    val tenantName: String
)

class BillingRepository(
    context: Context,
    private val applianceRepository: ApplianceRepository,
    private val rateProvider: () -> Double = {
        SampleData.ratePerKwh
    }
) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val mutex = Mutex()

    private val legacyBills = readBills()
    private val legacyOtherCharges = readOtherCharges()

    // ---------------------------------------------------------
    // PERSONAL BILLING STATE
    // ---------------------------------------------------------

    private val _bills = MutableStateFlow(
        legacyBills.sortedByDescending { it.month }
    )

    val bills: StateFlow<List<BillRecord>> = _bills.asStateFlow()

    private val _otherCharges =
        MutableStateFlow(legacyOtherCharges)

    val otherCharges: StateFlow<List<OtherCharge>> =
        _otherCharges.asStateFlow()

    // ---------------------------------------------------------
    // SHARED ROOM BILLING STATE
    // ---------------------------------------------------------

    private val _roomBill =
        MutableStateFlow<RoomBillRecord?>(null)

    val roomBill: StateFlow<RoomBillRecord?> =
        _roomBill.asStateFlow()

    private val _tenantShares =
        MutableStateFlow<List<TenantBillShare>>(emptyList())

    val tenantShares: StateFlow<List<TenantBillShare>> =
        _tenantShares.asStateFlow()

    private val _roomBillHistory =
        MutableStateFlow<List<RoomBillHistoryEntry>>(emptyList())

    val roomBillHistory: StateFlow<List<RoomBillHistoryEntry>> =
        _roomBillHistory.asStateFlow()

    private val _isRoomAdmin = MutableStateFlow(false)

    val isRoomAdmin: StateFlow<Boolean> =
        _isRoomAdmin.asStateFlow()

    // ---------------------------------------------------------
    // FIRESTORE LISTENERS
    // ---------------------------------------------------------

    private var billsListener: ListenerRegistration? = null
    private var settingsListener: ListenerRegistration? = null
    private var profileListener: ListenerRegistration? = null

    private var roomBillsListener: ListenerRegistration? = null
    private var roomAttendanceListener: ListenerRegistration? = null
    private var roomMembersListener: ListenerRegistration? = null

    private var authListener: FirebaseAuth.AuthStateListener? = null
    private var applianceJob: Job? = null
    private var appScope: CoroutineScope? = null

    private var currentUid: String? = null
    private var currentHouseholdId: String? = null
    private var currentRoomId: String? = null
    private var currentRoomIsAdmin: Boolean = false

    private var currentTenantName: String = "Tenant"

    private var roomAttendanceEntries =
        emptyList<RoomAttendanceEntry>()

    private var roomTenantMembers =
        emptyList<RoomTenantMember>()

    private var roomBillRecords =
        emptyList<RoomBillRecord>()

    // ---------------------------------------------------------
    // FIRESTORE REFERENCES
    // ---------------------------------------------------------

    private fun billsCollection(uid: String) =
        db.collection("users")
            .document(uid)
            .collection("bills")

    private fun settingsDocument(uid: String) =
        db.collection("users")
            .document(uid)
            .collection("metadata")
            .document("billingSettings")

    private fun userDocument(uid: String) =
        db.collection("users").document(uid)

    private fun roomBillsCollection(
        householdId: String,
        roomId: String
    ) =
        db.collection("households")
            .document(householdId)
            .collection("rooms")
            .document(roomId)
            .collection("bills")

    private fun roomAttendanceCollection(
        householdId: String,
        roomId: String
    ) =
        db.collection("households")
            .document(householdId)
            .collection("rooms")
            .document(roomId)
            .collection("attendance")

    fun get(id: String): BillRecord? =
        _bills.value.firstOrNull { it.id == id }

    // ---------------------------------------------------------
    // START
    // ---------------------------------------------------------

    fun start(scope: CoroutineScope) {
        if (appScope != null) return

        appScope = scope

        // Wait for the room appliance list to finish loading.
        // Recalculate whenever the list or readiness changes.
        applianceJob = scope.launch {
            combine(
                applianceRepository.appliances,
                applianceRepository.isReady
            ) { _, isReady ->
                isReady
            }.collect { isReady ->
                if (isReady) {
                    syncCurrentBill()
                }
            }
        }

        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid

            if (uid != currentUid) {
                currentUid = uid

                scope.launch {
                    handleUserChange(firebaseAuth.currentUser)
                }
            }
        }

        authListener = listener
        auth.addAuthStateListener(listener)
    }

    // ---------------------------------------------------------
    // USER CHANGE
    // ---------------------------------------------------------

    private suspend fun handleUserChange(user: FirebaseUser?) {

        billsListener?.remove()
        settingsListener?.remove()
        profileListener?.remove()

        detachRoomListeners()

        billsListener = null
        settingsListener = null
        profileListener = null

        currentHouseholdId = null
        currentRoomId = null
        currentRoomIsAdmin = false
        currentTenantName = "Tenant"

        roomAttendanceEntries = emptyList()
        roomTenantMembers = emptyList()
        roomBillRecords = emptyList()

        _roomBill.value = null
        _tenantShares.value = emptyList()
        _roomBillHistory.value = emptyList()
        _isRoomAdmin.value = false

        val uid = user?.uid

        if (uid == null) {
            _bills.value = emptyList()
            _otherCharges.value = emptyList()
            return
        }

        billsListener = billsCollection(uid)
            .addSnapshotListener { snapshot, error ->

                if (error != null || snapshot == null) {
                    android.util.Log.e(
                        "WATTCH_BILLING",
                        "Failed to load personal bills",
                        error
                    )
                    return@addSnapshotListener
                }

                val loadedBills = snapshot.documents.mapNotNull { document ->
                    try {
                        documentToBill(document.data)
                    } catch (e: Exception) {
                        null
                    }
                }

                _bills.value = loadedBills
                    .distinctBy { it.month }
                    .sortedByDescending { it.month }
            }

        settingsListener = settingsDocument(uid)
            .addSnapshotListener { snapshot, error ->

                if (error != null || snapshot == null || !snapshot.exists()) {
                    return@addSnapshotListener
                }

                _otherCharges.value = readFirestoreCharges(
                    snapshot.get("otherCharges")
                )
            }

        profileListener = userDocument(uid)
            .addSnapshotListener { snapshot, error ->

                if (error != null || snapshot == null || !snapshot.exists()) {
                    android.util.Log.e(
                        "WATTCH_BILLING",
                        "Failed to load user profile",
                        error
                    )
                    return@addSnapshotListener
                }

                val householdId = snapshot.getString("householdId")
                val roomId = snapshot.getString("room")
                val role = snapshot.getString("role")

                val isActive = snapshot.getBoolean("active") != false
                val isAdmin = role == "admin" && isActive

                val tenantName = snapshot.getString("fullName")
                    ?.takeIf { it.isNotBlank() }
                    ?: "Tenant"

                currentTenantName = tenantName

                val hasValidRoom =
                    !householdId.isNullOrBlank() &&
                            !roomId.isNullOrBlank() &&
                            isActive

                _isRoomAdmin.value = isAdmin && hasValidRoom

                if (!hasValidRoom) {

                    detachRoomListeners()

                    currentHouseholdId = null
                    currentRoomId = null
                    currentRoomIsAdmin = false

                    roomAttendanceEntries = emptyList()
                    roomTenantMembers = emptyList()
                    roomBillRecords = emptyList()

                    _roomBill.value = null
                    _tenantShares.value = emptyList()
                    _roomBillHistory.value = emptyList()

                    return@addSnapshotListener
                }

                val validHouseholdId = householdId!!
                val validRoomId = roomId!!

                val roomOrRoleChanged =
                    validHouseholdId != currentHouseholdId ||
                            validRoomId != currentRoomId ||
                            isAdmin != currentRoomIsAdmin

                if (roomOrRoleChanged) {
                    attachRoomListeners(
                        householdId = validHouseholdId,
                        roomId = validRoomId,
                        isAdmin = isAdmin,
                        userId = uid,
                        tenantName = tenantName
                    )
                } else if (!isAdmin) {
                    // Keep the signed-in tenant's name updated.
                    roomTenantMembers = listOf(
                        RoomTenantMember(uid, tenantName)
                    )

                    recalculateTenantShares()
                    recalculateRoomBillHistory()
                }
            }

        migrateLegacyData(uid)
        syncCurrentBill()
    }

    // ---------------------------------------------------------
    // SHARED ROOM LISTENERS
    // ---------------------------------------------------------

    private fun detachRoomListeners() {
        roomBillsListener?.remove()
        roomAttendanceListener?.remove()
        roomMembersListener?.remove()

        roomBillsListener = null
        roomAttendanceListener = null
        roomMembersListener = null
    }

    private fun attachRoomListeners(
        householdId: String,
        roomId: String,
        isAdmin: Boolean,
        userId: String,
        tenantName: String
    ) {

        detachRoomListeners()

        currentHouseholdId = householdId
        currentRoomId = roomId
        currentRoomIsAdmin = isAdmin

        currentTenantName = tenantName

        roomAttendanceEntries = emptyList()
        roomTenantMembers = emptyList()
        roomBillRecords = emptyList()

        _roomBill.value = null
        _tenantShares.value = emptyList()
        _roomBillHistory.value = emptyList()

        // -----------------------------------------------------
        // ROOM BILL DOCUMENTS
        // -----------------------------------------------------

        roomBillsListener = roomBillsCollection(
            householdId,
            roomId
        ).addSnapshotListener { snapshot, error ->

            if (error != null || snapshot == null) {
                android.util.Log.e(
                    "WATTCH_BILLING",
                    "Failed to load room bills",
                    error
                )
                return@addSnapshotListener
            }

            roomBillRecords = snapshot.documents
                .mapNotNull { document ->
                    documentToRoomBill(document.data)
                }
                .distinctBy { it.month }
                .sortedByDescending { it.month }

            val currentMonth = YearMonth.now(MANILA_ZONE)

            _roomBill.value = roomBillRecords.firstOrNull {
                it.month == currentMonth
            }

            recalculateTenantShares()
            recalculateRoomBillHistory()
        }

        // -----------------------------------------------------
        // ROOM ATTENDANCE DOCUMENTS
        // -----------------------------------------------------

        roomAttendanceListener = roomAttendanceCollection(
            householdId,
            roomId
        ).addSnapshotListener { snapshot, error ->

            if (error != null || snapshot == null) {
                android.util.Log.e(
                    "WATTCH_BILLING",
                    "Failed to load room attendance",
                    error
                )
                return@addSnapshotListener
            }

            roomAttendanceEntries = snapshot.documents.mapNotNull { document ->

                val uid = document.getString("uid")
                    ?: return@mapNotNull null

                val checkIn = document.get("checkInMillis") as? Number
                    ?: return@mapNotNull null

                val checkOut = document.get("checkOutMillis") as? Number

                val attendanceName =
                    document.getString("tenantName")
                        ?: document.getString("fullName")
                        ?: "Tenant"

                RoomAttendanceEntry(
                    userId = uid,
                    tenantName = attendanceName,
                    checkInMillis = checkIn.toLong(),
                    checkOutMillis = checkOut?.toLong()
                )
            }

            recalculateTenantShares()
            recalculateRoomBillHistory()
        }

        // -----------------------------------------------------
        // ROOM MEMBERS
        // -----------------------------------------------------

        if (isAdmin) {

            roomMembersListener = db.collection("users")
                .whereEqualTo("householdId", householdId)
                .whereEqualTo("room", roomId)
                .whereEqualTo("role", "member")
                .whereEqualTo("active", true)
                .addSnapshotListener { snapshot, error ->

                    if (error != null || snapshot == null) {
                        android.util.Log.e(
                            "WATTCH_BILLING",
                            "Failed to listen to room tenants",
                            error
                        )
                        return@addSnapshotListener
                    }

                    roomTenantMembers = snapshot.documents.mapNotNull { document ->

                        val memberId = document.id

                        val name = document.getString("fullName")
                            ?.takeIf { it.isNotBlank() }
                            ?: "Tenant"

                        RoomTenantMember(
                            userId = memberId,
                            tenantName = name
                        )
                    }.sortedBy { it.tenantName.lowercase() }

                    recalculateTenantShares()
                    recalculateRoomBillHistory()
                }

        } else {

            roomTenantMembers = listOf(
                RoomTenantMember(
                    userId = userId,
                    tenantName = tenantName
                )
            )

            recalculateTenantShares()
            recalculateRoomBillHistory()
        }
    }

    // ---------------------------------------------------------
    // SAVE ACTUAL ROOM BILL - LEGACY FUNCTION
    // ---------------------------------------------------------

    suspend fun saveRoomBill(
        totalAmount: Double,
        fixedAmount: Double = 0.0,
        month: YearMonth = YearMonth.now(MANILA_ZONE)
    ): Boolean {

        val uid = auth.currentUser?.uid ?: return false
        val householdId = currentHouseholdId ?: return false
        val roomId = currentRoomId ?: return false

        if (
            !totalAmount.isFinite() ||
            !fixedAmount.isFinite() ||
            totalAmount < 0.0 ||
            fixedAmount < 0.0 ||
            fixedAmount > totalAmount
        ) {
            return false
        }

        if (!_isRoomAdmin.value) return false

        return try {

            val data = mapOf(
                "month" to month.toString(),
                "totalAmount" to totalAmount,
                "fixedAmount" to fixedAmount,
                "enteredBy" to uid,
                "updatedAt" to Timestamp.now()
            )

            roomBillsCollection(householdId, roomId)
                .document(month.toString())
                .set(data, SetOptions.merge())
                .await()

            true

        } catch (e: Exception) {
            android.util.Log.e(
                "WATTCH_BILLING",
                "Failed to save room bill",
                e
            )
            false
        }
    }

    // ---------------------------------------------------------
    // ROOM BILL DOCUMENT CONVERSION
    // ---------------------------------------------------------

    private fun documentToRoomBill(
        data: Map<String, Any?>?
    ): RoomBillRecord? {

        if (data == null) return null

        return try {

            val month = YearMonth.parse(
                data["month"] as? String ?: return null
            )

            val amount = (
                    data["totalAmount"] as? Number ?: return null
                    ).toDouble()

            val fixedAmount = (
                    data["fixedAmount"] as? Number
                    )?.toDouble() ?: 0.0

            val enteredBy = data["enteredBy"] as? String ?: ""

            val updatedAt = when (val value = data["updatedAt"]) {
                is Timestamp -> value.toDate().time
                is Number -> value.toLong()
                else -> 0L
            }

            RoomBillRecord(
                month = month,
                totalAmount = amount,
                enteredBy = enteredBy,
                updatedAtMillis = updatedAt,
                fixedAmount = fixedAmount,
                usageAmount = (
                        data["usageAmount"] as? Number
                        )?.toDouble(),
                roomKwh = (
                        data["roomKwh"] as? Number
                        )?.toDouble() ?: 0.0,
                commonAreaKwh = (
                        data["commonAreaKwh"] as? Number
                        )?.toDouble() ?: 0.0,
                commonAreaAmount = (
                        data["commonAreaAmount"] as? Number
                        )?.toDouble() ?: 0.0,
                commonAreaSharePerTenant = (
                        data["commonAreaSharePerTenant"] as? Number
                        )?.toDouble() ?: 0.0,
                fixedChargeSharePerTenant = (
                        data["fixedChargeSharePerTenant"] as? Number
                        )?.toDouble() ?: 0.0
            )

        } catch (e: Exception) {
            null
        }
    }

    // ---------------------------------------------------------
    // ATTENDANCE-BASED BILL CALCULATION
    // ---------------------------------------------------------

    private fun calculateTenantShares(
        bill: RoomBillRecord
    ): RoomBillCalculation {

        if (!bill.totalAmount.isFinite() || bill.totalAmount < 0.0) {
            return RoomBillCalculation(
                tenantShares = emptyList(),
                unallocatedUsageAmount = 0.0,
                unallocatedFixedAmount = 0.0
            )
        }

        val month = bill.month
        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()
        val daysInMonth = month.lengthOfMonth()

        val totalCents = (bill.totalAmount * 100.0)
            .roundToLong()
            .coerceAtLeast(0L)

        val legacyFixedCents = (bill.fixedAmount * 100.0)
            .roundToLong()
            .coerceIn(0L, totalCents)

        val isNewBuildingAllocation = bill.usageAmount != null

        val usageAmount = (
                bill.usageAmount ?: (bill.totalAmount - bill.fixedAmount)
                ).coerceAtLeast(0.0)

        val usageCents = (usageAmount * 100.0)
            .roundToLong()
            .coerceAtLeast(0L)

        val presentDatesByTenant =
            mutableMapOf<String, MutableSet<LocalDate>>()

        val occupantsByDate =
            mutableMapOf<LocalDate, MutableSet<String>>()

        // -----------------------------------------------------
        // COLLECT ATTENDANCE
        // -----------------------------------------------------

        for (entry in roomAttendanceEntries) {

            val checkInDate = Instant
                .ofEpochMilli(entry.checkInMillis)
                .atZone(MANILA_ZONE)
                .toLocalDate()

            val checkOutDate = entry.checkOutMillis?.let {
                Instant.ofEpochMilli(it)
                    .atZone(MANILA_ZONE)
                    .toLocalDate()
            } ?: checkInDate

            val startDate = maxOf(checkInDate, monthStart)
            val endDate = minOf(checkOutDate, monthEnd)

            if (startDate.isAfter(endDate)) continue

            val tenantDates = presentDatesByTenant
                .getOrPut(entry.userId) { mutableSetOf() }

            var date = startDate

            while (!date.isAfter(endDate)) {

                occupantsByDate
                    .getOrPut(date) { mutableSetOf() }
                    .add(entry.userId)

                tenantDates.add(date)

                date = date.plusDays(1)
            }
        }

        // -----------------------------------------------------
        // ALLOCATE ROOM USAGE BY DAILY ATTENDANCE
        // -----------------------------------------------------

        val usageAmountsByTenant = mutableMapOf<String, Long>()

        val baseDailyCents = usageCents / daysInMonth
        val extraDailyCents = usageCents % daysInMonth

        for (dayIndex in 0 until daysInMonth) {

            val date = monthStart.plusDays(dayIndex.toLong())

            val occupants = occupantsByDate[date]
                .orEmpty()
                .sorted()

            if (occupants.isEmpty()) continue

            val dailyCents = baseDailyCents +
                    if (dayIndex.toLong() < extraDailyCents) 1L else 0L

            val baseShare = dailyCents / occupants.size
            val remainingCents = dailyCents % occupants.size

            occupants.forEachIndexed { index, uid ->

                val tenantShare = baseShare +
                        if (index < remainingCents.toInt()) 1L else 0L

                usageAmountsByTenant[uid] =
                    (usageAmountsByTenant[uid] ?: 0L) + tenantShare
            }
        }

        val allocatedUsageCents = usageAmountsByTenant.values.sum()

        val unallocatedUsageCents =
            (usageCents - allocatedUsageCents).coerceAtLeast(0L)

        // -----------------------------------------------------
        // FIXED CHARGE
        // -----------------------------------------------------

        val buildingFixedShareCents = (
                bill.fixedChargeSharePerTenant * 100.0
                ).roundToLong().coerceAtLeast(0L)

        val legacyFixedShares = mutableMapOf<String, Long>()

        if (
            !isNewBuildingAllocation &&
            currentRoomIsAdmin &&
            roomTenantMembers.isNotEmpty()
        ) {

            val sortedMemberIds = roomTenantMembers
                .map { it.userId }
                .sorted()

            val baseFixedShare =
                legacyFixedCents / sortedMemberIds.size

            val remainingFixedCents =
                legacyFixedCents % sortedMemberIds.size

            sortedMemberIds.forEachIndexed { index, uid ->

                legacyFixedShares[uid] = baseFixedShare +
                        if (index < remainingFixedCents.toInt()) 1L else 0L
            }
        }

        val allocatedLegacyFixedCents = legacyFixedShares.values.sum()

        val unallocatedFixedCents = when {
            isNewBuildingAllocation -> 0L

            currentRoomIsAdmin -> {
                (legacyFixedCents - allocatedLegacyFixedCents)
                    .coerceAtLeast(0L)
            }

            else -> legacyFixedCents
        }

        // -----------------------------------------------------
        // COMMON-AREA SHARE
        // -----------------------------------------------------

        val commonAreaShareCents = (
                bill.commonAreaSharePerTenant * 100.0
                ).roundToLong().coerceAtLeast(0L)

        // -----------------------------------------------------
        // FINAL TENANT CONTRIBUTIONS
        // -----------------------------------------------------

        val shares = roomTenantMembers.map { member ->

            val usageShareCents =
                usageAmountsByTenant[member.userId] ?: 0L

            val fixedShareCents = if (isNewBuildingAllocation) {
                buildingFixedShareCents
            } else {
                legacyFixedShares[member.userId] ?: 0L
            }

            TenantBillShare(
                userId = member.userId,
                tenantName = member.tenantName,
                presentDays = presentDatesByTenant[member.userId]?.size ?: 0,
                usageBasedShare = usageShareCents / 100.0,
                fixedChargeShare = fixedShareCents / 100.0,
                commonAreaShare = commonAreaShareCents / 100.0
            )

        }.sortedBy { it.tenantName.lowercase() }

        return RoomBillCalculation(
            tenantShares = shares,
            unallocatedUsageAmount = unallocatedUsageCents / 100.0,
            unallocatedFixedAmount = unallocatedFixedCents / 100.0
        )
    }

    // ---------------------------------------------------------
    // RECALCULATE CURRENT TENANT SHARES
    // ---------------------------------------------------------

    private fun recalculateTenantShares() {

        val bill = _roomBill.value

        _tenantShares.value = if (bill == null) {
            emptyList()
        } else {
            calculateTenantShares(bill).tenantShares
        }
    }

    // ---------------------------------------------------------
    // RECALCULATE ROOM BILL HISTORY
    // ---------------------------------------------------------

    private fun recalculateRoomBillHistory() {

        _roomBillHistory.value = roomBillRecords.map { bill ->

            val calculation = calculateTenantShares(bill)

            RoomBillHistoryEntry(
                bill = bill,
                tenantShares = calculation.tenantShares,
                unallocatedAmount = calculation.unallocatedAmount,
                unallocatedUsageAmount =
                    calculation.unallocatedUsageAmount,
                unallocatedFixedAmount =
                    calculation.unallocatedFixedAmount
            )
        }
    }

    // ---------------------------------------------------------
    // PERSONAL BILL MIGRATION
    // ---------------------------------------------------------

    private suspend fun migrateLegacyData(uid: String) {

        try {

            val settingsRef = settingsDocument(uid)
            val settingsSnapshot = settingsRef.get().await()

            if (settingsSnapshot.getBoolean("legacyBillsMigrated") == true) {
                return
            }

            for (bill in legacyBills) {

                val billRef = billsCollection(uid).document(bill.id)
                val existing = billRef.get().await()

                if (!existing.exists()) {
                    billRef.set(billToMap(bill)).await()
                }
            }

            if (!settingsSnapshot.contains("otherCharges")) {

                settingsRef.set(
                    mapOf(
                        "otherCharges" to
                                chargesToFirestore(legacyOtherCharges)
                    ),
                    SetOptions.merge()
                ).await()
            }

            settingsRef.set(
                mapOf("legacyBillsMigrated" to true),
                SetOptions.merge()
            ).await()

        } catch (e: Exception) {
            android.util.Log.e(
                "WATTCH_BILLING",
                "Legacy billing migration failed",
                e
            )
        }
    }

    // ---------------------------------------------------------
    // PERSONAL BILL PAYMENT
    // ---------------------------------------------------------

    suspend fun markPaid(
        id: String,
        date: LocalDate = LocalDate.now(MANILA_ZONE)
    ): Boolean = mutex.withLock {

        syncLocked()

        val bill = get(id) ?: return@withLock false

        if (bill.isPaid) return@withLock false

        saveBill(
            bill.copy(
                paidDate = date,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun markUnpaid(id: String): Boolean =
        mutex.withLock {

            val bill = get(id) ?: return@withLock false

            if (!bill.isPaid) return@withLock false

            val updated = bill.copy(
                paidDate = null,
                updatedAtMillis = System.currentTimeMillis()
            )

            val saved = saveBill(updated)

            if (saved) {
                syncLocked()
            }

            saved
        }

    // ---------------------------------------------------------
    // PERSONAL OTHER CHARGES
    // ---------------------------------------------------------

    suspend fun setOtherCharges(
        charges: List<OtherCharge>
    ): Boolean = mutex.withLock {

        val uid = auth.currentUser?.uid ?: run {
            android.util.Log.e(
                "WATTCH_BILLING",
                "No authenticated user"
            )
            return@withLock false
        }

        try {

            settingsDocument(uid).set(
                mapOf(
                    "otherCharges" to chargesToFirestore(charges)
                ),
                SetOptions.merge()
            ).await()

            _otherCharges.value = charges

            syncLocked()

            true

        } catch (e: Exception) {

            android.util.Log.e(
                "WATTCH_BILLING",
                "Failed to save other charges",
                e
            )

            false
        }
    }

    // ---------------------------------------------------------
    // SAMPLE PERSONAL BILLS
    // ---------------------------------------------------------

    suspend fun addSampleBills(count: Int = 4): Int =
        mutex.withLock {

            val uid = auth.currentUser?.uid
                ?: return@withLock 0

            val today = LocalDate.now(MANILA_ZONE)
            val thisMonth = YearMonth.from(today)

            val existing = _bills.value
                .map { it.month }
                .toSet()

            val added = (1..count)
                .map { thisMonth.minusMonths(it.toLong()) }
                .filter { it !in existing }
                .mapIndexed { index, month ->

                    val estimate = estimateBill(
                        SampleData.appliances,
                        rateProvider(),
                        emptyList(),
                        month.atDay(1)
                    )

                    val paid = if (index == 0 || index == 2) {
                        null
                    } else {
                        month.atEndOfMonth().plusDays(5)
                    }

                    estimate.toRecord(
                        month,
                        paid,
                        System.currentTimeMillis()
                    )
                }

            if (added.isEmpty()) return@withLock 0

            try {

                for (bill in added) {
                    billsCollection(uid)
                        .document(bill.id)
                        .set(billToMap(bill))
                        .await()
                }

                _bills.value = (_bills.value + added)
                    .distinctBy { it.month }
                    .sortedByDescending { it.month }

                added.size

            } catch (e: Exception) {
                0
            }
        }

    // ---------------------------------------------------------
    // REFRESH
    // ---------------------------------------------------------

    suspend fun refresh() {
        syncCurrentBill()
        recalculateTenantShares()
        recalculateRoomBillHistory()
    }

    private suspend fun syncCurrentBill() {
        mutex.withLock {
            syncLocked()
        }
    }

    // ---------------------------------------------------------
    // PERSONAL APPLIANCE BILL ESTIMATION
    // ---------------------------------------------------------

    private suspend fun syncLocked() {

        // Prevent estimates from being saved before room appliances load.
        if (!applianceRepository.isReady.value) return

        val uid = auth.currentUser?.uid ?: return

        val today = LocalDate.now(MANILA_ZONE)
        val month = YearMonth.from(today)

        val existing = _bills.value.firstOrNull {
            it.month == month
        }

        if (existing != null && !existing.isLive(today)) {
            return
        }

        val appliances: List<Appliance> =
            applianceRepository.appliances.value

        if (existing == null && appliances.isEmpty()) {
            return
        }

        val estimate = estimateBill(
            appliances,
            rateProvider(),
            _otherCharges.value,
            today
        )

        val updated = estimate.toRecord(
            month,
            null,
            existing?.updatedAtMillis ?: System.currentTimeMillis()
        )

        if (existing != null && existing.sameContentAs(updated)) {
            return
        }

        saveBill(
            updated.copy(
                updatedAtMillis = System.currentTimeMillis()
            ),
            uid
        )
    }

    private fun BillRecord.sameContentAs(other: BillRecord) =
        copy(updatedAtMillis = 0L) ==
                other.copy(updatedAtMillis = 0L)

    // ---------------------------------------------------------
    // SAVE PERSONAL BILL
    // ---------------------------------------------------------

    private suspend fun saveBill(
        bill: BillRecord,
        uid: String? = auth.currentUser?.uid
    ): Boolean {

        if (uid == null) return false

        return try {

            billsCollection(uid)
                .document(bill.id)
                .set(billToMap(bill))
                .await()

            _bills.value = (
                    _bills.value.filterNot {
                        it.month == bill.month
                    } + bill
                    ).sortedByDescending { it.month }

            true

        } catch (e: Exception) {
            false
        }
    }

    // ---------------------------------------------------------
    // PERSONAL BILL FIRESTORE CONVERSION
    // ---------------------------------------------------------

    private fun billToMap(
        bill: BillRecord
    ): Map<String, Any?> =
        mapOf(
            "month" to bill.month.toString(),
            "kwh" to bill.kwh,
            "ratePerKwh" to bill.ratePerKwh,
            "paidDate" to bill.paidDate?.toString(),
            "updatedAtMillis" to bill.updatedAtMillis,
            "items" to bill.items.map {
                mapOf(
                    "name" to it.name,
                    "category" to it.category,
                    "kwh" to it.kwh,
                    "cost" to it.cost
                )
            },
            "otherCharges" to chargesToFirestore(
                bill.otherCharges
            )
        )

    private fun documentToBill(
        data: Map<String, Any?>?
    ): BillRecord? {

        if (data == null) return null

        val month = data["month"] as? String ?: return null

        val items = (data["items"] as? List<*>)
            .orEmpty()
            .mapNotNull { item ->

                val map = item as? Map<*, *>
                    ?: return@mapNotNull null

                try {
                    BillLineItem(
                        name = map["name"] as String,
                        category = map["category"] as String,
                        kwh = (map["kwh"] as Number).toDouble(),
                        cost = (map["cost"] as Number).toDouble()
                    )
                } catch (e: Exception) {
                    null
                }
            }

        return try {

            BillRecord(
                month = YearMonth.parse(month),
                kwh = (data["kwh"] as Number).toDouble(),
                ratePerKwh = (data["ratePerKwh"] as Number).toDouble(),
                items = items,
                otherCharges = readFirestoreCharges(
                    data["otherCharges"]
                ),
                paidDate = (data["paidDate"] as? String)?.let {
                    LocalDate.parse(it)
                },
                updatedAtMillis =
                    (data["updatedAtMillis"] as? Number)?.toLong()
                        ?: 0L
            )

        } catch (e: Exception) {
            null
        }
    }

    // ---------------------------------------------------------
    // OTHER CHARGES FIRESTORE CONVERSION
    // ---------------------------------------------------------

    private fun chargesToFirestore(
        charges: List<OtherCharge>
    ): List<Map<String, Any>> =
        charges.map {
            mapOf(
                "label" to it.label,
                "amount" to it.amount
            )
        }

    private fun readFirestoreCharges(
        value: Any?
    ): List<OtherCharge> {

        val list = value as? List<*> ?: return emptyList()

        return list.mapNotNull { item ->

            val map = item as? Map<*, *>
                ?: return@mapNotNull null

            try {
                OtherCharge(
                    label = map["label"] as String,
                    amount = (map["amount"] as Number).toDouble()
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    // ---------------------------------------------------------
    // LEGACY SHARED PREFERENCES
    // ---------------------------------------------------------

    private fun billToJson(b: BillRecord): JSONObject =
        JSONObject()
            .put("m", b.month.toString())
            .put("kwh", b.kwh)
            .put("rate", b.ratePerKwh)
            .put("paid", b.paidDate?.toString() ?: JSONObject.NULL)
            .put("t", b.updatedAtMillis)
            .put(
                "items",
                JSONArray().also { arr ->
                    b.items.forEach {
                        arr.put(
                            JSONObject()
                                .put("n", it.name)
                                .put("c", it.category)
                                .put("kwh", it.kwh)
                                .put("cost", it.cost)
                        )
                    }
                }
            )
            .put("other", chargesToJson(b.otherCharges))

    private fun chargesToJson(
        list: List<OtherCharge>
    ): JSONArray =
        JSONArray().also { arr ->
            list.forEach {
                arr.put(
                    JSONObject()
                        .put("l", it.label)
                        .put("a", it.amount)
                )
            }
        }

    private fun readArray(key: String): JSONArray =
        try {
            JSONArray(prefs.getString(key, "[]"))
        } catch (e: JSONException) {
            JSONArray()
        }

    private fun readChargesArray(
        array: JSONArray?
    ): List<OtherCharge> {

        if (array == null) return emptyList()

        return (0 until array.length()).mapNotNull { i ->

            try {
                val o = array.getJSONObject(i)

                OtherCharge(
                    o.getString("l"),
                    o.getDouble("a")
                )

            } catch (e: Exception) {
                null
            }
        }
    }

    private fun readOtherCharges(): List<OtherCharge> =
        readChargesArray(readArray(KEY_OTHER))

    private fun readBills(): List<BillRecord> {

        val array = readArray(KEY_BILLS)

        return (0 until array.length()).mapNotNull { i ->

            try {

                val o = array.getJSONObject(i)

                val items = o.getJSONArray("items").let { arr ->

                    (0 until arr.length()).map { j ->

                        val line = arr.getJSONObject(j)

                        BillLineItem(
                            line.getString("n"),
                            line.getString("c"),
                            line.getDouble("kwh"),
                            line.getDouble("cost")
                        )
                    }
                }

                BillRecord(
                    month = YearMonth.parse(o.getString("m")),
                    kwh = o.getDouble("kwh"),
                    ratePerKwh = o.getDouble("rate"),
                    items = items,
                    otherCharges = readChargesArray(
                        o.optJSONArray("other")
                    ),
                    paidDate = if (o.isNull("paid")) {
                        null
                    } else {
                        LocalDate.parse(o.getString("paid"))
                    },
                    updatedAtMillis = o.optLong("t", 0L)
                )

            } catch (e: Exception) {
                null
            }
        }.distinctBy { it.month }
    }

    private companion object {
        const val PREFS_NAME = "wattch_billing"
        const val KEY_BILLS = "bills"
        const val KEY_OTHER = "other_charges"
    }
}
