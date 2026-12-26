package com.example.gigshub.domain.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.EventReviews
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.model.Review
import com.example.gigshub.domain.model.ReviewForm

/** Kontrak fitur Review and Rating Management (CRUDS); pada semua daftar, query mencari isi komentar. */
interface ReviewRepository {

    /** Ulasan event untuk User. */
    suspend fun getEventReviews(
        idEvent: Long,
        query: String? = null,
        rating: Int? = null,
        page: Int = 1,
    ): Resource<EventReviews>

    /** Ulasan event milik Organizer login (hanya baca dan cari). */
    suspend fun getOwnedEventReviews(
        idEvent: Long,
        query: String? = null,
        rating: Int? = null,
        page: Int = 1,
    ): Resource<EventReviews>

    /** Ulasan Saya, beserta event yang diulas. */
    suspend fun getMyReviews(
        query: String? = null,
        rating: Int? = null,
        page: Int = 1,
    ): Resource<PagedResult<Review>>

    suspend fun createReview(idEvent: Long, form: ReviewForm): Resource<Review>

    suspend fun updateReview(idReview: Long, form: ReviewForm): Resource<Review>

    /** Hasil sukses membawa pesan untuk Snackbar. */
    suspend fun deleteReview(idReview: Long): Resource<String>
}
