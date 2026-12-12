package com.example.gigshub.feature.auth

/**
 * Validasi input form Login/Register di sisi aplikasi (FR-02, FR-05).
 * Aturannya disamakan dengan validasi backend (RegisterRequest/LoginRequest) supaya
 * pengguna langsung tahu kesalahannya tanpa harus menunggu respons server.
 * Setiap fungsi mengembalikan pesan error, atau null bila input valid.
 */
object AuthValidator {

    /** Nama: hanya huruf dan spasi, boleh titik/petik/strip untuk nama seperti "M. Rizki" atau "Ni'mah". */
    private val NAMA_REGEX = Regex("^[\\p{L} .'-]+$")

    /** Huruf/angka sebelum dan sesudah "@"; simbol lain hanya titik, garis bawah, dan strip. */
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /** Nomor telepon: hanya angka 0-9, 8 sampai 20 digit. */
    private val PHONE_REGEX = Regex("^[0-9]{8,20}$")

    const val PASSWORD_MIN = 8
    const val PASSWORD_MAX = 64

    fun validateNama(nama: String): String? = when {
        nama.isBlank() -> "Nama wajib diisi."
        nama.trim().length > 100 -> "Nama maksimal 100 karakter."
        !NAMA_REGEX.matches(nama.trim()) -> "Nama hanya boleh berisi huruf dan spasi (tanpa simbol atau angka)."
        else -> null
    }

    fun validateEmail(email: String): String? = when {
        email.isBlank() -> "Email wajib diisi."
        email.trim().length > 150 -> "Email maksimal 150 karakter."
        email.trim().count { it == '@' } != 1 -> "Email harus berisi tepat satu tanda @."
        !EMAIL_REGEX.matches(email.trim()) ->
            "Format email tidak valid. Simbol yang diperbolehkan hanya @ . _ -"
        else -> null
    }

    /** Nomor telepon boleh kosong; bila diisi harus 8-20 digit angka saja. */
    fun validateNoTelepon(noTelepon: String): String? = when {
        noTelepon.isBlank() -> null
        !noTelepon.trim().all { it in '0'..'9' } -> "Nomor telepon hanya boleh berisi angka."
        !PHONE_REGEX.matches(noTelepon.trim()) -> "Nomor telepon harus 8-20 digit."
        else -> null
    }

    /** Saat login cukup memastikan kata sandi tidak kosong. */
    fun validateLoginPassword(password: String): String? =
        if (password.isEmpty()) "Kata sandi wajib diisi." else null

    fun validatePassword(password: String): String? = when {
        password.isEmpty() -> "Kata sandi wajib diisi."
        password.length < PASSWORD_MIN -> "Kata sandi minimal $PASSWORD_MIN karakter."
        password.length > PASSWORD_MAX -> "Kata sandi maksimal $PASSWORD_MAX karakter."
        else -> null
    }

    fun validatePasswordConfirmation(password: String, confirmation: String): String? = when {
        confirmation.isEmpty() -> "Konfirmasi kata sandi wajib diisi."
        confirmation != password -> "Konfirmasi kata sandi tidak cocok."
        else -> null
    }
}
