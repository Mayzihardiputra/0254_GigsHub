package com.example.gigshub.domain.model

/** Pilihan chip filter pada katalog: hanya genre dan kota yang benar-benar dimiliki event PUBLISHED. */
data class CatalogFilterOptions(
    val genres: List<String> = emptyList(),
    val kota: List<String> = emptyList(),
)
