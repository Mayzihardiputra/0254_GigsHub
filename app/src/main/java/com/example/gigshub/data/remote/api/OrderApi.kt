package com.example.gigshub.data.remote.api

import com.example.gigshub.data.remote.dto.ApiResponse
import com.example.gigshub.data.remote.dto.CheckInRequest
import com.example.gigshub.data.remote.dto.CreateOrderRequest
import com.example.gigshub.data.remote.dto.EventOrdersDto
import com.example.gigshub.data.remote.dto.OrderDto
import com.example.gigshub.data.remote.dto.OrganizerSummaryDto
import com.example.gigshub.data.remote.dto.PagedDto
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoint Ticket Order Management GigsHub API (FR-32 s.d. FR-41). */
interface OrderApi {

    // ===== User =====

    /** Riwayat pesanan User login, terbaru lebih dulu (FR-34, FR-39). */
    @GET("orders")
    suspend fun getMyOrders(
        @Query("q") query: String? = null,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
    ): Response<ApiResponse<PagedDto<OrderDto>>>

    @GET("orders/{id}")
    suspend fun getOrder(@Path("id") id: Long): Response<ApiResponse<OrderDto>>

    /** 409 bila di luar periode jual atau kuota tidak cukup (FR-33). */
    @POST("orders")
    suspend fun createOrder(@Body body: CreateOrderRequest): Response<ApiResponse<OrderDto>>

    /** Pembayaran simulasi; 409 bila batas pembayaran sudah lewat (FR-35). */
    @PATCH("orders/{id}/pay")
    suspend fun payOrder(@Path("id") id: Long): Response<ApiResponse<OrderDto>>

    /** 409 bila pesanan tidak lagi menunggu pembayaran (FR-36). */
    @PATCH("orders/{id}/cancel")
    suspend fun cancelOrder(@Path("id") id: Long): Response<ApiResponse<OrderDto>>

    /** Menyembunyikan pesanan batal/kedaluwarsa dari riwayat (FR-38). Field "data" bernilai null. */
    @DELETE("orders/{id}")
    suspend fun deleteOrder(@Path("id") id: Long): Response<ApiResponse<JsonElement>>

    // ===== Organizer =====

    /** Jumlah event dan ringkasan penjualan seluruh event milik Organizer login. */
    @GET("organizer/summary")
    suspend fun getOrganizerSummary(): Response<ApiResponse<OrganizerSummaryDto>>

    /** Pesanan pada event milik Organizer beserta ringkasannya (FR-34, FR-41). */
    @GET("organizer/events/{idEvent}/orders")
    suspend fun getEventOrders(
        @Path("idEvent") idEvent: Long,
        @Query("q") query: String? = null,
        @Query("status") status: String? = null,
        @Query("status_checkin") statusCheckIn: String? = null,
        @Query("page") page: Int = 1,
    ): Response<ApiResponse<EventOrdersDto>>

    /** 404 bila kode tidak ditemukan; 409 bila sudah check-in atau untuk event lain (FR-40). */
    @PATCH("organizer/orders/check-in")
    suspend fun checkIn(@Body body: CheckInRequest): Response<ApiResponse<OrderDto>>
}
