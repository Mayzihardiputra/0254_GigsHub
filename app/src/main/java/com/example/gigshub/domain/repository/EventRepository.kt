package com.example.gigshub.domain.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.PagedResult

/** Kontrak fitur Event Management (CRUDS); ViewModel hanya mengenal interface ini. */
interface EventRepository {

    /** Katalog event PUBLISHED untuk User; [query] mencari judul, venue, kota, atau nama artis. */
    suspend fun getCatalog(
        query: String? = null,
        genre: String? = null,
        kota: String? = null,
        page: Int = 1,
    ): Resource<PagedResult<Event>>

    /** Genre dan kota yang tersedia di katalog, untuk pilihan filter. */
    suspend fun getCatalogFilters(): Resource<CatalogFilterOptions>

    /** Event milik Organizer login; [status] null berarti semua status. */
    suspend fun getMyEvents(
        query: String? = null,
        status: EventStatus? = null,
        page: Int = 1,
    ): Resource<PagedResult<Event>>

    /** Detail event lengkap dengan lineup dan kategori tiket. */
    suspend fun getEvent(idEvent: Long): Resource<Event>

    suspend fun createEvent(form: EventForm): Resource<Event>

    suspend fun updateEvent(idEvent: Long, form: EventForm): Resource<Event>

    /** Hasil sukses membawa pesan dari server, mis. "Event berhasil dihapus." */
    suspend fun deleteEvent(idEvent: Long): Resource<String>
}
