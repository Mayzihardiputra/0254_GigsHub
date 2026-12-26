package com.example.gigshub.feature.review

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.EventReviews
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.model.Review
import com.example.gigshub.domain.model.ReviewForm
import com.example.gigshub.domain.repository.ReviewRepository
import kotlinx.coroutines.delay

const val BUDI = "Budi Santoso"

fun testReview(id: Long, rating: Int = 5, nama: String = BUDI, komentar: String = "Tata suaranya jernih.") =
    Review(id, idEvent = 7, rating, komentar, nama, tanggalUlasan = null)

/** Ulasan satu event di "server"; User login adalah [BUDI]. Setiap panggilan memakan 100 ms waktu virtual. */
class FakeReviewRepository(var reviews: List<Review> = emptyList()) : ReviewRepository {
    var hasTicket = true
    var listError: Resource.Error? = null
    var writeError: Resource.Error? = null
    val listCalls = mutableListOf<String>()
    val writeCalls = mutableListOf<String>()

    private fun page(items: List<Review>, rating: Int?): PagedResult<Review> =
        items.filter { rating == null || it.rating == rating }.let { PagedResult(it, 1, 1, it.size) }

    private suspend fun eventReviews(call: String, rating: Int?, forUser: Boolean): Resource<EventReviews> {
        listCalls += call
        delay(100)
        listError?.let { return it }
        val mine = reviews.firstOrNull { it.namaPengulas == BUDI }.takeIf { forUser }
        return Resource.Success(
            EventReviews(
                page(reviews, rating), reviews.map { it.rating }.average().takeIf { reviews.isNotEmpty() }, reviews.size,
                ulasanSaya = mine, bolehMengulas = forUser && hasTicket && mine == null,
            ),
        )
    }

    override suspend fun getEventReviews(idEvent: Long, query: String?, rating: Int?, page: Int) =
        eventReviews("user $idEvent '$query' $rating $page", rating, forUser = true)

    override suspend fun getOwnedEventReviews(idEvent: Long, query: String?, rating: Int?, page: Int) =
        eventReviews("organizer $idEvent '$query' $rating $page", rating, forUser = false)

    override suspend fun getMyReviews(query: String?, rating: Int?, page: Int): Resource<PagedResult<Review>> {
        listCalls += "me '$query' $rating $page"
        delay(100)
        return listError ?: Resource.Success(page(reviews.filter { it.namaPengulas == BUDI }, rating))
    }

    override suspend fun createReview(idEvent: Long, form: ReviewForm): Resource<Review> {
        writeCalls += "create $idEvent ${form.rating} ${form.komentar}"
        delay(100)
        writeError?.let { return it }
        val review = testReview(99, form.rating, komentar = form.komentar)
        reviews = listOf(review) + reviews
        return Resource.Success(review)
    }

    override suspend fun updateReview(idReview: Long, form: ReviewForm): Resource<Review> {
        writeCalls += "update $idReview ${form.rating} ${form.komentar}"
        delay(100)
        writeError?.let { return it }
        reviews = reviews.map { if (it.idReview == idReview) it.copy(rating = form.rating, komentar = form.komentar) else it }
        return Resource.Success(reviews.first { it.idReview == idReview })
    }

    override suspend fun deleteReview(idReview: Long): Resource<String> {
        writeCalls += "delete $idReview"
        delay(100)
        writeError?.let { return it }
        reviews = reviews.filterNot { it.idReview == idReview }
        return Resource.Success("Ulasan berhasil dihapus.")
    }
}
