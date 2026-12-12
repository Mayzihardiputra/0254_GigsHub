package com.example.gigshub.data.remote.api

import com.example.gigshub.data.remote.dto.ApiResponse
import com.example.gigshub.data.remote.dto.LoginRequest
import com.example.gigshub.data.remote.dto.RefreshRequest
import com.example.gigshub.data.remote.dto.RegisterRequest
import com.example.gigshub.data.remote.dto.TokenResponse
import com.example.gigshub.data.remote.dto.UserDto
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Endpoint autentikasi GigsHub API (prefix /api/auth). */
interface AuthApi {

    /** FR-01 s.d. FR-03: daftar akun baru (409 bila email sudah terdaftar). */
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<ApiResponse<UserDto>>

    /** FR-04 s.d. FR-06: login, mendapat Access Token + Refresh Token. */
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiResponse<TokenResponse>>

    /** FR-07: tukar Refresh Token dengan pasangan token baru (rotasi). */
    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): Response<ApiResponse<TokenResponse>>

    /** FR-09: logout, mencabut Refresh Token di server. Field "data" bernilai null. */
    @POST("auth/logout")
    suspend fun logout(): Response<ApiResponse<JsonElement>>

    /** Profil pengguna yang sedang login. */
    @GET("auth/me")
    suspend fun me(): Response<ApiResponse<UserDto>>
}
