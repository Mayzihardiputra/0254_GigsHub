package com.example.gigshub.feature.review

/** Validasi formulir ulasan (FR-43); aturan dan pesannya sama dengan ReviewRequest pada backend. */
object ReviewFormValidator {
    const val KOMENTAR_MIN = 10
    const val KOMENTAR_MAX = 500

    fun rating(value: Int): String? = if (value in 1..5) null else "Rating wajib dipilih."

    fun komentar(value: String): String? = when (length(value)) {
        0 -> "Komentar wajib diisi."
        in 1 until KOMENTAR_MIN -> "Komentar minimal $KOMENTAR_MIN karakter."
        in KOMENTAR_MIN..KOMENTAR_MAX -> null
        else -> "Komentar maksimal $KOMENTAR_MAX karakter."
    }

    /** Dihitung seperti server: tanpa spasi di ujung, dan satu emoji sederhana dihitung satu karakter. */
    fun length(value: String): Int = value.trim().let { it.codePointCount(0, it.length) }
}
