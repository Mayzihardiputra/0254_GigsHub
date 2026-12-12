package com.example.gigshub.feature.auth.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.UserRole
import com.example.gigshub.domain.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Tujuan setelah Splash selesai memeriksa sesi. */
sealed interface SplashDestination {
    data object Login : SplashDestination
    data class Home(val role: UserRole) : SplashDestination
}

/**
 * FR-10: saat aplikasi dibuka, cek apakah masih ada sesi tersimpan.
 * - Tidak ada sesi -> Login.
 * - Ada sesi -> panggil GET /auth/me untuk memastikan sesi masih berlaku.
 *   Jika Access Token kedaluwarsa, TokenAuthenticator me-refresh otomatis.
 *   Jika Refresh Token juga sudah tidak berlaku (401) -> sesi dihapus -> Login.
 *   Jika sedang offline -> tetap masuk memakai data sesi lokal.
 */
class SplashViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination?>(null)
    val destination: StateFlow<SplashDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            delay(MIN_SPLASH_MS) // beri waktu logo tampil sebentar
            val session = authRepository.session.first()
            _destination.value = if (session == null) {
                SplashDestination.Login
            } else {
                when (val result = authRepository.getProfile()) {
                    is Resource.Success -> SplashDestination.Home(result.data.role)
                    is Resource.Error ->
                        if (result.code == 401) SplashDestination.Login
                        else SplashDestination.Home(session.role) // offline / server error
                }
            }
        }
    }

    private companion object {
        const val MIN_SPLASH_MS = 800L
    }
}
