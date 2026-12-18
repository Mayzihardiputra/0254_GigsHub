package com.example.gigshub.core.common

/** State pemuatan data untuk satu bagian layar: Loading, Error (dengan Coba Lagi), atau Ready. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Error(val message: String) : LoadState<Nothing>
    data class Ready<T>(val data: T) : LoadState<T>
}

/** Mengubah hasil repository menjadi [LoadState]. */
fun <T> Resource<T>.toLoadState(): LoadState<T> = when (this) {
    is Resource.Success -> LoadState.Ready(data)
    is Resource.Error -> LoadState.Error(message)
}
