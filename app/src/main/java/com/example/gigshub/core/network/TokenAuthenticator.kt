package com.example.gigshub.core.network

import com.example.gigshub.core.storage.SessionManager
import com.example.gigshub.data.remote.api.AuthApi
import com.example.gigshub.data.remote.dto.RefreshRequest
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Dipanggil otomatis oleh OkHttp saat server membalas 401 (Access Token kedaluwarsa).
 *
 * Alur (FR-07 / FR-08):
 * 1. Kirim Refresh Token ke POST /auth/refresh.
 * 2. Berhasil -> simpan token baru, ulangi request semula dengan Access Token baru.
 * 3. Ditolak (Refresh Token kedaluwarsa/dicabut) -> hapus sesi; aplikasi kembali ke Login
 *    karena SessionManager.session berubah menjadi null.
 *
 * [refreshApi] harus berasal dari Retrofit TANPA authenticator ini agar tidak terjadi loop.
 */
class TokenAuthenticator(
    private val sessionManager: SessionManager,
    private val refreshApi: AuthApi,
) : Authenticator {

    /** Kunci agar beberapa request yang gagal bersamaan hanya memicu satu kali refresh. */
    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        val failedRequest = response.request

        // Endpoint publik (login salah password, refresh ditolak) tidak perlu di-refresh.
        if (ApiConfig.isPublic(failedRequest.url.encodedPath)) return null
        // Request tanpa token berarti memang belum login.
        val failedToken = failedRequest.header("Authorization")?.removePrefix("Bearer ") ?: return null
        // Sudah dicoba ulang sekali dan tetap 401 -> berhenti.
        if (responseCount(response) >= 2) return null

        synchronized(lock) {
            val currentToken = runBlocking { sessionManager.getAccessToken() } ?: return null

            // Thread lain sudah me-refresh token selagi kita menunggu: cukup pakai token terbaru.
            if (currentToken != failedToken) {
                return failedRequest.withToken(currentToken)
            }

            val refreshToken = runBlocking { sessionManager.getRefreshToken() } ?: return null

            return runBlocking {
                try {
                    val result = refreshApi.refresh(RefreshRequest(refreshToken))
                    val tokens = result.body()?.data
                    if (result.isSuccessful && tokens != null) {
                        sessionManager.updateTokens(tokens.accessToken, tokens.refreshToken)
                        failedRequest.withToken(tokens.accessToken)
                    } else {
                        if (result.code() == 401) sessionManager.clearSession()
                        null
                    }
                } catch (e: Exception) {
                    // Gangguan jaringan: jangan hapus sesi, biarkan request gagal seperti biasa.
                    null
                }
            }
        }
    }

    private fun Request.withToken(token: String): Request =
        newBuilder().header("Authorization", "Bearer $token").build()

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
