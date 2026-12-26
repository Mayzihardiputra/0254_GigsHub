package com.example.gigshub.feature.review.mine

import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.ui.list.PagedListViewModel
import com.example.gigshub.domain.model.Review
import com.example.gigshub.domain.repository.ReviewRepository
import com.example.gigshub.feature.review.ReviewEditor

/** Ulasan Saya: semua ulasan milik User login, dengan pencarian, filter bintang, ubah, dan hapus (FR-44 s.d. FR-46). */
class MyReviewsViewModel(
    repository: ReviewRepository,
) : PagedListViewModel<Review, Int?>(
    defaultFilter = null,
    itemId = { it.idReview },
    fetchPage = { query, rating, page -> repository.getMyReviews(query, rating, page) },
) {
    val editor = ReviewEditor(viewModelScope, repository, onChanged = ::refreshOrReload)

    fun onRatingFilterChange(rating: Int?) = onFilterChange(rating)
}
