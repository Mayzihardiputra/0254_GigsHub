package com.example.gigshub.domain.model

/** Satu halaman data dari endpoint berhalaman (NFR-05: 10 item per halaman). */
data class PagedResult<T>(
    val items: List<T>,
    val currentPage: Int,
    val lastPage: Int,
    val total: Int,
) {
    val hasNextPage: Boolean get() = currentPage < lastPage
}
