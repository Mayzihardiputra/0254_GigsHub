package com.example.gigshub.core.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.storage.UserSession
import com.example.gigshub.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Status sesi untuk seluruh aplikasi. */
sealed interface SessionState {
    /** DataStore belum selesai dibaca. */
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val session: UserSession) : SessionState
}

/**
 * ViewModel tingkat aplikasi (satu untuk seluruh NavHost) yang memantau sesi login.
 * Jika sesi hilang saat pengguna berada di halaman yang butuh login, NavHost memindahkan
 * pengguna ke Login. Penyebabnya dibedakan: logout oleh pengguna (FR-09) atau
 * sesi berakhir karena Refresh Token kedaluwarsa/dicabut.
 */
class AppViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = authRepository.session
        .map { session -> if (session == null) SessionState.LoggedOut else SessionState.LoggedIn(session) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    private val _isLoggingOut = MutableStateFlow(false)

    /** True selama proses logout yang diminta pengguna berlangsung. */
    val isLoggingOut: StateFlow<Boolean> = _isLoggingOut.asStateFlow()

    /**
     * Logout dijalankan di ViewModel tingkat aplikasi (bukan di ProfileViewModel) agar
     * prosesnya tidak ikut dibatalkan ketika layar Profil ditutup saat berpindah ke Login.
     */
    fun logout() {
        if (_isLoggingOut.value) return
        _isLoggingOut.value = true
        viewModelScope.launch { authRepository.logout() }
    }

    /** Dipanggil NavHost setelah berpindah ke Login. */
    fun onLoggedOutHandled() {
        _isLoggingOut.value = false
    }
}
