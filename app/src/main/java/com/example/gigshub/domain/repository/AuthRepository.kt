package com.example.gigshub.domain.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.storage.UserSession
import com.example.gigshub.domain.model.User
import com.example.gigshub.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

/** Kontrak fitur autentikasi; ViewModel hanya mengenal interface ini, bukan Retrofit/DataStore. */
interface AuthRepository {

    /** Sesi aktif (null = belum login). Dipakai Splash dan navigasi berbasis peran. */
    val session: Flow<UserSession?>

    suspend fun register(
        nama: String,
        email: String,
        noTelepon: String?,
        password: String,
        passwordConfirmation: String,
        role: UserRole,
    ): Resource<User>

    /** Login lalu menyimpan token dan profil ke DataStore. */
    suspend fun login(email: String, password: String): Resource<User>

    suspend fun getProfile(): Resource<User>

    /** Logout di server lalu menghapus sesi lokal (sesi lokal tetap dihapus walau server gagal dihubungi). */
    suspend fun logout()
}
