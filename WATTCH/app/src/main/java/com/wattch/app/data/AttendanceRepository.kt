
package com.wattch.app.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.wattch.app.model.AttendanceRecord
import com.wattch.app.util.toTimeText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import java.util.UUID

sealed interface AttendanceResult {
    data class Success(val message: String) : AttendanceResult
    data class Error(val message: String) : AttendanceResult
}

/**
 * Stores personal attendance and publishes a room-level copy
 * for attendance-based billing.
 *
 * Personal records:
 * users/{uid}/attendance/{recordId}
 *
 * Room records:
 * households/{householdId}/rooms/{roomId}/attendance/{recordId}
 */
class AttendanceRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _records =
        MutableStateFlow<List<AttendanceRecord>>(emptyList())

    val records: StateFlow<List<AttendanceRecord>> = _records.asStateFlow()

    private var currentUid: String? = null
    private var hasReceivedAuthState = false
    private var listener: ListenerRegistration? = null

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid

            if (!hasReceivedAuthState || uid != currentUid) {
                hasReceivedAuthState = true
                currentUid = uid

                listener?.remove()
                listener = null
                _records.value = emptyList()

                if (uid != null) {
                    scope.launch {
                        migrateLegacyAttendance(uid)
                        syncExistingAttendanceToRoom(uid)
                        listenToAttendance(uid)
                    }
                }
            }
        }
    }

    /**
     * Starts a new dormitory stay.
     */
    suspend fun checkIn(
        nowMillis: Long = System.currentTimeMillis()
    ): AttendanceResult {
        val uid = requireUser()

        return try {
            val collection = attendanceCollection(uid)
            val stateRef = attendanceStateDocument(uid)
            val roomTarget = getRoomAttendanceTarget(uid)

            val existingDocuments = collection.get().await()

            val existingOpenRefs = existingDocuments.documents
                .filter { document ->
                    document.id != STATE_DOCUMENT &&
                            document.getLong(KEY_IN) != null &&
                            document.getLong(KEY_OUT) == null
                }
                .map { it.reference }

            val newStayId = "stay_${UUID.randomUUID()}"
            val newStayRef = collection.document(newStayId)
            val roomStayRef = roomTarget.collection.document(newStayId)

            firestore.runTransaction { transaction ->

                val stateSnapshot = transaction.get(stateRef)
                val activeId = stateSnapshot.getString(KEY_ACTIVE_ID)

                val refsToCheck = mutableListOf<DocumentReference>()

                if (!activeId.isNullOrBlank()) {
                    refsToCheck.add(collection.document(activeId))
                }

                existingOpenRefs.forEach { ref ->
                    if (refsToCheck.none { it.id == ref.id }) {
                        refsToCheck.add(ref)
                    }
                }

                val openRecords = refsToCheck.mapNotNull { ref ->
                    val snapshot = transaction.get(ref)

                    val checkIn = snapshot.getLong(KEY_IN)
                        ?: return@mapNotNull null

                    if (snapshot.getLong(KEY_OUT) == null) {
                        ref to checkIn
                    } else {
                        null
                    }
                }

                val activeRecord = openRecords.maxByOrNull {
                    it.second
                }

                if (activeRecord != null) {

                    if (activeId != activeRecord.first.id) {
                        transaction.set(
                            stateRef,
                            mapOf(
                                KEY_ACTIVE_ID to activeRecord.first.id
                            )
                        )
                    }

                    AttendanceResult.Error(
                        "You're already checked in. Check out when you leave the dorm."
                    )

                } else {

                    val attendanceData = mapOf(
                        KEY_IN to nowMillis,
                        KEY_OUT to null,
                        KEY_HOUSEHOLD_ID to roomTarget.householdId,
                        KEY_ROOM_ID to roomTarget.roomId
                    )

                    val roomAttendanceData = mapOf(
                        KEY_UID to uid,
                        KEY_TENANT_NAME to roomTarget.tenantName,
                        KEY_IN to nowMillis,
                        KEY_OUT to null,
                        KEY_HOUSEHOLD_ID to roomTarget.householdId,
                        KEY_ROOM_ID to roomTarget.roomId
                    )

                    transaction.set(newStayRef, attendanceData)

                    transaction.set(
                        roomStayRef,
                        roomAttendanceData
                    )

                    transaction.set(
                        stateRef,
                        mapOf(
                            KEY_ACTIVE_ID to newStayId
                        )
                    )

                    AttendanceResult.Success(
                        "Checked in at ${nowMillis.toTimeText()}. Have a great stay!"
                    )
                }
            }.await()

        } catch (e: Exception) {
            AttendanceResult.Error(
                e.localizedMessage
                    ?: "Unable to check in. Please try again."
            )
        }
    }

    /**
     * Ends the currently active dormitory stay.
     */
    suspend fun checkOut(
        nowMillis: Long = System.currentTimeMillis()
    ): AttendanceResult {
        val uid = requireUser()

        return try {
            val collection = attendanceCollection(uid)
            val stateRef = attendanceStateDocument(uid)
            val currentRoomTarget = getRoomAttendanceTarget(uid)

            val existingDocuments = collection.get().await()

            val existingOpenRefs = existingDocuments.documents
                .filter { document ->
                    document.id != STATE_DOCUMENT &&
                            document.getLong(KEY_IN) != null &&
                            document.getLong(KEY_OUT) == null
                }
                .map { it.reference }

            firestore.runTransaction { transaction ->

                val stateSnapshot = transaction.get(stateRef)
                val activeId = stateSnapshot.getString(KEY_ACTIVE_ID)

                val refsToCheck = mutableListOf<DocumentReference>()

                if (!activeId.isNullOrBlank()) {
                    refsToCheck.add(collection.document(activeId))
                }

                existingOpenRefs.forEach { ref ->
                    if (refsToCheck.none { it.id == ref.id }) {
                        refsToCheck.add(ref)
                    }
                }

                val openRecords = refsToCheck.mapNotNull { ref ->
                    val snapshot = transaction.get(ref)

                    val checkIn = snapshot.getLong(KEY_IN)
                        ?: return@mapNotNull null

                    if (snapshot.getLong(KEY_OUT) == null) {
                        Triple(ref, snapshot, checkIn)
                    } else {
                        null
                    }
                }

                val activeRecord = openRecords.maxByOrNull {
                    it.third
                }

                if (activeRecord == null) {

                    AttendanceResult.Error(
                        "You don't have an active check-in. Check in first."
                    )

                } else {

                    val activeRef = activeRecord.first
                    val activeSnapshot = activeRecord.second
                    val checkInMillis = activeRecord.third

                    // Use the room saved at check-in.
                    // Fall back to the current room for older records.
                    val householdId =
                        activeSnapshot.getString(KEY_HOUSEHOLD_ID)
                            ?: currentRoomTarget.householdId

                    val roomId =
                        activeSnapshot.getString(KEY_ROOM_ID)
                            ?: currentRoomTarget.roomId

                    val tenantName = currentRoomTarget.tenantName

                    val roomStayRef = firestore
                        .collection("households")
                        .document(householdId)
                        .collection("rooms")
                        .document(roomId)
                        .collection("attendance")
                        .document(activeRef.id)

                    // Close the personal attendance record.
                    transaction.update(
                        activeRef,
                        mapOf(
                            KEY_OUT to nowMillis,
                            KEY_HOUSEHOLD_ID to householdId,
                            KEY_ROOM_ID to roomId
                        )
                    )

                    // Publish the checkout to the original room.
                    transaction.set(
                        roomStayRef,
                        mapOf(
                            KEY_UID to uid,
                            KEY_TENANT_NAME to tenantName,
                            KEY_IN to checkInMillis,
                            KEY_OUT to nowMillis,
                            KEY_HOUSEHOLD_ID to householdId,
                            KEY_ROOM_ID to roomId
                        )
                    )

                    transaction.set(
                        stateRef,
                        mapOf(
                            KEY_ACTIVE_ID to null
                        )
                    )

                    AttendanceResult.Success(
                        "Checked out at ${nowMillis.toTimeText()}. Take care!"
                    )
                }
            }.await()

        } catch (e: Exception) {
            AttendanceResult.Error(
                e.localizedMessage
                    ?: "Unable to check out. Please try again."
            )
        }
    }

    /**
     * Gets the user's current room information.
     */
    private suspend fun getRoomAttendanceTarget(
        uid: String
    ): RoomAttendanceTarget {

        val userSnapshot = firestore
            .collection("users")
            .document(uid)
            .get()
            .await()

        val householdId = userSnapshot.getString("householdId")
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(
                "Your household information is missing."
            )

        val roomId = userSnapshot.getString("room")
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(
                "Your room information is missing."
            )

        val tenantName = userSnapshot.getString("fullName")
            ?.takeIf { it.isNotBlank() }
            ?: "Unknown Tenant"

        val roomCollection = firestore
            .collection("households")
            .document(householdId)
            .collection("rooms")
            .document(roomId)
            .collection("attendance")

        return RoomAttendanceTarget(
            collection = roomCollection,
            tenantName = tenantName,
            householdId = householdId,
            roomId = roomId
        )
    }

    private data class RoomAttendanceTarget(
        val collection: CollectionReference,
        val tenantName: String,
        val householdId: String,
        val roomId: String
    )

    private fun attendanceCollection(uid: String) =
        firestore.collection("users")
            .document(uid)
            .collection("attendance")

    private fun attendanceStateDocument(uid: String) =
        attendanceCollection(uid).document(STATE_DOCUMENT)

    private fun requireUser(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException(
                "You must be logged in to manage attendance."
            )

    /**
     * Listens for the signed-in user's personal attendance changes.
     */
    private fun listenToAttendance(uid: String) {
        if (auth.currentUser?.uid != uid) return

        listener = attendanceCollection(uid)
            .addSnapshotListener { snapshot, error ->

                if (error != null) return@addSnapshotListener

                if (
                    snapshot != null &&
                    auth.currentUser?.uid == uid
                ) {
                    _records.value = snapshot.documents
                        .mapNotNull { document ->

                            if (document.id == STATE_DOCUMENT) {
                                return@mapNotNull null
                            }

                            val checkIn = document.getLong(KEY_IN)
                                ?: return@mapNotNull null

                            AttendanceRecord(
                                checkInMillis = checkIn,
                                checkOutMillis = document.getLong(KEY_OUT),
                                householdId = document.getString(
                                    KEY_HOUSEHOLD_ID
                                ),
                                roomId = document.getString(
                                    KEY_ROOM_ID
                                )
                            )
                        }
                        .sortedBy { it.checkInMillis }
                }
            }
    }

    /**
     * Copies existing personal attendance records to the room.
     * Also adds room information to older personal records.
     */
    private suspend fun syncExistingAttendanceToRoom(uid: String) {
        if (auth.currentUser?.uid != uid) return

        try {
            val roomTarget = getRoomAttendanceTarget(uid)

            val documents = attendanceCollection(uid)
                .get()
                .await()
                .documents
                .filter { it.id != STATE_DOCUMENT }

            documents.chunked(400).forEach { chunk ->

                if (auth.currentUser?.uid != uid) return

                val batch = firestore.batch()

                chunk.forEach { document ->

                    val checkIn = document.getLong(KEY_IN)
                        ?: return@forEach

                    val householdId =
                        document.getString(KEY_HOUSEHOLD_ID)
                            ?: roomTarget.householdId

                    val roomId =
                        document.getString(KEY_ROOM_ID)
                            ?: roomTarget.roomId

                    val roomCollection = firestore
                        .collection("households")
                        .document(householdId)
                        .collection("rooms")
                        .document(roomId)
                        .collection("attendance")

                    val roomData = mapOf(
                        KEY_UID to uid,
                        KEY_TENANT_NAME to roomTarget.tenantName,
                        KEY_IN to checkIn,
                        KEY_OUT to document.getLong(KEY_OUT),
                        KEY_HOUSEHOLD_ID to householdId,
                        KEY_ROOM_ID to roomId
                    )

                    // Add missing room information to the personal record.
                    batch.set(
                        document.reference,
                        mapOf(
                            KEY_HOUSEHOLD_ID to householdId,
                            KEY_ROOM_ID to roomId
                        ),
                        com.google.firebase.firestore.SetOptions.merge()
                    )

                    // Synchronize the room-level record.
                    batch.set(
                        roomCollection.document(document.id),
                        roomData
                    )
                }

                batch.commit().await()
            }

        } catch (e: Exception) {
            // Keep personal attendance working even if room
            // synchronization needs to be retried later.
        }
    }

    /**
     * Migrates old SharedPreferences attendance records
     * once per Firebase user.
     */
    private suspend fun migrateLegacyAttendance(uid: String) {
        val migrationKey = "$MIGRATION_DONE_PREFIX$uid"

        if (prefs.getBoolean(migrationKey, false)) return
        if (auth.currentUser?.uid != uid) return

        try {
            val legacyRecords = loadLegacyAttendance()
            val collection = attendanceCollection(uid)

            val cloudRecords = collection.get().await()

            if (cloudRecords.isEmpty && legacyRecords.isNotEmpty()) {

                val roomTarget = getRoomAttendanceTarget(uid)
                val batch = firestore.batch()

                legacyRecords.forEach { record ->

                    val dateKey = java.time.Instant
                        .ofEpochMilli(record.checkInMillis)
                        .atZone(java.time.ZoneId.systemDefault())
                        .toLocalDate()
                        .toString()

                    val ref = collection.document(dateKey)

                    val data = mutableMapOf<String, Any>(
                        KEY_IN to record.checkInMillis,
                        KEY_HOUSEHOLD_ID to roomTarget.householdId,
                        KEY_ROOM_ID to roomTarget.roomId
                    )

                    record.checkOutMillis?.let {
                        data[KEY_OUT] = it
                    }

                    batch.set(ref, data)
                }

                batch.commit().await()
            }

            prefs.edit()
                .putBoolean(migrationKey, true)
                .apply()

        } catch (e: Exception) {
            // Keep migration pending so it can retry on next login.
        }
    }

    /**
     * Reads attendance records from previous local storage.
     */
    private fun loadLegacyAttendance(): List<AttendanceRecord> =
        try {
            val array = JSONArray(
                prefs.getString(PREF_KEY, "[]")
            )

            (0 until array.length()).mapNotNull { index ->
                val obj = array.getJSONObject(index)

                AttendanceRecord(
                    checkInMillis = obj.getLong(KEY_IN),
                    checkOutMillis = if (obj.has(KEY_OUT)) {
                        obj.getLong(KEY_OUT)
                    } else {
                        null
                    }
                )
            }

        } catch (e: Exception) {
            emptyList()
        }

    private companion object {
        const val PREFS_NAME = "wattch_attendance"
        const val PREF_KEY = "records"

        const val KEY_IN = "checkInMillis"
        const val KEY_OUT = "checkOutMillis"

        const val KEY_UID = "uid"
        const val KEY_TENANT_NAME = "tenantName"

        const val KEY_HOUSEHOLD_ID = "householdId"
        const val KEY_ROOM_ID = "roomId"

        const val STATE_DOCUMENT = "_attendance_state"
        const val KEY_ACTIVE_ID = "activeRecordId"

        const val MIGRATION_DONE_PREFIX =
            "firestore_attendance_migration_"
    }
}
