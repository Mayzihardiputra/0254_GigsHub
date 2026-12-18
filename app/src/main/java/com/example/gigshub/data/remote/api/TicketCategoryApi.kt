package com.example.gigshub.data.remote.api

import com.example.gigshub.data.remote.dto.ApiResponse
import com.example.gigshub.data.remote.dto.TicketCategoryDto
import com.example.gigshub.data.remote.dto.TicketCategoryRequest
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoint Ticket Category Management GigsHub API (FR-25 s.d. FR-31). */
interface TicketCategoryApi {

    /**
     * Kategori tiket suatu event, urut harga termurah (FR-27, FR-30).
     * Pemilik event menerima semua kategori; [status] = BELUM_DIJUAL/DIJUAL/HABIS/DITUTUP.
     */
    @GET("events/{idEvent}/ticket-categories")
    suspend fun getCategories(
        @Path("idEvent") idEvent: Long,
        @Query("q") query: String? = null,
        @Query("status") status: String? = null,
    ): Response<ApiResponse<List<TicketCategoryDto>>>

    /** 422 bila nama sudah dipakai atau akhir penjualan melewati tanggal mulai event (FR-26). */
    @POST("events/{idEvent}/ticket-categories")
    suspend fun createCategory(
        @Path("idEvent") idEvent: Long,
        @Body body: TicketCategoryRequest,
    ): Response<ApiResponse<TicketCategoryDto>>

    /** 422 bila kuota < terjual atau harga diubah padahal sudah ada pesanan (FR-28). */
    @PUT("ticket-categories/{id}")
    suspend fun updateCategory(@Path("id") id: Long, @Body body: TicketCategoryRequest): Response<ApiResponse<TicketCategoryDto>>

    /** 409 bila kategori sudah memiliki pesanan (FR-29). Field "data" bernilai null. */
    @DELETE("ticket-categories/{id}")
    suspend fun deleteCategory(@Path("id") id: Long): Response<ApiResponse<JsonElement>>
}
