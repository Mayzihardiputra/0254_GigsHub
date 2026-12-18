package com.example.gigshub.data.remote.dto

import com.example.gigshub.domain.model.PagedResult
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Isi "data" pada endpoint berhalaman: { items, current_page, last_page, per_page, total }. */
@Serializable
data class PagedDto<T>(
    val items: List<T> = emptyList(),
    @SerialName("current_page") val currentPage: Int = 1,
    @SerialName("last_page") val lastPage: Int = 1,
    @SerialName("per_page") val perPage: Int = 10,
    val total: Int = 0,
)

fun <T, R> PagedDto<T>.toDomain(mapItem: (T) -> R): PagedResult<R> = PagedResult(
    items = items.map(mapItem),
    currentPage = currentPage,
    lastPage = lastPage,
    total = total,
)
