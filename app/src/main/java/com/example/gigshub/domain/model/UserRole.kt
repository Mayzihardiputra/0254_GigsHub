package com.example.gigshub.domain.model

/**
 * Peran pengguna GigsHub (SRS: RBAC).
 * Nilainya sama persis dengan ENUM `users.role` di backend.
 */
enum class UserRole {
    USER,
    ORGANIZER;

    companion object {
        /** Mengubah teks role dari API/DataStore menjadi enum; nilai tidak dikenal dianggap USER. */
        fun from(value: String?): UserRole =
            entries.firstOrNull { it.name == value } ?: USER
    }
}
