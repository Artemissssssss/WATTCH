package com.wattch.app.ui.screens.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wattch.app.WattchApplication
import com.wattch.app.data.AuthField
import com.wattch.app.data.AuthResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ForgotPasswordState(
    val email: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val passwordVisible: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val formError: String? = null,
    val isLoading: Boolean = false,
    val submitted: Boolean = false
)

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val rememberMe: Boolean = false,
    val passwordVisible: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val formError: String? = null,
    val infoMessage: String? = null,
    val isLoading: Boolean = false,
    val submitted: Boolean = false,
    val forgot: ForgotPasswordState? = null
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val auth = getApplication<WattchApplication>().authRepository

    private val _uiState = MutableStateFlow(
        LoginUiState(email = auth.rememberedEmail, rememberMe = auth.rememberedEmail.isNotEmpty())
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // ---- login -----------------------------------------------------------------------------

    fun onEmailChange(value: String) = _uiState.update {
        it.copy(
            email = value,
            emailError = if (it.submitted) AuthValidation.email(value) else null,
            formError = null
        )
    }

    fun onPasswordChange(value: String) = _uiState.update {
        it.copy(
            password = value,
            passwordError = if (it.submitted) AuthValidation.loginPassword(value) else null,
            formError = null
        )
    }

    fun onRememberChange(value: Boolean) = _uiState.update { it.copy(rememberMe = value) }

    fun togglePasswordVisible() = _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }

    /** Called after registration: prefill the email and show a confirmation. */
    fun onRegistered(email: String) = _uiState.update {
        it.copy(
            email = email,
            password = "",
            emailError = null,
            passwordError = null,
            formError = null,
            infoMessage = "Account created! Log in with your new credentials."
        )
    }

    fun login() {
        val s = _uiState.value
        if (s.isLoading) return
        val emailError = AuthValidation.email(s.email)
        val passwordError = AuthValidation.loginPassword(s.password)
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(submitted = true, emailError = emailError, passwordError = passwordError, formError = null)
            }
            return
        }
        _uiState.update {
            it.copy(
                submitted = true,
                isLoading = true,
                emailError = null,
                passwordError = null,
                formError = null,
                infoMessage = null
            )
        }
        viewModelScope.launch {
            delay(600) // brief pause so the loading state is visible in this local prototype
            when (val result = auth.login(s.email, s.password, s.rememberMe)) {
                // On success the auth state flips to LoggedIn and navigation takes over.
                is AuthResult.Success -> Unit
                is AuthResult.Error -> _uiState.update {
                    when (result.field) {
                        AuthField.EMAIL -> it.copy(isLoading = false, emailError = result.message)
                        AuthField.PASSWORD -> it.copy(isLoading = false, passwordError = result.message)
                        else -> it.copy(isLoading = false, formError = result.message)
                    }
                }
            }
        }
    }

    // ---- forgot password -------------------------------------------------------------------

    fun openForgot() = _uiState.update { it.copy(forgot = ForgotPasswordState(email = it.email.trim())) }

    fun closeForgot() = _uiState.update { it.copy(forgot = null) }

    private fun updateForgot(block: (ForgotPasswordState) -> ForgotPasswordState) =
        _uiState.update { state -> state.forgot?.let { state.copy(forgot = block(it)) } ?: state }

    fun onForgotEmailChange(value: String) = updateForgot {
        it.copy(email = value, emailError = if (it.submitted) AuthValidation.email(value) else null, formError = null)
    }

    fun onForgotPasswordChange(value: String) = updateForgot {
        it.copy(
            newPassword = value,
            passwordError = if (it.submitted) AuthValidation.newPassword(value) else null,
            confirmError = if (it.submitted && it.confirmPassword.isNotEmpty())
                AuthValidation.confirmPassword(value, it.confirmPassword) else it.confirmError,
            formError = null
        )
    }

    fun onForgotConfirmChange(value: String) = updateForgot {
        it.copy(
            confirmPassword = value,
            confirmError = if (it.submitted) AuthValidation.confirmPassword(it.newPassword, value) else null,
            formError = null
        )
    }

    fun toggleForgotPasswordVisible() = updateForgot { it.copy(passwordVisible = !it.passwordVisible) }


    fun submitForgot() {
        val f = _uiState.value.forgot ?: return
        if (f.isLoading) return

        val emailError = AuthValidation.email(f.email)

        if (emailError != null) {
            updateForgot {
                it.copy(
                    submitted = true,
                    emailError = emailError
                )
            }
            return
        }

        updateForgot {
            it.copy(
                submitted = true,
                isLoading = true,
                emailError = null,
                formError = null
            )
        }

        viewModelScope.launch {
            when (val result = auth.resetPassword(f.email, "")) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            forgot = null,
                            email = f.email.trim(),
                            password = "",
                            infoMessage = "Password reset link sent! Check your email."
                        )
                    }
                }

                is AuthResult.Error -> {
                    updateForgot {
                        it.copy(
                            isLoading = false,
                            emailError = result.message
                        )
                    }
                }
            }
        }
    }
}
