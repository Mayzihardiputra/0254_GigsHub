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

/**
 * Mengubah data hasil [safeApiCall] (DTO) menjadi model domain.
 * Body kosong atau data yang gagal di-mapping (mis. format tanggal tidak sesuai) menjadi [Resource.Error]
 * sehingga aplikasi tidak crash (NFR-19).
 */
inline fun <T, R> Resource<T?>.mapData(transform: (T) -> R): Resource<R> = when (this) {
    is Resource.Error -> this
    is Resource.Success -> {
        val value = data
        if (value == null) {
            Resource.Error("Respons server tidak lengkap.")
        } else {
            runCatching { transform(value) }.fold(
                onSuccess = { Resource.Success(it) },
                onFailure = { Resource.Error("Format data dari server tidak sesuai.") },
            )
        }
    }
}
