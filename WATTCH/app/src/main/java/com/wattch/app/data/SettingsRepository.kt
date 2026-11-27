
package com.wattch.app.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String, val description: String) {
    LIGHT("Light", "Always use the light theme"),
    DARK("Dark", "Always use the dark theme"),
    SYSTEM("System", "Follow your phone's setting")
}

data class NotificationPrefs(
    val billReminders: Boolean = true,
    val highUsageAlerts: Boolean = true,
    val attendanceReminders: Boolean = false,
    val savingTips: Boolean = true
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val notifications: NotificationPrefs = NotificationPrefs()
)

class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val _settings = MutableStateFlow(loadLocalSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private var listener: com.google.firebase.firestore.ListenerRegistration? = null
    private var currentUid: String? = null

    private val authListener =
        FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid

            if (uid != currentUid) {
                currentUid = uid
                listener?.remove()
                listener = null

                if (uid != null) {
                    listenToNotifications(uid)
                } else {
                    _settings.value = loadLocalSettings()
                }
            }
        }

    init {
        auth.addAuthStateListener(authListener)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setNotifications(transform: (NotificationPrefs) -> NotificationPrefs) {
        val updated = transform(_settings.value.notifications)

        _settings.value = _settings.value.copy(notifications = updated)

        val uid = auth.currentUser?.uid ?: return

        firestore.collection("users")
            .document(uid)
            .collection("metadata")
            .document("appSettings")
            .set(
                mapOf(
                    KEY_BILL to updated.billReminders,
                    KEY_USAGE to updated.highUsageAlerts,
                    KEY_ATTENDANCE to updated.attendanceReminders,
                    KEY_TIPS to updated.savingTips
                )
            )
    }

    private fun listenToNotifications(uid: String) {
        listener = firestore.collection("users")
            .document(uid)
            .collection("metadata")
            .document("appSettings")
            .addSnapshotListener { snapshot, error ->

                if (error != null || snapshot == null) return@addSnapshotListener

                if (snapshot.exists()) {
                    val notifications = NotificationPrefs(
                        billReminders = snapshot.getBoolean(KEY_BILL)
                            ?: true,
                        highUsageAlerts = snapshot.getBoolean(KEY_USAGE)
                            ?: true,
                        attendanceReminders = snapshot.getBoolean(KEY_ATTENDANCE)
                            ?: false,
                        savingTips = snapshot.getBoolean(KEY_TIPS)
                            ?: true
                    )

                    _settings.value = _settings.value.copy(
                        notifications = notifications
                    )
                } else {
                    val notifications = loadLocalSettings().notifications
                    _settings.value = _settings.value.copy(
                        notifications = notifications
                    )
                    setNotifications { notifications }
                }
            }
    }

    private fun loadLocalSettings(): AppSettings {
        val defaults = NotificationPrefs()

        val mode = ThemeMode.entries.firstOrNull {
            it.name == prefs.getString(KEY_THEME, null)
        } ?: ThemeMode.LIGHT

        return AppSettings(
            themeMode = mode,
            notifications = NotificationPrefs(
                billReminders = prefs.getBoolean(KEY_BILL, defaults.billReminders),
                highUsageAlerts = prefs.getBoolean(KEY_USAGE, defaults.highUsageAlerts),
                attendanceReminders = prefs.getBoolean(KEY_ATTENDANCE, defaults.attendanceReminders),
                savingTips = prefs.getBoolean(KEY_TIPS, defaults.savingTips)
            )
        )
    }

    fun cleanup() {
        listener?.remove()
        listener = null
        auth.removeAuthStateListener(authListener)
    }

    private companion object {
        const val PREFS_NAME = "wattch_settings"
        const val KEY_THEME = "theme_mode"
        const val KEY_BILL = "notify_bills"
        const val KEY_USAGE = "notify_usage"
        const val KEY_ATTENDANCE = "notify_attendance"
        const val KEY_TIPS = "notify_tips"
    }
}
