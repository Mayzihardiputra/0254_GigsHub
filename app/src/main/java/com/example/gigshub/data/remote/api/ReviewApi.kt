package com.example.gigshub.data.remote.api

import com.example.gigshub.data.remote.dto.ApiResponse
import com.example.gigshub.data.remote.dto.EventReviewsDto
import com.example.gigshub.data.remote.dto.PagedDto
import com.example.gigshub.data.remote.dto.ReviewDto
import com.example.gigshub.data.remote.dto.ReviewRequest
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoint Review and Rating Management GigsHub API (FR-42 s.d. FR-47). */
interface ReviewApi {

    /** Ulasan event untuk User, termasuk ulasan miliknya dan apakah ia boleh mengulas (FR-44, FR-47). */
    @GET("events/{idEvent}/reviews")
    suspend fun getEventReviews(
        @Path("idEvent") idEvent: Long,
        @Query("q") query: String? = null,
        @Query("rating") rating: Int? = null,
        @Query("page") page: Int = 1,
    ): Response<ApiResponse<EventReviewsDto>>

    /** Ulasan pada event milik Organizer login (FR-47). */
    @GET("organizer/events/{idEvent}/reviews")
    suspend fun getOwnedEventReviews(
        @Path("idEvent") idEvent: Long,
        @Query("q") query: String? = null,
        @Query("rating") rating: Int? = null,
        @Query("page") page: Int = 1,
    ): Response<ApiResponse<EventReviewsDto>>

    /** Ulasan Saya (FR-44). */
    @GET("reviews/me")
    suspend fun getMyReviews(
        @Query("q") query: String? = null,
        @Query("rating") rating: Int? = null,
        @Query("page") page: Int = 1,
    ): Response<ApiResponse<PagedDto<ReviewDto>>>

    /** 403 bila tidak punya tiket LUNAS; 409 bila event belum dimulai atau sudah pernah mengulas (FR-42, FR-43). */
    @POST("events/{idEvent}/reviews")
    suspend fun createReview(@Path("idEvent") idEvent: Long, @Body body: ReviewRequest): Response<ApiResponse<ReviewDto>>

    @PUT("reviews/{id}")
    suspend fun updateReview(@Path("id") id: Long, @Body body: ReviewRequest): Response<ApiResponse<ReviewDto>>

    /** Field "data" bernilai null. */
    @DELETE("reviews/{id}")
    suspend fun deleteReview(@Path("id") id: Long): Response<ApiResponse<JsonElement>>
}
