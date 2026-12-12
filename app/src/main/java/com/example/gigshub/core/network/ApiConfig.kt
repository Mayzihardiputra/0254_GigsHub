package com.example.gigshub.core.network

/** Konfigurasi alamat GigsHub API. */
object ApiConfig {

    /**
     * 10.0.2.2 adalah alamat "localhost" laptop jika dilihat dari Android Emulator.
     * Backend dijalankan dengan: php artisan serve --host=0.0.0.0 --port=8000
     * Untuk HP fisik, ganti dengan IP laptop di jaringan Wi-Fi yang sama (mis. 192.168.1.10).
     */
    const val BASE_URL = "http://10.0.2.2:8000/api/"

    /** Endpoint yang tidak memakai Access Token (publik). */
    val PUBLIC_PATHS = listOf("auth/login", "auth/register", "auth/refresh")

    fun isPublic(path: String): Boolean = PUBLIC_PATHS.any { path.endsWith(it) }
}
