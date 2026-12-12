package com.example.gigshub.data.remote.api

import com.example.gigshub.data.remote.dto.ApiResponse
import com.example.gigshub.data.remote.dto.RefreshRequest
import com.example.gigshub.data.remote.dto.TokenResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Endpoint autentikasi GigsHub API (prefix /api/auth).
 * Login, register, logout, dan me ditambahkan bersama AuthRepository.
 */
interface AuthApi {

    /** FR-07: tukar Refresh Token dengan pasangan token baru (rotasi). */
    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): Response<ApiResponse<TokenResponse>>
}
