
package com.wattch.app.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.wattch.app.model.Appliance
import com.wattch.app.model.ApplianceInput
import com.wattch.app.model.ApplianceOwnership
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.random.Random
import org.json.JSONArray

class ApplianceRepository(context: Context) {

    private val appContext = context.applicationContext

    private val prefs = appContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO
    )

    private val _appliances =
        MutableStateFlow<List<Appliance>>(emptyList())

    val appliances: StateFlow<List<Appliance>> =
        _appliances.asStateFlow()

    private val _isReady = MutableStateFlow(false)

    val isReady: StateFlow<Boolean> =
        _isReady.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)

    val errorMessage: StateFlow<String?> =
        _errorMessage.asStateFlow()

    private var currentUid: String? = null

    private var roomListener: ListenerRegistration? = null
    private var profileListener: ListenerRegistration? = null

    private var roomReady = false

    private var currentHouseholdId: String? = null
    private var currentRoom: String? = null

    private data class RoomProfile(
        val householdId: String,
        val room: String
    )

    init {
        auth.addAuthStateListener { firebaseAuth ->

            val uid = firebaseAuth.currentUser?.uid

            if (uid != currentUid) {
                currentUid = uid

                roomListener?.remove()
                profileListener?.remove()

                roomListener = null
                profileListener = null

                roomReady = false

                currentHouseholdId = null
                currentRoom = null

                _appliances.value = emptyList()
                _isReady.value = false

                clearError()

                if (uid != null) {
                    listenToAppliances(uid)
                } else {
                    _isReady.value = true
                }
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    // GET APPLIANCE USING COMPOSITE KEY

    fun get(key: String): Appliance? {
        return _appliances.value.firstOrNull {
            it.key == key
        }
    }

    // CHECK WHETHER THE CURRENT USER CAN MANAGE AN APPLIANCE

    fun canManage(appliance: Appliance): Boolean {
        val uid = auth.currentUser?.uid ?: return false

        return when (appliance.ownership) {
            ApplianceOwnership.PERSONAL ->
                appliance.tenantId == uid

            ApplianceOwnership.SHARED ->
                true
        }
    }

    // GENERATE UNIQUE OFFLINE ID

    private fun generateOfflineId(): Int {
        var id: Int

        do {
            id = Random.nextInt(Int.MIN_VALUE, 0)
        } while (_appliances.value.any { it.id == id })

        return id
    }

    // ADD APPLIANCE

    suspend fun add(input: ApplianceInput): Appliance {
        val uid = requireUser()
        val profile = getCurrentRoomProfile(uid)

        val appliance = input.toAppliance(
            id = generateOfflineId(),
            uid = uid,
            profile = profile
        )

        try {
            roomCollection(
                profile.householdId,
                profile.room
            )
                .document(documentId(appliance))
                .set(appliance.toMap())
                .await()

            clearError()
            return appliance

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _errorMessage.value = exceptionToMessage(e)
            throw e
        }
    }

    // UPDATE APPLIANCE USING COMPOSITE KEY

    suspend fun update(
        key: String,
        input: ApplianceInput
    ): Boolean {
        val uid = requireUser()

        val existing = get(key) ?: return false

        if (!canManage(existing)) {
            throw IllegalStateException(
                "You don't have permission to edit this appliance."
            )
        }

        // Ownership cannot be changed while editing.
        if (existing.ownership != input.ownership) {
            throw IllegalArgumentException(
                "Appliance ownership cannot be changed while editing."
            )
        }

        val profile = getCurrentRoomProfile(uid)

        val updatedAppliance = input.toAppliance(
            id = existing.id,
            uid = uid,
            profile = profile
        )

        try {
            roomCollection(
                profile.householdId,
                profile.room
            )
                .document(documentId(updatedAppliance))
                .set(updatedAppliance.toMap(), SetOptions.merge())
                .await()

            clearError()
            return true

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _errorMessage.value = exceptionToMessage(e)
            throw e
        }
    }

    // DELETE APPLIANCE USING COMPOSITE KEY

    suspend fun delete(key: String): Appliance? {
        val uid = requireUser()

        val appliance = get(key) ?: return null

        if (!canManage(appliance)) {
            throw IllegalStateException(
                "You don't have permission to delete this appliance."
            )
        }

        val profile = getCurrentRoomProfile(uid)

        try {
            roomCollection(
                profile.householdId,
                profile.room
            )
                .document(documentId(appliance))
                .delete()
                .await()

            clearError()
            return appliance

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _errorMessage.value = exceptionToMessage(e)
            throw e
        }
    }

    // RESTORE APPLIANCE

    suspend fun restore(appliance: Appliance) {
        val uid = requireUser()
        val profile = getCurrentRoomProfile(uid)

        if (
            appliance.ownership == ApplianceOwnership.PERSONAL &&
            appliance.tenantId != uid
        ) {
            throw IllegalStateException(
                "You can only restore your own personal appliances."
            )
        }

        val restoredAppliance = when (appliance.ownership) {

            ApplianceOwnership.SHARED -> appliance.copy(
                roomId = profile.room,
                tenantId = null
            )

            ApplianceOwnership.PERSONAL -> appliance.copy(
                roomId = profile.room,
                tenantId = uid
            )
        }

        try {
            roomCollection(
                profile.householdId,
                profile.room
            )
                .document(documentId(restoredAppliance))
                .set(restoredAppliance.toMap())
                .await()

            clearError()

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _errorMessage.value = exceptionToMessage(e)
            throw e
        }
    }

    // PROFILE

    private suspend fun getCurrentRoomProfile(
        uid: String
    ): RoomProfile {

        if (auth.currentUser?.uid != uid) {
            throw IllegalStateException(
                "Your session has changed. Please try again."
            )
        }

        val snapshot = firestore.collection("users")
            .document(uid)
            .get()
            .await()

        val householdId = snapshot.getString("householdId")
        val room = snapshot.getString("room")
        val active = snapshot.getBoolean("active")

        require(active != false) {
            "Your account is not currently active in a room."
        }

        require(!householdId.isNullOrBlank()) {
            "Your account does not have a valid household assignment."
        }

        require(!room.isNullOrBlank()) {
            "Your account does not have a valid room assignment."
        }

        return RoomProfile(
            householdId = householdId,
            room = room
        )
    }

    // FIRESTORE COLLECTIONS

    private fun legacyPersonalCollection(uid: String) =
        firestore.collection("users")
            .document(uid)
            .collection("appliances")

    private fun roomCollection(
        householdId: String,
        room: String
    ) = firestore.collection("households")
        .document(householdId)
        .collection("rooms")
        .document(room)
        .collection("appliances")

    // SHARED DOCUMENT IDs REMAIN NUMERIC FOR COMPATIBILITY.
    // PERSONAL DOCUMENT IDs INCLUDE THE OWNER UID.

    private fun documentId(appliance: Appliance): String {
        return when (appliance.ownership) {
            ApplianceOwnership.SHARED ->
                appliance.id.toString()

            ApplianceOwnership.PERSONAL ->
                "PERSONAL_${appliance.tenantId}_${appliance.id}"
        }
    }

    private fun requireUser(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException(
                "You must be logged in to manage appliances."
            )
    }

    // LIVE FIRESTORE LISTENERS

    private fun listenToAppliances(uid: String) {
        if (auth.currentUser?.uid != uid) return

        profileListener = firestore.collection("users")
            .document(uid)
            .addSnapshotListener { snapshot, error ->

                if (auth.currentUser?.uid != uid) {
                    return@addSnapshotListener
                }

                // A failed profile read must NOT mark the repository ready.
                if (error != null) {
                    roomListener?.remove()
                    roomListener = null

                    currentHouseholdId = null
                    currentRoom = null

                    _appliances.value = emptyList()
                    roomReady = false
                    updateReadyState()

                    _errorMessage.value = exceptionToMessage(error)
                    return@addSnapshotListener
                }

                if (snapshot == null || !snapshot.exists()) {
                    roomListener?.remove()
                    roomListener = null

                    currentHouseholdId = null
                    currentRoom = null

                    _appliances.value = emptyList()
                    roomReady = true
                    updateReadyState()

                    return@addSnapshotListener
                }

                val householdId = snapshot.getString("householdId")
                val room = snapshot.getString("room")
                val active = snapshot.getBoolean("active")

                if (
                    active == false ||
                    householdId.isNullOrBlank() ||
                    room.isNullOrBlank()
                ) {
                    roomListener?.remove()
                    roomListener = null

                    currentHouseholdId = null
                    currentRoom = null

                    _appliances.value = emptyList()
                    roomReady = true
                    updateReadyState()

                    return@addSnapshotListener
                }

                val assignmentChanged =
                    householdId != currentHouseholdId ||
                            room != currentRoom

                if (assignmentChanged) {
                    roomListener?.remove()
                    roomListener = null

                    currentHouseholdId = householdId
                    currentRoom = room

                    _appliances.value = emptyList()
                    roomReady = false
                    _isReady.value = false

                    listenToRoomAppliances(
                        uid = uid,
                        householdId = householdId,
                        room = room
                    )

                    val profile = RoomProfile(
                        householdId = householdId,
                        room = room
                    )

                    scope.launch {
                        migrateLegacyAppliances(uid, profile)
                    }
                }
            }
    }

    private fun listenToRoomAppliances(
        uid: String,
        householdId: String,
        room: String
    ) {
        if (auth.currentUser?.uid != uid) return

        roomListener = roomCollection(
            householdId,
            room
        ).addSnapshotListener { snapshot, error ->

            if (auth.currentUser?.uid != uid) {
                return@addSnapshotListener
            }

            if (
                currentHouseholdId != householdId ||
                currentRoom != room
            ) {
                return@addSnapshotListener
            }

            // A failed appliance read must NOT mark the repository ready.
            if (error != null) {
                _appliances.value = emptyList()

                roomReady = false
                updateReadyState()

                _errorMessage.value = exceptionToMessage(error)
                return@addSnapshotListener
            }

            if (snapshot != null) {
                _appliances.value = snapshot.documents
                    .mapNotNull { it.toAppliance() }
                    .distinctBy { it.key }
                    .sortedBy { it.id }

                roomReady = true
                updateReadyState()
            }
        }
    }

    private fun updateReadyState() {
        _isReady.value = roomReady
    }

    // LEGACY MIGRATION
    //
    // Copies old personal Firestore appliances into the room collection.
    // The old document is deleted only after the new copy is saved.

    private suspend fun migrateLegacyAppliances(
        uid: String,
        profile: RoomProfile
    ) {
        if (auth.currentUser?.uid != uid) return

        try {
            migrateOldCloudAppliances(uid, profile)
            migrateLocalAppliances(uid, profile)

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                _errorMessage.value = exceptionToMessage(e)
            }
        }
    }

    private suspend fun migrateOldCloudAppliances(
        uid: String,
        profile: RoomProfile
    ) {
        val marker = "cloud_migration_done_$uid"

        if (prefs.getBoolean(marker, false)) return
        if (auth.currentUser?.uid != uid) return

        val oldCollection = legacyPersonalCollection(uid)
        val oldItems = oldCollection.get().await()

        for (document in oldItems.documents) {
            if (auth.currentUser?.uid != uid) return

            val oldAppliance = document.toAppliance() ?: continue

            val migrated = oldAppliance.copy(
                ownership = ApplianceOwnership.PERSONAL,
                roomId = profile.room,
                tenantId = uid
            )

            val newRef = roomCollection(
                profile.householdId,
                profile.room
            ).document(documentId(migrated))

            // Do not overwrite an appliance already in the room.
            val existingTarget = newRef.get().await()

            if (!existingTarget.exists()) {
                newRef.set(migrated.toMap()).await()
            }

            // Delete the old record only after the destination exists.
            val confirmedTarget = newRef.get().await()

            if (confirmedTarget.exists()) {
                document.reference.delete().await()
            }
        }

        prefs.edit()
            .putBoolean(marker, true)
            .apply()
    }

    // MIGRATE OLD SHARED PREFERENCES DATA

    private suspend fun migrateLocalAppliances(
        uid: String,
        profile: RoomProfile
    ) {
        val marker = "local_migration_done_$uid"

        if (prefs.getBoolean(marker, false)) return
        if (auth.currentUser?.uid != uid) return

        val legacyItems = loadLegacyAppliances()

        val collection = roomCollection(
            profile.householdId,
            profile.room
        )

        for (oldAppliance in legacyItems) {
            if (auth.currentUser?.uid != uid) return

            val migrated = oldAppliance.copy(
                ownership = ApplianceOwnership.PERSONAL,
                roomId = profile.room,
                tenantId = uid
            )

            val ref = collection.document(documentId(migrated))

            // Avoid overwriting any existing room appliance.
            if (!ref.get().await().exists()) {
                ref.set(migrated.toMap()).await()
            }
        }

        if (legacyItems.isNotEmpty()) {
            val counterRef = firestore.collection("users")
                .document(uid)
                .collection("metadata")
                .document("applianceCounter")

            counterRef.set(
                mapOf(
                    "nextId" to (
                            legacyItems.maxOfOrNull { it.id } ?: 0
                            ) + 1
                ),
                SetOptions.merge()
            ).await()
        }

        prefs.edit()
            .putBoolean(marker, true)
            .apply()
    }

    private fun loadLegacyAppliances(): List<Appliance> = try {
        val array = JSONArray(
            prefs.getString(KEY_ITEMS, "[]")
        )

        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)

            Appliance(
                id = item.getInt("id"),
                name = item.getString("name"),
                category = item.getString("category"),
                wattage = item.getInt("watts"),
                quantity = item.getInt("qty"),
                hoursPerDay = item.getDouble("hours"),
                daysPerMonth = item.getInt("days"),
                description = item.optString("desc", ""),
                ownership = ApplianceOwnership.PERSONAL
            )
        }

    } catch (e: Exception) {
        emptyList()
    }

    // MODEL CONVERSION

    private fun ApplianceInput.toAppliance(
        id: Int,
        uid: String,
        profile: RoomProfile
    ) = Appliance(
        id = id,
        name = name,
        category = category,
        wattage = wattage,
        quantity = quantity,
        hoursPerDay = hoursPerDay,
        daysPerMonth = daysPerMonth,
        description = description,
        ownership = ownership,

        // Both ownership types belong to the same room collection.
        roomId = profile.room,

        tenantId = if (ownership == ApplianceOwnership.PERSONAL) {
            uid
        } else {
            null
        }
    )

    private fun Appliance.toMap(): Map<String, Any?> =
        mapOf(
            "id" to id,
            "name" to name,
            "category" to category,
            "wattage" to wattage,
            "quantity" to quantity,
            "hoursPerDay" to hoursPerDay,
            "daysPerMonth" to daysPerMonth,
            "description" to description,
            "ownership" to ownership.name,
            "roomId" to roomId,
            "tenantId" to tenantId,
            "updatedAtMillis" to System.currentTimeMillis()
        )

    private fun DocumentSnapshot.toAppliance(): Appliance? {
        return try {
            Appliance(
                id = getLong("id")?.toInt()
                    ?: id.toIntOrNull()
                    ?: return null,

                name = getString("name") ?: return null,
                category = getString("category") ?: return null,
                wattage = getLong("wattage")?.toInt() ?: 0,
                quantity = getLong("quantity")?.toInt() ?: 1,
                hoursPerDay = getDouble("hoursPerDay") ?: 0.0,
                daysPerMonth = getLong("daysPerMonth")?.toInt() ?: 30,
                description = getString("description").orEmpty(),

                ownership = getString("ownership")
                    ?.let {
                        runCatching {
                            ApplianceOwnership.valueOf(it)
                        }.getOrNull()
                    }
                    ?: ApplianceOwnership.PERSONAL,

                roomId = getString("roomId"),
                tenantId = getString("tenantId")
            )

        } catch (e: Exception) {
            null
        }
    }

    // ERROR HANDLING

    private fun exceptionToMessage(exception: Exception): String {
        return when (
            (exception as? FirebaseFirestoreException)?.code
        ) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "You don't have permission to save or view this data."

            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Your session has expired. Please log in again."

            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Firebase is currently unavailable. Please check your connection."

            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "The request took too long. Please try again."

            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "Too many requests. Please try again later."

            else ->
                exception.localizedMessage
                    ?: "Unable to sync your changes. Please try again."
        }
    }

    private companion object {
        const val PREFS_NAME = "wattch_appliances"
        const val KEY_ITEMS = "items"
    }
}
