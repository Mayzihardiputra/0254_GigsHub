package com.example.gigshub.feature.review.event

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.mapData
import com.example.gigshub.core.ui.list.PagedListUiState
import com.example.gigshub.core.ui.list.PagedListViewModel
import com.example.gigshub.domain.model.EventReviews
import com.example.gigshub.domain.model.Review
import com.example.gigshub.domain.repository.ReviewRepository
import com.example.gigshub.feature.review.ReviewEditor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Filter daftar ulasan berupa jumlah bintang; null berarti semua rating. */
typealias ReviewListUiState = PagedListUiState<Review, Int?>

/** Tab Ulasan pada detail event: daftar, pencarian komentar, filter bintang, dan rata-rata rating (FR-44, FR-47). */
abstract class EventReviewsViewModel protected constructor(
    // Dibuat sebelum induknya: halaman pertama sudah dimuat dari blok init milik PagedListViewModel.
    private val summaryState: MutableStateFlow<EventReviews?>,
    fetchReviews: suspend (query: String, rating: Int?, page: Int) -> Resource<EventReviews>,
) : PagedListViewModel<Review, Int?>(
    defaultFilter = null,
    itemId = { it.idReview },
    fetchPage = { query, rating, page ->
        fetchReviews(query, rating, page).mapData {
            summaryState.value = it
            it.page
        }
    },
) {
    /** Respons terakhir, untuk rata-rata rating dan hak menulis ulasan; null sampai data pertama diterima. */
    val summary: StateFlow<EventReviews?> = summaryState.asStateFlow()

    fun onRatingFilterChange(rating: Int?) = onFilterChange(rating)

    protected companion object {
        /** Sama dengan nama properti pada Route.EventDetail dan Route.ManageEventDetail. */
        const val ARG_ID_EVENT = "idEvent"

        fun SavedStateHandle.idEvent(): Long =
            checkNotNull(get<Long>(ARG_ID_EVENT)) { "Argumen $ARG_ID_EVENT wajib ada pada tab Ulasan." }
    }
}

/** Tab Ulasan untuk User; dapat menulis, mengubah, dan menghapus ulasan sendiri lewat [editor]. */
class UserEventReviewsViewModel(
    savedStateHandle: SavedStateHandle,
    repository: ReviewRepository,
) : EventReviewsViewModel(
    MutableStateFlow(null),
    { query, rating, page -> repository.getEventReviews(savedStateHandle.idEvent(), query, rating, page) },
) {
    private val idEvent = savedStateHandle.idEvent()

    val editor = ReviewEditor(viewModelScope, repository, onChanged = ::refreshOrReload)

    /** Tombol di samping rata-rata rating: Tulis Ulasan, atau Ubah Ulasan bila sudah pernah mengulas. */
    fun openForm() {
        val mine = summary.value?.ulasanSaya
        if (mine != null) editor.openEdit(mine) else editor.openNew(idEvent)
    }
}

/** Tab Ulasan untuk Organizer pada event miliknya; hanya membaca dan mencari. */
class OrganizerEventReviewsViewModel(
    savedStateHandle: SavedStateHandle,
    repository: ReviewRepository,
) : EventReviewsViewModel(
    MutableStateFlow(null),
    { query, rating, page -> repository.getOwnedEventReviews(savedStateHandle.idEvent(), query, rating, page) },
)
