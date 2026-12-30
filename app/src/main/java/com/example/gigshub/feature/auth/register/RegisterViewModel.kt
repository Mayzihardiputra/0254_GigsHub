package com.example.gigshub.feature.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.UserRole
import com.example.gigshub.domain.repository.AuthRepository
import com.example.gigshub.feature.auth.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val nama: String = "",
    val email: String = "",
    val noTelepon: String = "",
    val password: String = "",
    val passwordConfirmation: String = "",
    val role: UserRole = UserRole.USER,
    val namaError: String? = null,
    val emailError: String? = null,
    val noTeleponError: String? = null,
    val passwordError: String? = null,
    val passwordConfirmationError: String? = null,
    val isLoading: Boolean = false,
    val message: String? = null,
    /** True saat registrasi berhasil; layar kembali ke Login. */
    val isRegistered: Boolean = false,
)

class RegisterViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    /**
     * Simbol dan angka yang diketik atau ditempel dibuang, disertai pesan penjelasan. Setelah karakter dibuang,
     * TextField mengirim ulang teks yang sama; pesan dipertahankan sampai isinya benar-benar berubah.
     */
    fun onNamaChange(value: String) = _uiState.update {
        it.copy(
            nama = AuthValidator.filterNama(value),
            namaError = AuthValidator.namaTypingError(value) ?: it.namaError.takeIf { _ -> value == it.nama },
        )
    }
    fun onEmailChange(value: String) = _uiState.update {
        it.copy(
            email = AuthValidator.filterEmail(value),
            emailError = AuthValidator.emailTypingError(value) ?: it.emailError.takeIf { _ -> value == it.email },
        )
    }
    /** Hanya angka yang diterima; huruf/simbol yang diketik atau ditempel otomatis dibuang (maks. 20 digit). */
    fun onNoTeleponChange(value: String) = _uiState.update {
        it.copy(noTelepon = value.filter { c -> c in '0'..'9' }.take(20), noTeleponError = null)
    }
    fun onPasswordChange(value: String) = _uiState.update {
        it.copy(password = value, passwordError = AuthValidator.passwordTypingError(value))
    }
    fun onPasswordConfirmationChange(value: String) =
        _uiState.update { it.copy(passwordConfirmation = value, passwordConfirmationError = null) }
    fun onRoleChange(value: UserRole) = _uiState.update { it.copy(role = value) }

    fun register() {
        val s = _uiState.value
        if (s.isLoading) return

        val validated = s.copy(
            namaError = AuthValidator.validateNama(s.nama),
            emailError = AuthValidator.validateEmail(s.email),
            noTeleponError = AuthValidator.validateNoTelepon(s.noTelepon),
            passwordError = AuthValidator.validatePassword(s.password),
            passwordConfirmationError = AuthValidator.validatePasswordConfirmation(s.password, s.passwordConfirmation),
        )
        val hasError = listOf(
            validated.namaError, validated.emailError, validated.noTeleponError,
            validated.passwordError, validated.passwordConfirmationError,
        ).any { it != null }
        if (hasError) {
            _uiState.value = validated
            return
        }

        _uiState.update { it.copy(isLoading = true, message = null) }
        viewModelScope.launch {
            val result = authRepository.register(
                nama = s.nama,
                email = s.email,
                noTelepon = s.noTelepon,
                password = s.password,
                passwordConfirmation = s.passwordConfirmation,
                role = s.role,
            )
            when (result) {
                is Resource.Success -> _uiState.update { it.copy(isLoading = false, isRegistered = true) }
                is Resource.Error -> _uiState.update {
                    val errors = result.fieldErrors
                    it.copy(
                        isLoading = false,
                        namaError = errors["nama"],
                        // HTTP 409 (FR-03): email sudah terdaftar -> tampilkan di kolom email.
                        emailError = errors["email"] ?: result.message.takeIf { result.code == 409 },
                        noTeleponError = errors["no_telepon"],
                        passwordError = errors["password"],
                        message = result.message,
                    )
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
