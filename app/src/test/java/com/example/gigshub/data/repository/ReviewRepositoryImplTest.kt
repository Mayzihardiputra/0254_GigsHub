package com.example.gigshub.data.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.data.remote.api.ReviewApi
import com.example.gigshub.domain.model.ReviewForm
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class ReviewRepositoryImplTest {

    private val backend = FakeBackend()
    private val repository = ReviewRepositoryImpl(backend.create(ReviewApi::class.java))

    private val reviewJson = """{"id_review":2,"id_event":5,"rating":4,"komentar":"Suasananya hangat dan akrab.",
        "nama_pengulas":"Budi Santoso","tanggal_ulasan":"2026-12-26 15:47:34"}"""

    private fun success(data: String) = """{"success":true,"message":"OK","data":$data}"""

    private fun page(items: String, total: Int, extra: String = "") =
        success("""{"items":[$items],"current_page":1,"last_page":1,"per_page":10,"total":$total$extra}""")

    private fun <T> Resource<T>.data(): T = (this as Resource.Success).data

    @Test
    fun eventReviews_includeRatingSummaryAndOwnReview() = runTest {
        backend.body = page(reviewJson, 1, ""","rating_rata_rata":4.5,"jumlah_ulasan":2,"ulasan_saya":$reviewJson,"boleh_mengulas":false""")

        val result = repository.getEventReviews(5, " hangat ", rating = 4).data()

        assertEquals("GET /api/events/5/reviews?q=hangat&rating=4&page=1", backend.lastCall)
        assertEquals(4.5, result.ratingRataRata!!, 0.0)
        assertEquals(2, result.jumlahUlasan)
        assertEquals(2L, result.ulasanSaya?.idReview)
        assertFalse(result.bolehMengulas)
        val review = result.page.items.single()
        assertEquals("Budi Santoso", review.namaPengulas)
        assertEquals(LocalDateTime.of(2026, 12, 26, 15, 47, 34), review.tanggalUlasan)
        assertNull(review.event)
    }

    @Test
    fun eventWithoutReviews_allowsTicketOwnerToWrite() = runTest {
        backend.body = page("", 0, ""","rating_rata_rata":null,"jumlah_ulasan":0,"ulasan_saya":null,"boleh_mengulas":true""")

        val result = repository.getEventReviews(5).data()

        assertEquals("GET /api/events/5/reviews?page=1", backend.lastCall)
        assertTrue(result.page.items.isEmpty())
        assertNull(result.ratingRataRata)
        assertTrue(result.bolehMengulas)
    }

    @Test
    fun organizerReviews_useOwnEndpoint_andNeverAllowWriting() = runTest {
        backend.body = page(reviewJson, 1, ""","rating_rata_rata":4,"jumlah_ulasan":1""")

        val result = repository.getOwnedEventReviews(5).data()

        assertEquals("GET /api/organizer/events/5/reviews?page=1", backend.lastCall)
        assertEquals(4.0, result.ratingRataRata!!, 0.0)
        assertFalse(result.bolehMengulas)
        assertNull(result.ulasanSaya)
    }

    @Test
    fun myReviews_includeReviewedEvent() = runTest {
        val event = """"event":{"id_event":5,"judul":"Yogyakarta Indie Night","kota":"Yogyakarta",
            "tanggal_mulai":"2026-12-19 19:00:00","poster_url":null}"""
        backend.body = page(reviewJson.dropLast(1) + ",$event}", 1)

        val review = repository.getMyReviews().data().items.single()

        assertEquals("GET /api/reviews/me?page=1", backend.lastCall)
        assertEquals("Yogyakarta Indie Night", review.event?.judul)
    }

    @Test
    fun createUpdateAndDelete_callTheRightEndpoints() = runTest {
        backend.code = 201
        backend.body = success(reviewJson)
        repository.createReview(5, ReviewForm(4, "  Suasananya hangat dan akrab. ")).data()
        assertEquals("POST /api/events/5/reviews", backend.lastCall)
        assertEquals("""{"rating":4,"komentar":"Suasananya hangat dan akrab."}""", backend.lastBody)

        backend.code = 200
        repository.updateReview(2, ReviewForm(3, "Lumayan, tapi panas.")).data()
        assertEquals("PUT /api/reviews/2", backend.lastCall)

        backend.body = success("null")
        assertEquals("Ulasan berhasil dihapus.", repository.deleteReview(2).data())
        assertEquals("DELETE /api/reviews/2", backend.lastCall)
    }

    @Test
    fun validationError_isMappedToFields() = runTest {
        backend.code = 422
        backend.body = """{"success":false,"message":"Data yang dikirim tidak valid.",
            "errors":{"komentar":["Komentar minimal 10 karakter."]}}"""

        val error = repository.createReview(5, ReviewForm(4, "Pendek")) as Resource.Error

        assertEquals(422, error.code)
        assertEquals("Komentar minimal 10 karakter.", error.fieldErrors["komentar"])
    }
}
