package com.example.gigshub.domain.model

import java.time.LocalDateTime

/** Ulasan event oleh pemilik tiket (entitas REVIEWS pada SRS). */
data class Review(
    val idReview: Long,
    val idEvent: Long,
    val rating: Int,
    val komentar: String,
    val namaPengulas: String,
    val tanggalUlasan: LocalDateTime?,
    /** Hanya terisi pada daftar Ulasan Saya. */
    val event: ReviewEvent? = null,
)

data class ReviewEvent(
    val idEvent: Long,
    val judul: String,
    val kota: String,
    val tanggalMulai: LocalDateTime,
    val posterUrl: String?,
)

/** Satu halaman ulasan event beserta ringkasan rating (FR-44); ringkasan tidak terpengaruh filter. */
data class EventReviews(
    val page: PagedResult<Review>,
    /** Null bila belum ada ulasan. */
    val ratingRataRata: Double?,
    val jumlahUlasan: Int,
    /** Ulasan milik User login; selalu null untuk Organizer. */
    val ulasanSaya: Review? = null,
    /** True bila User punya tiket LUNAS, event sudah dimulai, dan belum pernah mengulas (FR-42). */
    val bolehMengulas: Boolean = false,
)

/** Data formulir Tulis/Ubah Ulasan (FR-43, FR-45). */
data class ReviewForm(
    val rating: Int,
    val komentar: String,
)
