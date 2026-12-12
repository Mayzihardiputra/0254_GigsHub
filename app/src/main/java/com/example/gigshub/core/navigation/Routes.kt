package com.example.gigshub.core.navigation

import kotlinx.serialization.Serializable

/**
 * Daftar rute Navigation Compose (type-safe, memakai kotlinx.serialization).
 * Rute lain (Splash, Home User, Dashboard Organizer, dst.) ditambahkan pada step berikutnya.
 */
sealed interface Route {
    @Serializable data object Login : Route
    @Serializable data object Register : Route

    /** Sementara: halaman sambutan setelah login, diganti Home/Dashboard sesuai peran di Step 6. */
    @Serializable data class Welcome(val nama: String, val role: String) : Route
}
