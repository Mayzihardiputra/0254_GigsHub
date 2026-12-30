package com.example.gigshub.core.common

/**
 * Simbol yang tidak boleh dipakai pada informasi event dan kategori tiket; huruf, angka, dan tanda baca
 * biasa tetap boleh. Aturan dan pesannya sama dengan App\Rules\WithoutSymbols di backend.
 */
object SymbolFilter {

    private const val FORBIDDEN = "!@#\$%^&*()"

    /** Membuang simbol terlarang; dipakai saat mengetik atau menempel. */
    fun clean(value: String): String = value.filterNot { it in FORBIDDEN }

    /** Pesan bila [value] memuat simbol terlarang, atau null bila aman. */
    fun error(label: String, value: String): String? =
        if (value.any { it in FORBIDDEN }) "$label tidak boleh memakai simbol $FORBIDDEN." else null
}
