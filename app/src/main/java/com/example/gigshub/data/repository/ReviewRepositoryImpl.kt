package com.example.gigshub.data.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.mapData
import com.example.gigshub.core.common.safeApiCall
import com.example.gigshub.data.remote.api.ReviewApi
import com.example.gigshub.data.remote.dto.EventReviewsDto
import com.example.gigshub.data.remote.dto.ReviewDto
import com.example.gigshub.data.remote.dto.toDomain
import com.example.gigshub.data.remote.dto.toRequest
import com.example.gigshub.domain.model.EventReviews
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.model.Review
import com.example.gigshub.domain.model.ReviewForm
import com.example.gigshub.domain.repository.ReviewRepository

class ReviewRepositoryImpl(
    private val api: ReviewApi,
) : ReviewRepository {

    override suspend fun getEventReviews(idEvent: Long, query: String?, rating: Int?, page: Int): Resource<EventReviews> =
        safeApiCall { api.getEventReviews(idEvent, query?.trim()?.ifBlank { null }, rating, page) }
            .mapData(EventReviewsDto::toDomain)

    override suspend fun getOwnedEventReviews(idEvent: Long, query: String?, rating: Int?, page: Int): Resource<EventReviews> =
        safeApiCall { api.getOwnedEventReviews(idEvent, query?.trim()?.ifBlank { null }, rating, page) }
            .mapData(EventReviewsDto::toDomain)

    override suspend fun getMyReviews(query: String?, rating: Int?, page: Int): Resource<PagedResult<Review>> =
        safeApiCall { api.getMyReviews(query?.trim()?.ifBlank { null }, rating, page) }
            .mapData { paged -> paged.toDomain(ReviewDto::toDomain) }

    override suspend fun createReview(idEvent: Long, form: ReviewForm): Resource<Review> =
        safeApiCall { api.createReview(idEvent, form.toRequest()) }.mapData(ReviewDto::toDomain)

    override suspend fun updateReview(idReview: Long, form: ReviewForm): Resource<Review> =
        safeApiCall { api.updateReview(idReview, form.toRequest()) }.mapData(ReviewDto::toDomain)

    override suspend fun deleteReview(idReview: Long): Resource<String> =
        when (val result = safeApiCall { api.deleteReview(idReview) }) {
            // "data" bernilai null pada respons hapus, jadi cukup dianggap berhasil.
            is Resource.Success -> Resource.Success("Ulasan berhasil dihapus.")
            is Resource.Error -> result
        }
}
