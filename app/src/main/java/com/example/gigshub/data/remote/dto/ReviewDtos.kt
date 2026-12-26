package com.example.gigshub.data.remote.dto

import com.example.gigshub.core.common.ApiDateTime
import com.example.gigshub.domain.model.EventReviews
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.model.Review
import com.example.gigshub.domain.model.ReviewEvent
import com.example.gigshub.domain.model.ReviewForm
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReviewDto(
    @SerialName("id_review") val idReview: Long,
    @SerialName("id_event") val idEvent: Long,
    val rating: Int,
    val komentar: String,
    @SerialName("nama_pengulas") val namaPengulas: String,
    @SerialName("tanggal_ulasan") val tanggalUlasan: String? = null,
    /** Hanya dikirim pada GET /api/reviews/me. */
    val event: ReviewEventDto? = null,
)

@Serializable
data class ReviewEventDto(
    @SerialName("id_event") val idEvent: Long,
    val judul: String,
    val kota: String,
    @SerialName("tanggal_mulai") val tanggalMulai: String,
    @SerialName("poster_url") val posterUrl: String? = null,
)

/** Daftar berhalaman seperti [PagedDto], ditambah ringkasan rating; dua field terakhir hanya untuk User. */
@Serializable
data class EventReviewsDto(
    val items: List<ReviewDto> = emptyList(),
    @SerialName("current_page") val currentPage: Int,
    @SerialName("last_page") val lastPage: Int,
    val total: Int,
    @SerialName("rating_rata_rata") val ratingRataRata: Double? = null,
    @SerialName("jumlah_ulasan") val jumlahUlasan: Int = 0,
    @SerialName("ulasan_saya") val ulasanSaya: ReviewDto? = null,
    @SerialName("boleh_mengulas") val bolehMengulas: Boolean = false,
)

/** Body POST /api/events/{id}/reviews dan PUT /api/reviews/{id} (FR-43). */
@Serializable
data class ReviewRequest(
    val rating: Int,
    val komentar: String,
)

// ===== Mapper =====

fun ReviewDto.toDomain(): Review = Review(
    idReview = idReview,
    idEvent = idEvent,
    rating = rating,
    komentar = komentar,
    namaPengulas = namaPengulas,
    tanggalUlasan = tanggalUlasan?.let(ApiDateTime::parse),
    event = event?.let {
        ReviewEvent(it.idEvent, it.judul, it.kota, ApiDateTime.parse(it.tanggalMulai), it.posterUrl)
    },
)

fun EventReviewsDto.toDomain(): EventReviews = EventReviews(
    page = PagedResult(items.map(ReviewDto::toDomain), currentPage, lastPage, total),
    ratingRataRata = ratingRataRata,
    jumlahUlasan = jumlahUlasan,
    ulasanSaya = ulasanSaya?.toDomain(),
    bolehMengulas = bolehMengulas,
)

fun ReviewForm.toRequest(): ReviewRequest = ReviewRequest(rating = rating, komentar = komentar.trim())
