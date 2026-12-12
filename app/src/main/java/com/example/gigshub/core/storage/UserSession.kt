package com.example.gigshub.core.storage

import com.example.gigshub.domain.model.UserRole

/**
 * Data sesi login yang disimpan di perangkat.
 * Token dipakai untuk request API, sedangkan data profil dipakai untuk
 * menampilkan nama dan menentukan halaman awal sesuai peran.
 */
data class UserSession(
    val accessToken: String,
    val refreshToken: String,
    val idUser: Long,
    val nama: String,
    val email: String,
    val role: UserRole,
)
