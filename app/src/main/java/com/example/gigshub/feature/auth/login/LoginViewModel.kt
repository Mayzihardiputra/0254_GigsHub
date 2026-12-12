package com.example.gigshub.feature.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.User
import com.example.gigshub.domain.repository.AuthRepository
import com.example.gigshub.feature.auth.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    /** Pesan umum dari server/jaringan, ditampilkan lewat Snackbar. */
    val message: String? = null,
    /** Terisi saat login berhasil; layar memakai ini untuk berpindah halaman. */
    val loggedInUser: User? = null,
)

class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) =
        _uiState.update { it.copy(email = value, emailError = null) }

    fun onPasswordChange(value: String) =
        _uiState.update { it.copy(password = value, passwordError = null) }

    fun login() {
        val state = _uiState.value
        if (state.isLoading) return

        val emailError = AuthValidator.validateEmail(state.email)
        val passwordError = AuthValidator.validateLoginPassword(state.password)
        if (emailError != null || passwordError != null) {
            _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, message = null) }
        viewModelScope.launch {
            when (val result = authRepository.login(state.email, state.password)) {
                is Resource.Success -> _uiState.update {
                    it.copy(isLoading = false, password = "", loggedInUser = result.data)
                }
                is Resource.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        emailError = result.fieldErrors["email"],
                        passwordError = result.fieldErrors["password"],
                        message = result.message,
                    )
                }
            }
        }
    }

    /** Dipanggil setelah Snackbar ditampilkan agar pesan tidak muncul berulang. */
    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    /** Dipanggil setelah layar berpindah karena login berhasil. */
    fun onLoginHandled() = _uiState.update { it.copy(loggedInUser = null) }
}
