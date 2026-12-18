package com.example.gigshub.data.remote.api

import com.example.gigshub.data.remote.dto.ApiResponse
import com.example.gigshub.data.remote.dto.CatalogFiltersDto
import com.example.gigshub.data.remote.dto.EventDto
import com.example.gigshub.data.remote.dto.EventRequest
import com.example.gigshub.data.remote.dto.PagedDto
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoint Event Management GigsHub API (FR-11 s.d. FR-17). Parameter query bernilai null tidak dikirim. */
interface EventApi {

    /** Katalog event PUBLISHED untuk User, 10 item per halaman (FR-13, FR-17). */
    @GET("events")
    suspend fun getCatalog(
        @Query("q") query: String? = null,
        @Query("genre") genre: String? = null,
        @Query("kota") kota: String? = null,
        @Query("page") page: Int = 1,
    ): Response<ApiResponse<PagedDto<EventDto>>>

    /** Pilihan genre dan kota yang dimiliki event PUBLISHED, untuk chip filter katalog (FR-17). */
    @GET("events/filters")
    suspend fun getCatalogFilters(): Response<ApiResponse<CatalogFiltersDto>>

    /** Seluruh event milik Organizer login pada semua status (FR-13, FR-17). */
    @GET("organizer/events")
    suspend fun getMyEvents(
        @Query("q") query: String? = null,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
    ): Response<ApiResponse<PagedDto<EventDto>>>

    /** Detail event beserta lineup, kategori tiket, dan rating (FR-14). */
    @GET("events/{id}")
    suspend fun getEvent(@Path("id") id: Long): Response<ApiResponse<EventDto>>

    @POST("events")
    suspend fun createEvent(@Body body: EventRequest): Response<ApiResponse<EventDto>>

    @PUT("events/{id}")
    suspend fun updateEvent(@Path("id") id: Long, @Body body: EventRequest): Response<ApiResponse<EventDto>>

    /** Soft-delete; 409 bila event masih memiliki pesanan aktif (FR-16). Field "data" bernilai null. */
    @DELETE("events/{id}")
    suspend fun deleteEvent(@Path("id") id: Long): Response<ApiResponse<JsonElement>>
}
