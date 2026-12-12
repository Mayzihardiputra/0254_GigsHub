package com.example.gigshub.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.gigshub.domain.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Satu instance DataStore untuk seluruh aplikasi (file: gigshub_session.preferences_pb). */
private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "gigshub_session")

/**
 * Menyimpan dan membaca sesi login (Access Token, Refresh Token, dan profil singkat)
 * menggunakan Jetpack DataStore Preferences.
 *
 * Dipakai oleh:
 * - AuthRepository: menyimpan sesi setelah login dan menghapusnya saat logout.
 * - AuthInterceptor: membaca Access Token untuk header Authorization.
 * - TokenAuthenticator: memperbarui token setelah refresh.
 * - Splash/Navigasi: cek apakah masih ada sesi untuk langsung masuk ke halaman utama (FR-10).
 */
class SessionManager(context: Context) {

    private val dataStore = context.applicationContext.sessionDataStore

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val ID_USER = longPreferencesKey("id_user")
        val NAMA = stringPreferencesKey("nama")
        val EMAIL = stringPreferencesKey("email")
        val ROLE = stringPreferencesKey("role")
    }

    /** Sesi aktif, atau null bila belum login / sudah logout. Otomatis memancarkan nilai baru saat data berubah. */
    val session: Flow<UserSession?> = dataStore.data.map { prefs ->
        val accessToken = prefs[Keys.ACCESS_TOKEN]
        val refreshToken = prefs[Keys.REFRESH_TOKEN]
        if (accessToken.isNullOrBlank() || refreshToken.isNullOrBlank()) {
            null
        } else {
            UserSession(
                accessToken = accessToken,
                refreshToken = refreshToken,
                idUser = prefs[Keys.ID_USER] ?: 0L,
                nama = prefs[Keys.NAMA].orEmpty(),
                email = prefs[Keys.EMAIL].orEmpty(),
                role = UserRole.from(prefs[Keys.ROLE]),
            )
        }
    }

    /** Menyimpan seluruh data sesi setelah login berhasil. */
    suspend fun saveSession(session: UserSession) {
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.ID_USER] = session.idUser
            prefs[Keys.NAMA] = session.nama
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.ROLE] = session.role.name
        }
    }

    /** Mengganti pasangan token setelah refresh (rotasi Refresh Token); data profil tidak berubah. */
    suspend fun updateTokens(accessToken: String, refreshToken: String) {
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun getAccessToken(): String? = session.first()?.accessToken

    suspend fun getRefreshToken(): String? = session.first()?.refreshToken

    /** Menghapus seluruh sesi (logout atau Refresh Token sudah tidak berlaku). */
    suspend fun clearSession() {
        dataStore.edit { it.clear() }
    }
}
