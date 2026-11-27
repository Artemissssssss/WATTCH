package com.wattch.app.ui.screens.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wattch.app.WattchApplication
import com.wattch.app.data.AppSettings
import com.wattch.app.data.ChangePasswordResult
import com.wattch.app.data.NotificationPrefs
import com.wattch.app.data.ThemeMode
import com.wattch.app.ui.screens.auth.AuthValidation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChangePasswordState(
    val current: String = "",
    val newPassword: String = "",
    val confirm: String = "",
    val currentVisible: Boolean = false,
    val newVisible: Boolean = false,
    val confirmVisible: Boolean = false,
    val currentError: String? = null,
    val newError: String? = null,
    val confirmError: String? = null,
    val formError: String? = null,
    val isLoading: Boolean = false,
    val submitted: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = getApplication<WattchApplication>()
    private val settingsRepository = app.settingsRepository
    private val auth = app.authRepository

    val settings: StateFlow<AppSettings> = settingsRepository.settings

    private val _password = MutableStateFlow<ChangePasswordState?>(null)
    val password: StateFlow<ChangePasswordState?> = _password

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val email: String get() = auth.currentUser?.email.orEmpty()

    // ---- appearance and notifications ----

    fun setThemeMode(mode: ThemeMode) = settingsRepository.setThemeMode(mode)
    fun setNotifications(transform: (NotificationPrefs) -> NotificationPrefs) = settingsRepository.setNotifications(transform)

    // ---- change password ----

    fun openPassword() {
        _password.value = ChangePasswordState()
    }

    fun closePassword() {
        if (_password.value?.isLoading != true) _password.value = null
    }

    fun onCurrentChange(v: String) = _password.update { it?.copy(current = v, currentError = null, formError = null) }
    fun onNewChange(v: String) = _password.update { cur ->
        cur?.let {
            it.copy(
                newPassword = v,
                newError = if (it.submitted) AuthValidation.newPassword(v) else null,
                confirmError = if (it.submitted && it.confirm.isNotEmpty()) AuthValidation.confirmPassword(v, it.confirm) else it.confirmError,
                formError = null
            )
        }
    }
    fun onConfirmChange(v: String) = _password.update { cur ->
        cur?.let {
            it.copy(confirm = v, confirmError = if (it.submitted) AuthValidation.confirmPassword(it.newPassword, v) else null, formError = null)
        }
    }
    fun toggleCurrentVisible() = _password.update { cur -> cur?.let { it.copy(currentVisible = !it.currentVisible) } }
    fun toggleNewVisible() = _password.update { cur -> cur?.let { it.copy(newVisible = !it.newVisible) } }
    fun toggleConfirmVisible() = _password.update { cur -> cur?.let { it.copy(confirmVisible = !it.confirmVisible) } }

    fun submitPassword() {
        val form = _password.value ?: return
        if (form.isLoading) return
        val currentError = AuthValidation.loginPassword(form.current)
        val newError = AuthValidation.newPassword(form.newPassword)
        val confirmError = AuthValidation.confirmPassword(form.newPassword, form.confirm)
        if (currentError != null || newError != null || confirmError != null) {
            _password.value = form.copy(currentError = currentError, newError = newError, confirmError = confirmError, submitted = true)
            return
        }
        _password.value = form.copy(isLoading = true, formError = null, submitted = true)
        viewModelScope.launch {
            when (auth.changePassword(form.current, form.newPassword)) {
                ChangePasswordResult.Success -> {
                    _password.value = null
                    _message.value = "Password changed."
                }
                ChangePasswordResult.WrongCurrent ->
                    _password.update { it?.copy(isLoading = false, currentError = "That isn't your current password.") }
                ChangePasswordResult.SameAsCurrent ->
                    _password.update { it?.copy(isLoading = false, newError = "Choose a password different from your current one.") }
                ChangePasswordResult.NotSignedIn ->
                    _password.update { it?.copy(isLoading = false, formError = "You're signed out. Log in again to change your password.") }
            }
        }
    }

    fun messageShown() {
        _message.value = null
    }
}
