package com.example.gigshub.feature.review

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Review
import com.example.gigshub.domain.model.ReviewForm
import com.example.gigshub.domain.repository.ReviewRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Isi dialog Tulis/Ubah Ulasan; [idReview] null berarti ulasan baru untuk [idEvent]. */
data class ReviewFormUiState(
    val idEvent: Long,
    val idReview: Long? = null,
    /** 0 berarti belum dipilih. */
    val rating: Int = 0,
    val komentar: String = "",
    val ratingError: String? = null,
    val komentarError: String? = null,
    val error: String? = null,
    val isSubmitting: Boolean = false,
) {
    val isNew: Boolean get() = idReview == null
}

data class ReviewEditorUiState(
    /** Null bila dialog formulir tertutup. */
    val form: ReviewFormUiState? = null,
    /** Ulasan yang menunggu konfirmasi hapus. */
    val deleteTarget: Review? = null,
    val isDeleting: Boolean = false,
    /** Pesan hasil simpan/hapus, sekali tampil (Snackbar). */
    val message: String? = null,
)

/**
 * Tulis, ubah, dan hapus ulasan (FR-42, FR-43, FR-45, FR-46). Dipakai bersama oleh ViewModel tab Ulasan
 * dan Ulasan Saya; [onChanged] dipanggil saat daftar perlu dimuat ulang.
 */
class ReviewEditor(
    private val scope: CoroutineScope,
    private val repository: ReviewRepository,
    private val onChanged: () -> Unit,
) {
    private val _uiState = MutableStateFlow(ReviewEditorUiState())
    val uiState: StateFlow<ReviewEditorUiState> = _uiState.asStateFlow()

    fun openNew(idEvent: Long) = _uiState.update { it.copy(form = ReviewFormUiState(idEvent)) }

    fun openEdit(review: Review) = _uiState.update {
        it.copy(form = ReviewFormUiState(review.idEvent, review.idReview, review.rating, review.komentar))
    }

    fun onRatingChange(value: Int) = editForm { it.copy(rating = value, ratingError = null, error = null) }

    fun onKomentarChange(value: String) = editForm { it.copy(komentar = value, komentarError = null, error = null) }

    /** Dialog tidak bisa ditutup selama ulasan sedang dikirim, supaya hasilnya selalu terlihat. */
    fun closeForm() = _uiState.update { if (it.form?.isSubmitting == true) it else it.copy(form = null) }

    fun submit() {
        val form = _uiState.value.form ?: return
        if (form.isSubmitting) return

        val ratingError = ReviewFormValidator.rating(form.rating)
        val komentarError = ReviewFormValidator.komentar(form.komentar)
        if (ratingError != null || komentarError != null) {
            editForm { it.copy(ratingError = ratingError, komentarError = komentarError) }
            return
        }

        editForm { it.copy(isSubmitting = true, error = null) }
        scope.launch {
            val data = ReviewForm(form.rating, form.komentar.trim())
            val result = if (form.idReview == null) {
                repository.createReview(form.idEvent, data)
            } else {
                repository.updateReview(form.idReview, data)
            }
            when (result) {
                is Resource.Success -> {
                    val message = if (form.isNew) "Ulasan berhasil dikirim." else "Ulasan berhasil diperbarui."
                    _uiState.update { it.copy(form = null, message = message) }
                    onChanged()
                }
                is Resource.Error -> {
                    val fields = result.fieldErrors
                    _uiState.update {
                        it.copy(
                            form = form.copy(
                                ratingError = fields["rating"],
                                komentarError = fields["komentar"],
                                error = result.message.takeIf { fields.isEmpty() },
                            ),
                        )
                    }
                    // Ditolak server (mis. sudah pernah mengulas): data yang tampil kemungkinan sudah usang.
                    if (result.code in OUTDATED_CODES) onChanged()
                }
            }
        }
    }

    fun askDelete(review: Review) = _uiState.update { if (it.isDeleting) it else it.copy(deleteTarget = review) }

    fun cancelDelete() = _uiState.update { it.copy(deleteTarget = null) }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        _uiState.update { it.copy(deleteTarget = null, isDeleting = true) }
        scope.launch {
            val message = when (val result = repository.deleteReview(target.idReview)) {
                is Resource.Success -> result.data
                is Resource.Error -> result.message
            }
            _uiState.update { it.copy(isDeleting = false, message = message) }
            // Juga saat gagal: ulasan bisa saja sudah dihapus dari perangkat lain.
            onChanged()
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private fun editForm(change: (ReviewFormUiState) -> ReviewFormUiState) = _uiState.update { state ->
        val form = state.form
        if (form == null || form.isSubmitting) state else state.copy(form = change(form))
    }

    private companion object {
        val OUTDATED_CODES = setOf(403, 404, 409)
    }
}
