package com.example.gigshub.data.remote.api

import com.example.gigshub.data.remote.dto.ApiResponse
import com.example.gigshub.data.remote.dto.LineupDto
import com.example.gigshub.data.remote.dto.LineupRequest
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoint Lineup Management GigsHub API (FR-19 s.d. FR-24). */
interface LineupApi {

    /** Rundown lineup suatu event, urut waktu tampil; [query] mencari nama artis atau genre (FR-21, FR-24). */
    @GET("events/{idEvent}/lineups")
    suspend fun getLineups(
        @Path("idEvent") idEvent: Long,
        @Query("q") query: String? = null,
    ): Response<ApiResponse<List<LineupDto>>>

    /** 422 bila di luar jadwal event atau bentrok di panggung yang sama (FR-20). */
    @POST("events/{idEvent}/lineups")
    suspend fun createLineup(@Path("idEvent") idEvent: Long, @Body body: LineupRequest): Response<ApiResponse<LineupDto>>

    @PUT("lineups/{id}")
    suspend fun updateLineup(@Path("id") id: Long, @Body body: LineupRequest): Response<ApiResponse<LineupDto>>

    /** 409 bila event sudah SELESAI (FR-23). Field "data" bernilai null. */
    @DELETE("lineups/{id}")
    suspend fun deleteLineup(@Path("id") id: Long): Response<ApiResponse<JsonElement>>
}
