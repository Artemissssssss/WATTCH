package com.wattch.app.ui.screens.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wattch.app.WattchApplication
import com.wattch.app.data.AuthField
import com.wattch.app.data.AuthResult
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val dormCode: String = "",
    val acceptedTerms: Boolean = false,
    val passwordVisible: Boolean = false,
    val confirmVisible: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val codeError: String? = null,
    val termsError: String? = null,
    val formError: String? = null,
    val isLoading: Boolean = false,
    val submitted: Boolean = false,
    val showTerms: Boolean = false
)

class RegisterViewModel(application: Application) : AndroidViewModel(application) {

    private val auth = getApplication<WattchApplication>().authRepository

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _registered = MutableSharedFlow<String>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    /** Emits the new account's email once registration succeeds. */
    val registered: SharedFlow<String> = _registered.asSharedFlow()

    fun onNameChange(v: String) = _uiState.update {
        it.copy(fullName = v, nameError = if (it.submitted) AuthValidation.fullName(v) else null, formError = null)
    }

    fun onEmailChange(v: String) = _uiState.update {
        it.copy(email = v, emailError = if (it.submitted) AuthValidation.email(v) else null, formError = null)
    }

    fun onPasswordChange(v: String) = _uiState.update {
        // Keep the match check live once the user has started confirming.
        val checkConfirm = it.submitted || it.confirmPassword.isNotEmpty()
        it.copy(
            password = v,
            passwordError = if (it.submitted) AuthValidation.newPassword(v) else null,
            confirmError = if (checkConfirm) AuthValidation.confirmPassword(v, it.confirmPassword) else null,
            formError = null
        )
    }

    fun onConfirmChange(v: String) = _uiState.update {
        val checkConfirm = it.submitted || v.isNotEmpty()
        it.copy(
            confirmPassword = v,
            confirmError = if (checkConfirm) AuthValidation.confirmPassword(it.password, v) else null,
            formError = null
        )
    }

    fun onCodeChange(v: String) = _uiState.update {
        it.copy(dormCode = v, codeError = if (it.submitted) AuthValidation.dormCode(v) else null, formError = null)
    }

    fun onTermsChange(v: Boolean) = _uiState.update {
        it.copy(acceptedTerms = v, termsError = if (it.submitted) AuthValidation.terms(v) else null, formError = null)
    }

    fun togglePasswordVisible() = _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }

    fun toggleConfirmVisible() = _uiState.update { it.copy(confirmVisible = !it.confirmVisible) }

    fun showTerms(show: Boolean) = _uiState.update { it.copy(showTerms = show) }

    fun acceptTerms() = _uiState.update { it.copy(showTerms = false, acceptedTerms = true, termsError = null) }

    fun register() {
        val s = _uiState.value
        if (s.isLoading) return

        val nameError = AuthValidation.fullName(s.fullName)
        val emailError = AuthValidation.email(s.email)
        val passwordError = AuthValidation.newPassword(s.password)
        val confirmError = AuthValidation.confirmPassword(s.password, s.confirmPassword)
        val codeError = AuthValidation.dormCode(s.dormCode)
        val termsError = AuthValidation.terms(s.acceptedTerms)

        if (listOf(nameError, emailError, passwordError, confirmError, codeError, termsError).any { it != null }) {
            _uiState.update {
                it.copy(
                    submitted = true,
                    nameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmError = confirmError,
                    codeError = codeError,
                    termsError = termsError,
                    formError = "Please fix the highlighted fields and try again."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                submitted = true,
                isLoading = true,
                nameError = null,
                emailError = null,
                passwordError = null,
                confirmError = null,
                codeError = null,
                termsError = null,
                formError = null
            )
        }
        viewModelScope.launch {
            delay(800) // brief pause so the loading state is visible in this local prototype
            when (val result = auth.register(s.fullName, s.email, s.password, s.dormCode)) {
                is AuthResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _registered.tryEmit(result.user.email)
                }
                is AuthResult.Error -> _uiState.update {
                    when (result.field) {
                        AuthField.NAME -> it.copy(isLoading = false, nameError = result.message)
                        AuthField.EMAIL -> it.copy(isLoading = false, emailError = result.message)
                        AuthField.PASSWORD -> it.copy(isLoading = false, passwordError = result.message)
                        AuthField.CODE -> it.copy(isLoading = false, codeError = result.message)
                        AuthField.GENERAL -> it.copy(isLoading = false, formError = result.message)
                    }
                }
            }
        }
    }
}
