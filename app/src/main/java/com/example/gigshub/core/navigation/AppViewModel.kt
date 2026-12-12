package com.example.gigshub.core.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.storage.UserSession
import com.example.gigshub.domain.repository.AuthRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Status sesi untuk seluruh aplikasi. */
sealed interface SessionState {
    /** DataStore belum selesai dibaca. */
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val session: UserSession) : SessionState
}

/**
 * ViewModel tingkat aplikasi (satu untuk seluruh NavHost) yang memantau sesi login.
 * Jika sesi hilang saat pengguna berada di halaman yang butuh login
 * (Refresh Token kedaluwarsa/dicabut), NavHost memindahkan pengguna ke Login.
 */
class AppViewModel(authRepository: AuthRepository) : ViewModel() {

    val sessionState: StateFlow<SessionState> = authRepository.session
        .map { session -> if (session == null) SessionState.LoggedOut else SessionState.LoggedIn(session) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)
}
