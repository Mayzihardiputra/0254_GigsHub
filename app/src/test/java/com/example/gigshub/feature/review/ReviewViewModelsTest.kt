package com.example.gigshub.feature.review

import androidx.lifecycle.SavedStateHandle
import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.core.ui.list.PagedListViewModel
import com.example.gigshub.domain.model.Review
import com.example.gigshub.feature.review.event.OrganizerEventReviewsViewModel
import com.example.gigshub.feature.review.event.UserEventReviewsViewModel
import com.example.gigshub.feature.review.mine.MyReviewsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewViewModelsTest {

    private val dispatcher = StandardTestDispatcher()
    private val sari = testReview(1, rating = 4, nama = "Sari Dewi")
    private val repository = FakeReviewRepository(listOf(sari))
    private val args get() = SavedStateHandle(mapOf("idEvent" to 7L))

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val PagedListViewModel<Review, Int?>.items
        get() = (uiState.value.content as PagedListContent.Content<Review>).items

    private val ReviewEditor.form get() = uiState.value.form

    @Test
    fun validator_matchesServerRules() {
        assertEquals("Rating wajib dipilih.", ReviewFormValidator.rating(0))
        assertNull(ReviewFormValidator.rating(1))
        assertNull(ReviewFormValidator.rating(5))
        assertEquals("Komentar wajib diisi.", ReviewFormValidator.komentar("   "))
        assertEquals("Komentar minimal 10 karakter.", ReviewFormValidator.komentar("  123456789  "))
        assertNull(ReviewFormValidator.komentar("1234567890"))
        assertNull(ReviewFormValidator.komentar("🎸".repeat(500)))
        assertEquals("Komentar maksimal 500 karakter.", ReviewFormValidator.komentar("a".repeat(501)))
    }

    @Test
    fun writeReview_updatesListAverageAndButton() = runTest(dispatcher) {
        val viewModel = UserEventReviewsViewModel(args, repository)
        advanceUntilIdle()
        assertTrue(viewModel.summary.value!!.bolehMengulas)

        viewModel.openForm()
        viewModel.editor.onRatingChange(5)
        viewModel.editor.onKomentarChange("  Panggungnya megah sekali.  ")
        viewModel.editor.submit()
        viewModel.editor.submit() // tekan dua kali: hanya satu permintaan
        viewModel.editor.closeForm() // tidak bisa ditutup selama mengirim
        assertTrue(viewModel.editor.form!!.isSubmitting)
        advanceUntilIdle()

        assertEquals(listOf("create 7 5 Panggungnya megah sekali."), repository.writeCalls)
        assertNull(viewModel.editor.form)
        assertEquals("Ulasan berhasil dikirim.", viewModel.editor.uiState.value.message)
        assertEquals(listOf(99L, 1L), viewModel.items.map { it.idReview })
        assertEquals(4.5, viewModel.summary.value!!.ratingRataRata!!, 0.0)
        assertFalse(viewModel.summary.value!!.bolehMengulas)

        // Tombol yang sama sekarang membuka ulasan yang sudah ada.
        viewModel.openForm()
        assertEquals(99L, viewModel.editor.form!!.idReview)
        assertEquals("Panggungnya megah sekali.", viewModel.editor.form!!.komentar)
    }

    @Test
    fun invalidForm_isNotSent() = runTest(dispatcher) {
        val viewModel = UserEventReviewsViewModel(args, repository)
        advanceUntilIdle()
        viewModel.openForm()
        viewModel.editor.onKomentarChange("Seru")
        viewModel.editor.submit()
        advanceUntilIdle()

        assertTrue(repository.writeCalls.isEmpty())
        assertEquals("Rating wajib dipilih.", viewModel.editor.form!!.ratingError)
        assertEquals("Komentar minimal 10 karakter.", viewModel.editor.form!!.komentarError)
        viewModel.editor.onRatingChange(3)
        assertNull(viewModel.editor.form!!.ratingError)
        assertNotNull(viewModel.editor.form!!.komentarError)
    }

    @Test
    fun rejectedByServer_keepsInput_andRefreshesOutdatedData() = runTest(dispatcher) {
        val viewModel = UserEventReviewsViewModel(args, repository)
        advanceUntilIdle()
        viewModel.openForm()
        viewModel.editor.onRatingChange(5)
        viewModel.editor.onKomentarChange("Panggungnya megah sekali.")
        // Sementara itu ulasan sudah dikirim dari perangkat lain.
        repository.reviews = listOf(testReview(2), sari)
        repository.writeError = Resource.Error("Anda sudah memberi ulasan untuk event ini.", 409)
        viewModel.editor.submit()
        advanceUntilIdle()

        val form = viewModel.editor.form!!
        assertEquals("Anda sudah memberi ulasan untuk event ini.", form.error)
        assertEquals("Panggungnya megah sekali.", form.komentar)
        assertFalse(form.isSubmitting)
        assertEquals(2L, viewModel.summary.value!!.ulasanSaya!!.idReview)
    }

    @Test
    fun fieldErrorsFromServer_areShownOnTheField() = runTest(dispatcher) {
        repository.writeError = Resource.Error("Data tidak valid.", 422, mapOf("komentar" to "Komentar maksimal 500 karakter."))
        val viewModel = UserEventReviewsViewModel(args, repository)
        advanceUntilIdle()
        viewModel.openForm()
        viewModel.editor.onRatingChange(5)
        viewModel.editor.onKomentarChange("Panggungnya megah sekali.")
        viewModel.editor.submit()
        advanceUntilIdle()

        assertEquals("Komentar maksimal 500 karakter.", viewModel.editor.form!!.komentarError)
        assertNull(viewModel.editor.form!!.error)
    }

    @Test
    fun myReviews_editAndDelete() = runTest(dispatcher) {
        repository.reviews = listOf(testReview(2, rating = 3), sari)
        val viewModel = MyReviewsViewModel(repository)
        advanceUntilIdle()
        assertEquals(listOf(2L), viewModel.items.map { it.idReview })

        viewModel.editor.openEdit(viewModel.items.single())
        viewModel.editor.onRatingChange(4)
        viewModel.editor.submit()
        advanceUntilIdle()
        assertEquals("Ulasan berhasil diperbarui.", viewModel.editor.uiState.value.message)
        assertEquals(4, viewModel.items.single().rating)

        viewModel.editor.askDelete(viewModel.items.single())
        viewModel.editor.cancelDelete()
        viewModel.editor.confirmDelete() // tanpa konfirmasi tidak ada yang dihapus
        advanceUntilIdle()
        assertEquals(1, viewModel.items.size)

        viewModel.editor.askDelete(viewModel.items.single())
        viewModel.editor.confirmDelete()
        advanceUntilIdle()
        assertTrue(viewModel.items.isEmpty())
        assertEquals("Ulasan berhasil dihapus.", viewModel.editor.uiState.value.message)
        assertEquals(listOf("update 2 4 Tata suaranya jernih.", "delete 2"), repository.writeCalls)
    }

    @Test
    fun organizer_readsOwnedEventOnly_withStarFilter() = runTest(dispatcher) {
        val viewModel = OrganizerEventReviewsViewModel(args, repository)
        advanceUntilIdle()
        viewModel.onRatingFilterChange(5)
        advanceUntilIdle()

        assertEquals(listOf("organizer 7 '' null 1", "organizer 7 '' 5 1"), repository.listCalls)
        assertTrue(viewModel.items.isEmpty())
        assertEquals("rata-rata tidak ikut terfilter", 4.0, viewModel.summary.value!!.ratingRataRata!!, 0.0)
        assertFalse(viewModel.summary.value!!.bolehMengulas)
    }

    /** Di HP, init induk langsung berjalan (Main.immediate) sebelum subclass selesai dibuat. */
    @Test
    fun loadingDuringConstruction_doesNotCrash() = runTest(dispatcher) {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val user = UserEventReviewsViewModel(args, repository)
        val organizer = OrganizerEventReviewsViewModel(args, repository)
        val mine = MyReviewsViewModel(repository)
        advanceUntilIdle()
        assertEquals(1, user.items.size)
        assertEquals(1, organizer.items.size)
        assertEquals(0, mine.items.size)
    }
}
