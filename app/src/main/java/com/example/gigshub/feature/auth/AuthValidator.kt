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

    /** Kata sandi: hanya huruf dan angka, tanpa simbol atau spasi. */
    private val PASSWORD_REGEX = Regex("^[A-Za-z0-9]*$")

    const val PASSWORD_MIN = 8
    const val PASSWORD_MAX = 20

    private const val NAMA_SYMBOL_ERROR = "Nama hanya boleh berisi huruf dan spasi (tanpa simbol atau angka)."
    private const val EMAIL_SYMBOL_ERROR = "Simbol yang diperbolehkan pada email hanya @ . _ -"

    /** Membuang karakter yang tidak boleh ada pada nama; dipakai saat mengetik atau menempel. */
    fun filterNama(value: String): String = value.filter { it.isLetter() || it in " .'-" }

    /** Membuang karakter yang tidak boleh ada pada email; dipakai saat mengetik atau menempel. */
    fun filterEmail(value: String): String =
        value.filter { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it in "@._-" }

    /** Pesan saat [value] yang diketik memuat karakter terlarang, supaya pengguna tahu kenapa tidak muncul. */
    fun namaTypingError(value: String): String? = NAMA_SYMBOL_ERROR.takeIf { filterNama(value) != value }

    fun emailTypingError(value: String): String? = EMAIL_SYMBOL_ERROR.takeIf { filterEmail(value) != value }

    /**
     * Pesan kata sandi yang langsung tampil saat mengetik. Karakternya sengaja tidak dibuang: kata sandi
     * tersamar, sehingga pengguna bisa mengira simbolnya ikut tersimpan lalu gagal login.
     */
    fun passwordTypingError(password: String): String? = when {
        !PASSWORD_REGEX.matches(password) -> "Kata sandi hanya boleh berisi huruf dan angka (tanpa simbol atau spasi)."
        password.length > PASSWORD_MAX -> "Kata sandi maksimal $PASSWORD_MAX karakter."
        else -> null
    }

    fun validateNama(nama: String): String? = when {
        nama.isBlank() -> "Nama wajib diisi."
        nama.trim().length > 100 -> "Nama maksimal 100 karakter."
        !NAMA_REGEX.matches(nama.trim()) -> NAMA_SYMBOL_ERROR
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
        passwordTypingError(password) != null -> passwordTypingError(password)
        password.length < PASSWORD_MIN -> "Kata sandi minimal $PASSWORD_MIN karakter."
        else -> null
    }

    fun validatePasswordConfirmation(password: String, confirmation: String): String? = when {
        confirmation.isEmpty() -> "Konfirmasi kata sandi wajib diisi."
        confirmation != password -> "Konfirmasi kata sandi tidak cocok."
        else -> null
    }
}
