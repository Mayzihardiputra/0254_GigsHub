package com.example.gigshub.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.User
import com.example.gigshub.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Success(val user: User) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

/** Mengambil data profil terbaru dari server (GET /auth/me). */
class ProfileViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    /** Dipanggil setiap tab Profil tampil: hanya memuat ulang bila sebelumnya gagal. */
    fun onShown() {
        if (_uiState.value is ProfileUiState.Error) loadProfile()
    }

    fun loadProfile() {
        _uiState.value = ProfileUiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val result = authRepository.getProfile()) {
                is Resource.Success -> ProfileUiState.Success(result.data)
                is Resource.Error -> ProfileUiState.Error(result.message)
            }
        }
    }
}
