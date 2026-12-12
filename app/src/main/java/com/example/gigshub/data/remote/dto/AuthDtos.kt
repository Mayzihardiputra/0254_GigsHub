package com.example.gigshub.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Body untuk POST /api/auth/refresh. */
@Serializable
data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

/** Data profil pengguna yang dikirim backend (bagian "user" / respons /auth/me). */
@Serializable
data class UserDto(
    @SerialName("id_user") val idUser: Long,
    val nama: String,
    val email: String,
    @SerialName("no_telepon") val noTelepon: String? = null,
    val role: String,
)

/** Isi "data" pada respons login dan refresh. */
@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "Bearer",
    @SerialName("expires_in") val expiresIn: Long,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("refresh_expires_at") val refreshExpiresAt: String? = null,
    val user: UserDto,
)
