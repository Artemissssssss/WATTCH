
package com.wattch.app.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.wattch.app.model.Appliance
import com.wattch.app.model.DailyConsumptionRecord
import com.wattch.app.model.MonthlyConsumptionRecord
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray

sealed interface ConsumptionHistoryState {
    data object Loading : ConsumptionHistoryState

    data class Ready(
        val daily: List<DailyConsumptionRecord>,
        val monthly: List<MonthlyConsumptionRecord>
    ) : ConsumptionHistoryState

    data class Failed(val message: String) : ConsumptionHistoryState
}

class ConsumptionRepository(
    context: Context,
    private val applianceRepository: ApplianceRepository,
    private val rateProvider: () -> Double = { SampleData.ratePerKwh }
) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _state =
        MutableStateFlow<ConsumptionHistoryState>(
            ConsumptionHistoryState.Loading
        )

    val state: StateFlow<ConsumptionHistoryState> = _state.asStateFlow()

    private var appScope: CoroutineScope? = null
    private var currentUid: String? = null
    private var listener: ListenerRegistration? = null
    private var started = false

    private val lock = Any()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        handleUserChange(firebaseAuth.currentUser?.uid)
    }

    fun start(scope: CoroutineScope) {
        if (started) return

        started = true
        appScope = scope

        auth.addAuthStateListener(authListener)

        scope.launch {
            applianceRepository.appliances.collect { appliances ->
                record(appliances)
            }
        }
    }

    private fun handleUserChange(uid: String?) {
        if (uid == currentUid) return

        currentUid = uid

        listener?.remove()
        listener = null

        if (uid == null) {
            _state.value = ConsumptionHistoryState.Ready(
                emptyList(),
                emptyList()
            )
            return
        }

        _state.value = ConsumptionHistoryState.Loading

        appScope?.launch {
            try {
                migrateLegacyData(uid)

                if (currentUid == uid) {
                    listenToConsumption(uid)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (currentUid == uid) {
                    _state.value = ConsumptionHistoryState.Failed(
                        "Couldn't synchronize your consumption history."
                    )
                }
            }
        }
    }

    private suspend fun migrateLegacyData(uid: String) {
        val migrationKey = "consumption_migration_$uid"

        if (prefs.getBoolean(migrationKey, false)) return

        val collection = db.collection("users")
            .document(uid)
            .collection("consumption")

        val existing = collection.get().await()

        // Do not overwrite existing cloud records.
        if (!existing.isEmpty) {
            prefs.edit()
                .putBoolean(migrationKey, true)
                .apply()
            return
        }

        val dailyRecords = readLegacyDaily()
        val monthlyRecords = readLegacyMonthly()

        val documents =
            mutableListOf<Pair<String, Map<String, Any>>>()

        dailyRecords.forEach { record ->
            documents.add(
                "daily_${record.date}" to mapOf(
                    "recordType" to "daily",
                    "date" to record.date.toString(),
                    "kwh" to record.kwh,
                    "ratePerKwh" to record.ratePerKwh,
                    "applianceCount" to record.applianceCount
                )
            )
        }

        monthlyRecords.forEach { record ->
            documents.add(
                "monthly_${record.month}" to mapOf(
                    "recordType" to "monthly",
                    "month" to record.month.toString(),
                    "kwh" to record.kwh,
                    "ratePerKwh" to record.ratePerKwh,
                    "applianceCount" to record.applianceCount,
                    "updatedAtMillis" to record.updatedAtMillis
                )
            )
        }

        documents.chunked(450).forEach { chunk ->
            val batch = db.batch()

            chunk.forEach { (id, data) ->
                batch.set(collection.document(id), data)
            }

            batch.commit().await()
        }

        prefs.edit()
            .putBoolean(migrationKey, true)
            .apply()
    }

    private fun readLegacyDaily(): List<DailyConsumptionRecord> {
        return try {
            val array = JSONArray(
                prefs.getString(KEY_DAILY, "[]")
            )

            (0 until array.length())
                .mapNotNull { index ->
                    try {
                        val obj = array.getJSONObject(index)

                        DailyConsumptionRecord(
                            date = LocalDate.parse(
                                obj.getString("d")
                            ),
                            kwh = obj.getDouble("kwh"),
                            ratePerKwh = obj.getDouble("rate"),
                            applianceCount = obj.optInt("n", 0)
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                .distinctBy { it.date }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun readLegacyMonthly(): List<MonthlyConsumptionRecord> {
        return try {
            val array = JSONArray(
                prefs.getString(KEY_MONTHLY, "[]")
            )

            (0 until array.length())
                .mapNotNull { index ->
                    try {
                        val obj = array.getJSONObject(index)

                        MonthlyConsumptionRecord(
                            month = YearMonth.parse(
                                obj.getString("m")
                            ),
                            kwh = obj.getDouble("kwh"),
                            ratePerKwh = obj.getDouble("rate"),
                            applianceCount = obj.optInt("n", 0),
                            updatedAtMillis = obj.optLong("t", 0L)
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                .distinctBy { it.month }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun listenToConsumption(uid: String) {
        listener?.remove()

        listener = db.collection("users")
            .document(uid)
            .collection("consumption")
            .addSnapshotListener { snapshot, error ->

                if (currentUid != uid) {
                    return@addSnapshotListener
                }

                if (error != null) {
                    _state.value = ConsumptionHistoryState.Failed(
                        "Couldn't load your saved consumption history."
                    )
                    return@addSnapshotListener
                }

                val daily = mutableListOf<DailyConsumptionRecord>()
                val monthly = mutableListOf<MonthlyConsumptionRecord>()

                snapshot?.documents?.forEach { document ->
                    try {
                        when (document.getString("recordType")) {

                            "daily" -> {
                                val date = document.getString("date")
                                    ?: return@forEach

                                daily.add(
                                    DailyConsumptionRecord(
                                        date = LocalDate.parse(date),
                                        kwh = document.getDouble("kwh") ?: 0.0,
                                        ratePerKwh = document.getDouble("ratePerKwh") ?: 0.0,
                                        applianceCount = document.getLong(
                                            "applianceCount"
                                        )?.toInt() ?: 0
                                    )
                                )
                            }

                            "monthly" -> {
                                val month = document.getString("month")
                                    ?: return@forEach

                                monthly.add(
                                    MonthlyConsumptionRecord(
                                        month = YearMonth.parse(month),
                                        kwh = document.getDouble("kwh") ?: 0.0,
                                        ratePerKwh = document.getDouble("ratePerKwh") ?: 0.0,
                                        applianceCount = document.getLong(
                                            "applianceCount"
                                        )?.toInt() ?: 0,
                                        updatedAtMillis = document.getLong(
                                            "updatedAtMillis"
                                        ) ?: 0L
                                    )
                                )
                            }
                        }
                    } catch (e: Exception) {
                        // Skip invalid documents without breaking history.
                    }
                }

                _state.value = ConsumptionHistoryState.Ready(
                    daily = daily
                        .sortedBy { it.date }
                        .takeLast(MAX_DAILY_RECORDS),
                    monthly = monthly.sortedBy { it.month }
                )

                record(applianceRepository.appliances.value)
            }
    }

    suspend fun load() {
        val uid = currentUid

        if (uid == null) {
            _state.value = ConsumptionHistoryState.Ready(
                emptyList(),
                emptyList()
            )
            return
        }

        _state.value = ConsumptionHistoryState.Loading

        try {
            val snapshot = db.collection("users")
                .document(uid)
                .collection("consumption")
                .get()
                .await()

            if (currentUid != uid) return

            val daily = mutableListOf<DailyConsumptionRecord>()
            val monthly = mutableListOf<MonthlyConsumptionRecord>()

            snapshot.documents.forEach { document ->
                try {
                    when (document.getString("recordType")) {

                        "daily" -> {
                            val date = document.getString("date")
                                ?: return@forEach

                            daily.add(
                                DailyConsumptionRecord(
                                    date = LocalDate.parse(date),
                                    kwh = document.getDouble("kwh") ?: 0.0,
                                    ratePerKwh = document.getDouble("ratePerKwh") ?: 0.0,
                                    applianceCount = document.getLong(
                                        "applianceCount"
                                    )?.toInt() ?: 0
                                )
                            )
                        }

                        "monthly" -> {
                            val month = document.getString("month")
                                ?: return@forEach

                            monthly.add(
                                MonthlyConsumptionRecord(
                                    month = YearMonth.parse(month),
                                    kwh = document.getDouble("kwh") ?: 0.0,
                                    ratePerKwh = document.getDouble("ratePerKwh") ?: 0.0,
                                    applianceCount = document.getLong(
                                        "applianceCount"
                                    )?.toInt() ?: 0,
                                    updatedAtMillis = document.getLong(
                                        "updatedAtMillis"
                                    ) ?: 0L
                                )
                            )
                        }
                    }
                } catch (e: Exception) {
                    // Skip invalid records.
                }
            }

            _state.value = ConsumptionHistoryState.Ready(
                daily = daily
                    .sortedBy { it.date }
                    .takeLast(MAX_DAILY_RECORDS),
                monthly = monthly.sortedBy { it.month }
            )

            record(applianceRepository.appliances.value)

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (currentUid == uid) {
                _state.value = ConsumptionHistoryState.Failed(
                    "Couldn't load your saved consumption history."
                )
            }
        }
    }

    fun refresh() {
        record(applianceRepository.appliances.value)
    }

    private fun record(appliances: List<Appliance>) {
        val ready = _state.value as? ConsumptionHistoryState.Ready
            ?: return

        val uid = currentUid ?: return

        val today = LocalDate.now()
        val month = YearMonth.from(today)

        // Preserve the existing monthly consumption formula.
        val monthlyKwh = appliances.sumOf { it.monthlyKwh }

        val rate = rateProvider()

        // Average monthly consumption across all calendar days.
        val dailyKwh = monthlyKwh / today.lengthOfMonth()

        val dailyRecord = DailyConsumptionRecord(
            date = today,
            kwh = dailyKwh,
            ratePerKwh = rate,
            applianceCount = appliances.size
        )

        val monthlyRecord = MonthlyConsumptionRecord(
            month = month,
            kwh = monthlyKwh,
            ratePerKwh = rate,
            applianceCount = appliances.size,
            updatedAtMillis = System.currentTimeMillis()
        )

        val savedDaily = ready.daily.firstOrNull {
            it.date == today
        }

        val savedMonth = ready.monthly.firstOrNull {
            it.month == month
        }

        // Avoid unnecessary Firestore writes.
        val dailyUnchanged = savedDaily == dailyRecord

        val monthlyUnchanged = savedMonth != null &&
                savedMonth.copy(updatedAtMillis = 0L) ==
                monthlyRecord.copy(updatedAtMillis = 0L)

        if (dailyUnchanged && monthlyUnchanged) return

        val daily = (
                ready.daily.filterNot { it.date == today } +
                        dailyRecord
                )
            .sortedBy { it.date }
            .takeLast(MAX_DAILY_RECORDS)

        val monthly = (
                ready.monthly.filterNot { it.month == month } +
                        monthlyRecord
                )
            .sortedBy { it.month }

        synchronized(lock) {
            if (currentUid != uid) return

            _state.value = ConsumptionHistoryState.Ready(
                daily = daily,
                monthly = monthly
            )
        }

        appScope?.launch {
            try {
                if (currentUid != uid) return@launch

                val collection = db.collection("users")
                    .document(uid)
                    .collection("consumption")

                val batch = db.batch()

                val dailyRef = collection.document("daily_$today")
                val monthlyRef = collection.document("monthly_$month")

                batch.set(
                    dailyRef,
                    mapOf(
                        "recordType" to "daily",
                        "date" to today.toString(),
                        "kwh" to dailyRecord.kwh,
                        "ratePerKwh" to dailyRecord.ratePerKwh,
                        "applianceCount" to dailyRecord.applianceCount
                    )
                )

                batch.set(
                    monthlyRef,
                    mapOf(
                        "recordType" to "monthly",
                        "month" to month.toString(),
                        "kwh" to monthlyRecord.kwh,
                        "ratePerKwh" to monthlyRecord.ratePerKwh,
                        "applianceCount" to monthlyRecord.applianceCount,
                        "updatedAtMillis" to monthlyRecord.updatedAtMillis
                    )
                )

                batch.commit().await()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (currentUid == uid) {
                    _state.value = ConsumptionHistoryState.Failed(
                        "Couldn't save your consumption history."
                    )
                }
            }
        }
    }

    private companion object {
        const val PREFS_NAME = "wattch_consumption"
        const val KEY_DAILY = "daily"
        const val KEY_MONTHLY = "monthly"
        const val MAX_DAILY_RECORDS = 730
    }
}
