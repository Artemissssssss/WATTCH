
package com.wattch.app.ui.screens.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wattch.app.WattchApplication
import com.wattch.app.data.AuthState
import com.wattch.app.data.SessionUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ProfileUiState(
    val user: SessionUser? = null,
    val showLogoutConfirm: Boolean = false
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val auth = getApplication<WattchApplication>().authRepository

    private val showLogoutConfirm = MutableStateFlow(false)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val uiState: StateFlow<ProfileUiState> = combine(
        auth.authState.map {
            (it as? AuthState.LoggedIn)?.user
        },
        showLogoutConfirm
    ) { user, logout ->
        ProfileUiState(
            user = user,
            showLogoutConfirm = logout
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ProfileUiState(auth.currentUser)
    )

    // Logout

    fun askLogout() {
        showLogoutConfirm.value = true
    }

    fun cancelLogout() {
        showLogoutConfirm.value = false
    }

    fun confirmLogout() {
        showLogoutConfirm.value = false
        auth.logout()
    }

    fun messageShown() {
        _message.value = null
    }
}
