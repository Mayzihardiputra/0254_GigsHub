package com.example.gigshub.domain.model

/** Pengguna GigsHub (entitas USERS pada SRS) yang dipakai oleh layer UI. */
data class User(
    val idUser: Long,
    val nama: String,
    val email: String,
    val noTelepon: String?,
    val role: UserRole,
)
