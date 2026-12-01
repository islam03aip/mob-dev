package com.example.recipebox.ui

import androidx.lifecycle.viewModelScope
import com.example.recipebox.data.AuthRepository
import com.example.recipebox.model.Validation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class AuthViewModel(private val authRepository: AuthRepository) : EventViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun signIn(email: String, password: String) {
        val emailError = Validation.email(email)
        val passwordError = if (password.isEmpty()) "Enter your password" else null
        if (emailError != null || passwordError != null) {
            _state.value = AuthUiState(emailError = emailError, passwordError = passwordError)
            return
        }
        submit { authRepository.signIn(email, password) }
    }

    fun signUp(name: String, email: String, password: String) {
        val nameError = Validation.displayName(name)
        val emailError = Validation.email(email)
        val passwordError = Validation.newPassword(password)
        if (nameError != null || emailError != null || passwordError != null) {
            _state.value = AuthUiState(nameError = nameError, emailError = emailError, passwordError = passwordError)
            return
        }
        submit { authRepository.signUp(name, email, password) }
    }

    fun resetPassword(email: String) {
        val emailError = Validation.email(email)
        if (emailError != null) {
            _state.value = AuthUiState(emailError = emailError)
            return
        }
        if (_state.value.isLoading) return
        _state.value = AuthUiState(isLoading = true)
        viewModelScope.launch {
            authRepository.sendPasswordReset(email)
                .onSuccess {
                    _state.value = AuthUiState(infoMessage = "Password reset email sent. Check your inbox.")
                }
                .onFailure { _state.value = AuthUiState(errorMessage = it.message) }
        }
    }

    fun clearMessages() {
        if (!_state.value.isLoading) _state.value = AuthUiState()
    }

    private fun submit(block: suspend () -> Result<Any?>) {
        if (_state.value.isLoading) return
        _state.value = AuthUiState(isLoading = true)
        viewModelScope.launch {
            block()
                .onSuccess {
                    _state.value = AuthUiState()
                    send(UiEvent.Completed)
                }
                .onFailure { _state.value = AuthUiState(errorMessage = it.message) }
        }
    }
}
