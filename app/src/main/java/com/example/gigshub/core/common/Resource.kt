package com.example.gigshub.core.common

/**
 * Hasil pemanggilan repository yang dikonsumsi ViewModel.
 *
 * - [Success] : berhasil, membawa data.
 * - [Error]   : gagal, membawa pesan yang siap ditampilkan, kode HTTP (jika ada),
 *               dan error per field dari validasi backend (HTTP 422), mis. "email" -> "Format email tidak valid."
 */
sealed interface Resource<out T> {
    data class Success<T>(val data: T) : Resource<T>

    data class Error(
        val message: String,
        val code: Int? = null,
        val fieldErrors: Map<String, String> = emptyMap(),
    ) : Resource<Nothing>
}
