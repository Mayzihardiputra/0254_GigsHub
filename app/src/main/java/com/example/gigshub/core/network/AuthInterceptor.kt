package com.example.gigshub.core.network

import com.example.gigshub.core.storage.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Menempelkan header "Authorization: Bearer <access_token>" ke setiap request
 * yang butuh login (endpoint publik seperti login/register/refresh dilewati).
 * Header "Accept: application/json" sudah dipasang di NetworkModule.
 *
 * OkHttp menjalankan interceptor di thread background, jadi runBlocking aman dipakai di sini.
 */
class AuthInterceptor(
    private val sessionManager: SessionManager,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()

        if (!ApiConfig.isPublic(original.url.encodedPath)) {
            val token = runBlocking { sessionManager.getAccessToken() }
            if (!token.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $token")
            }
        }

        return chain.proceed(builder.build())
    }
}
