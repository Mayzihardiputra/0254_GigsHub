package com.example.gigshub.core.network

import com.example.gigshub.core.storage.SessionManager
import com.example.gigshub.data.remote.api.AuthApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Merakit Json, OkHttpClient, dan Retrofit untuk GigsHub API. */
object NetworkModule {

    val json: Json = Json {
        ignoreUnknownKeys = true // field baru dari backend tidak membuat aplikasi crash
        explicitNulls = false
        coerceInputValues = true
    }

    /**
     * Retrofit utama untuk semua endpoint aplikasi:
     * AuthInterceptor (pasang token) + TokenAuthenticator (refresh otomatis saat 401).
     */
    fun createRetrofit(sessionManager: SessionManager, isDebug: Boolean): Retrofit {
        // Retrofit khusus refresh: tanpa authenticator supaya tidak memanggil dirinya sendiri.
        val refreshApi = buildRetrofit(baseClient(isDebug).build()).create(AuthApi::class.java)

        val client = baseClient(isDebug)
            .addInterceptor(AuthInterceptor(sessionManager))
            .authenticator(TokenAuthenticator(sessionManager, refreshApi))
            .build()

        return buildRetrofit(client)
    }

    private fun baseClient(isDebug: Boolean): OkHttpClient.Builder {
        val logging = HttpLoggingInterceptor().apply {
            level = if (isDebug) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
            redactHeader("Authorization") // token tidak ikut tercetak di Logcat
        }
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("Accept", "application/json").build())
            }
            .addInterceptor(logging)
    }

    private fun buildRetrofit(client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
}
