package com.example.gigshub.data.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.safeApiCall
import com.example.gigshub.core.storage.SessionManager
import com.example.gigshub.core.storage.UserSession
import com.example.gigshub.data.remote.api.AuthApi
import com.example.gigshub.data.remote.dto.LoginRequest
import com.example.gigshub.data.remote.dto.RegisterRequest
import com.example.gigshub.data.remote.dto.toDomain
import com.example.gigshub.domain.model.User
import com.example.gigshub.domain.model.UserRole
import com.example.gigshub.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

class AuthRepositoryImpl(
    private val api: AuthApi,
    private val sessionManager: SessionManager,
) : AuthRepository {

    override val session: Flow<UserSession?> = sessionManager.session

    override suspend fun register(
        nama: String,
        email: String,
        noTelepon: String?,
        password: String,
        passwordConfirmation: String,
        role: UserRole,
    ): Resource<User> {
        val request = RegisterRequest(
            nama = nama.trim(),
            email = email.trim(),
            noTelepon = noTelepon?.trim()?.ifBlank { null },
            password = password,
            passwordConfirmation = passwordConfirmation,
            role = role.name,
        )
        return when (val result = safeApiCall { api.register(request) }) {
            is Resource.Success -> result.data?.let { Resource.Success(it.toDomain()) } ?: emptyBody()
            is Resource.Error -> result
        }
    }

    override suspend fun login(email: String, password: String): Resource<User> =
        when (val result = safeApiCall { api.login(LoginRequest(email.trim(), password)) }) {
            is Resource.Success -> {
                val tokens = result.data ?: return emptyBody()
                val user = tokens.user.toDomain()
                sessionManager.saveSession(
                    UserSession(
                        accessToken = tokens.accessToken,
                        refreshToken = tokens.refreshToken,
                        idUser = user.idUser,
                        nama = user.nama,
                        email = user.email,
                        role = user.role,
                    )
                )
                Resource.Success(user)
            }
            is Resource.Error -> result
        }

    override suspend fun getProfile(): Resource<User> =
        when (val result = safeApiCall { api.me() }) {
            is Resource.Success -> result.data?.let { Resource.Success(it.toDomain()) } ?: emptyBody()
            is Resource.Error -> result
        }

    override suspend fun logout() {
        // Hasil server diabaikan: pengguna tetap harus keluar walaupun sedang offline.
        safeApiCall { api.logout() }
        sessionManager.clearSession()
    }

    private fun emptyBody() = Resource.Error("Respons server tidak lengkap.")
}
