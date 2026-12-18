package com.example.gigshub.data.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.mapData
import com.example.gigshub.core.common.safeApiCall
import com.example.gigshub.data.remote.api.EventApi
import com.example.gigshub.data.remote.dto.CatalogFiltersDto
import com.example.gigshub.data.remote.dto.EventDto
import com.example.gigshub.data.remote.dto.toDomain
import com.example.gigshub.data.remote.dto.toRequest
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.repository.EventRepository

class EventRepositoryImpl(
    private val api: EventApi,
) : EventRepository {

    override suspend fun getCatalog(
        query: String?,
        genre: String?,
        kota: String?,
        page: Int,
    ): Resource<PagedResult<Event>> =
        safeApiCall { api.getCatalog(query.orNullIfBlank(), genre.orNullIfBlank(), kota.orNullIfBlank(), page) }
            .mapData { paged -> paged.toDomain(EventDto::toDomain) }

    override suspend fun getCatalogFilters(): Resource<CatalogFilterOptions> =
        safeApiCall { api.getCatalogFilters() }.mapData(CatalogFiltersDto::toDomain)

    override suspend fun getMyEvents(
        query: String?,
        status: EventStatus?,
        page: Int,
    ): Resource<PagedResult<Event>> =
        safeApiCall { api.getMyEvents(query.orNullIfBlank(), status?.name, page) }
            .mapData { paged -> paged.toDomain(EventDto::toDomain) }

    override suspend fun getEvent(idEvent: Long): Resource<Event> =
        safeApiCall { api.getEvent(idEvent) }.mapData(EventDto::toDomain)

    override suspend fun createEvent(form: EventForm): Resource<Event> =
        safeApiCall { api.createEvent(form.toRequest()) }.mapData(EventDto::toDomain)

    override suspend fun updateEvent(idEvent: Long, form: EventForm): Resource<Event> =
        safeApiCall { api.updateEvent(idEvent, form.toRequest()) }.mapData(EventDto::toDomain)

    override suspend fun deleteEvent(idEvent: Long): Resource<String> =
        when (val result = safeApiCall { api.deleteEvent(idEvent) }) {
            // "data" bernilai null pada respons hapus, jadi cukup dianggap berhasil.
            is Resource.Success -> Resource.Success("Event berhasil dihapus.")
            is Resource.Error -> result
        }

    /** Kata kunci kosong tidak dikirim sebagai parameter query. */
    private fun String?.orNullIfBlank(): String? = this?.trim()?.ifBlank { null }
}
